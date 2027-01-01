package org.github.bm.auth.service.impl;

import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.crypto.asymmetric.KeyType;
import cn.hutool.crypto.asymmetric.RSA;
import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.jwt.JWT;
import cn.hutool.jwt.JWTUtil;
import com.alibaba.fastjson2.JSON;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.github.bm.auth.converter.IAuthInfoConverter;
import org.github.bm.auth.dto.LoginDTO;
import org.github.bm.auth.service.EncryptionSessionService;
import org.github.bm.auth.service.IAuthService;
import org.github.bm.auth.vo.AuthenticationUserDetailVO;
import org.github.bm.base.base.response.ResponseCode;
import org.github.bm.base.constant.AppConstant;
import org.github.bm.base.constant.RedisConstant;
import org.github.bm.base.enums.ClientEnum;
import org.github.bm.base.exception.UserFriendlyException;
import org.github.bm.base.prop.SecurityProperties;
import org.github.bm.base.security.AuthInfo;
import org.github.bm.base.security.AuthUser;
import org.github.bm.base.security.SecurityConstants;
import org.github.bm.base.security.SecurityContextHolder;
import org.github.bm.base.util.ModelMapperUtil;
import org.github.bm.base.util.tree.ITreeNode;
import org.github.bm.base.util.tree.TreeUtil;
import org.github.bm.core.service.IRedisService;
import org.github.bm.system.converter.ResourcesConverter;
import org.github.bm.system.entity.ResourcesEntity;
import org.github.bm.system.feign.IResourcesClient;
import org.github.bm.system.feign.IRoleClient;
import org.github.bm.system.vo.ResourcesTreeVO;
import org.github.bm.system.vo.ResourcesVO;
import org.github.bm.system.vo.RoleVO;
import org.github.bm.user.entity.UserEntity;
import org.github.bm.user.feign.IUserClient;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements IAuthService {
    private final SecurityProperties securityProperties;
    private final IRedisService redisService;
    private final IUserClient userClient;
    private final IResourcesClient resourcesClient;
    private final IRoleClient roleClient;
    private final IAuthInfoConverter authInfoConverter;
    private final ResourcesConverter resourcesConverter;
    private final EncryptionSessionService encryptionSessionService;

    /**
     * 用户登录认证
     *
     * @param loginDTO 登录信息传输对象，包含账号、密码和会话ID
     * @param client 客户端类型
     * @return AuthInfo 认证信息，包含访问令牌和刷新令牌等
     * @throws UserFriendlyException 当账号不存在、账户被禁用、登录超时或密码错误时抛出异常
     */
    @Override
    public AuthInfo login(LoginDTO loginDTO, String client) {
        ClientEnum clientEnum = this.getClient(client);
        // 查询用户
        UserEntity userEntity = userClient.getUserByAccount(loginDTO.getAccount());
        // 校验用户
        if (userEntity == null) throw new UserFriendlyException("账号不存在", 430);
        // 校验账户状态
        if (userEntity.getEnable() == Boolean.FALSE) throw new UserFriendlyException("该账户已被禁用", 440);
        // 获取加密密钥（从内存会话服务一次性取出，私钥不落 Redis）
        String privateKey = encryptionSessionService.consumePrivateKey(loginDTO.getSessionId());
        // 校验密钥
        if (privateKey == null) throw new UserFriendlyException("登录超时请重试", 450);
        // 解密后密码明文
        String passwordText;
        try {
            // 构建RSA
            RSA rsa = new RSA(privateKey, null);
            // 解密后密码byte
            byte[] decrypt = rsa.decrypt(loginDTO.getPassword(), KeyType.PrivateKey);
            passwordText = new String(decrypt);
        } catch (Exception e) {
            // 非法密文 / 密钥不匹配等，转为用户友好提示，避免直接抛 500
            log.error("登录密码 RSA 解密失败, sessionId={}", loginDTO.getSessionId(), e);
            throw new UserFriendlyException("登录信息已失效,请刷新页面重试", 450);
        }
        // 校验密码
        if (!DigestUtil.bcryptCheck(passwordText, userEntity.getPassword())) throw new UserFriendlyException("账号或密码错误", 420);
        // 更新登录时间
        userClient.updateLastLoginTime(List.of(userEntity.getId()), LocalDateTime.now());
        return this.generateJwt(userEntity, clientEnum);
    }


    @Override
    public Boolean loginOut(String client) {
        ClientEnum clientEnum = this.getClient(client);
        Long userId = SecurityContextHolder.getAuthUserId();
        redisService.del(RedisConstant.Authorization.clientAuthorizationCacheKey(clientEnum) + userId, RedisConstant.Authorization.clientRefreshTokenCacheKey(clientEnum) + userId);
        return true;
    }

    @Override
    public AuthInfo refreshToken(String refreshToken, String client) {
        ClientEnum clientEnum = this.getClient(client);
        // 提前判空，避免下方 replace 时 NPE
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new UserFriendlyException(ResponseCode.LOGIN_EXPIRED.message, ResponseCode.LOGIN_EXPIRED.code);
        }
        Object userID;
        Object redisRefreshToken;
        String removePrefixRefreshToken;
        try {
            // 仅去除 token 开头的前缀，用 replace（字面替换）而非 replaceAll（正则）
            removePrefixRefreshToken = refreshToken.replace(SecurityConstants.AUTH_HEADER_PREFIX, "");
            // 解析refreshToken
            JWT jwt = JWTUtil.parseToken(removePrefixRefreshToken);
            // 获取用户ID
            userID = jwt.getPayload(SecurityConstants.JwtConstants.PAYLOAD_AUTHORIZATION_USER_ID);
            // 获取refreshToken过期时间
            redisRefreshToken = redisService.get(RedisConstant.Authorization.clientRefreshTokenCacheKey(clientEnum) + userID);
        } catch (Exception e) {
            throw new UserFriendlyException(ResponseCode.FAILED.message, ResponseCode.FAILED.code);
        }
        // 检查refreshToken是否过期
        if (removePrefixRefreshToken == null || redisRefreshToken == null)
            throw new UserFriendlyException(ResponseCode.LOGIN_EXPIRED.message, ResponseCode.LOGIN_EXPIRED.code);
        // 检查refreshToken与Redis中是否一致
        if (!removePrefixRefreshToken.equals(redisRefreshToken))
            throw new UserFriendlyException(ResponseCode.LOGIN_EXPIRED.message, ResponseCode.LOGIN_EXPIRED.code);

        UserEntity userEntity = userClient.getUserByID(userID.toString());
        return this.generateRefreshTokenJwt(userEntity, clientEnum);
    }

    @Override
    public List<ResourcesTreeVO> queryPermissionsTree() {
        // 当前用户id
        Long currentUserId = SecurityContextHolder.getAuthUserId();
        // 获取用户权限列表
        List<ResourcesEntity> resourcesVoList = this.resourcesClient.queryPermissionsListByUserId(currentUserId);
        // 转换成ResourcesTreeVo
        List<ResourcesTreeVO> resourcesTreeVOList = resourcesConverter.toResourcesTreeVoList(resourcesVoList);
        // 转换ITreeNode List
        List<ITreeNode<Long>> treeNodeList = new ArrayList<>(resourcesTreeVOList);
        // 转换成树结构
        List<ITreeNode<Long>> tree = TreeUtil.listToTree(treeNodeList);
        // 转换成ResourcesTreeVo 返回给前端
        return ModelMapperUtil.mapList(tree, ResourcesTreeVO.class);
    }


    @Override
    public String captcha() {
        return "";
    }

    @Override
    public AuthenticationUserDetailVO authenticationUserDetail() {
        // 当前用户Id
        Long currentUserId = SecurityContextHolder.getAuthUserId();
        // 查询当前用户
        AuthenticationUserDetailVO vo = ModelMapperUtil.map(userClient.getUserByID(currentUserId), AuthenticationUserDetailVO.class);
        // 用户角色列表
        List<RoleVO> roles = roleClient.getRoleVoByUserId(currentUserId);
        // 资源权限列表
        List<ResourcesVO> permissions = this.resourcesClient.queryPermissionsVoListByUserId(currentUserId);
        // 组装角色
        vo.setRoles(roles);
        // 组装权限
        vo.setPermissions(permissions);
        return vo;
    }

    /**
     * 生成jwt
     *
     * @param userEntity 用户信息
     * @param clientEnum {@link ClientEnum 客户端}
     * @return AuthInfo
     */
    private AuthInfo generateJwt(UserEntity userEntity, ClientEnum clientEnum) {
        // 当前时间
        Date now = new Date();
        // 构建jwt对象
        JWT jwt = this.buildJWT(userEntity.getId(), clientEnum);
        // 生成refreshToken
        String refreshToken = jwt.sign();
        // 构建accessToken payload
        AuthUser authUser = new AuthUser(userEntity.getId(), userEntity.getUsername(), userEntity.getAccount(), userEntity.getPhone(), userEntity.getEnable());
        // 设置accessToken payload
        jwt.setPayload(SecurityConstants.JwtConstants.PAYLOAD_AUTHORIZATION_USER, JSON.toJSONString(authUser));
        // 生成accessToken
        String accessToken = jwt.sign();
        // 缓存认证信息-对应用户信息
        redisService.set(RedisConstant.Authorization.AUTHORIZATION_INFO + userEntity.getId(), authUser, RedisConstant.Authorization.AUTHORIZATION_INFO_CACHE_TIME);
        // 缓存认证信息-对应客户端访问令牌
        redisService.set(RedisConstant.Authorization.clientAuthorizationCacheKey(clientEnum) + userEntity.getId(), accessToken, RedisConstant.Authorization.ACCESS_TOKEN_CACHE_TIME);
        // 缓存refreshToken
        redisService.set(RedisConstant.Authorization.clientRefreshTokenCacheKey(clientEnum) + userEntity.getId(), refreshToken, RedisConstant.Authorization.REFRESH_TOKEN_CACHE_TIME);
        // 访问令牌过期时间
        DateTime accessTokenExpiresAt = DateUtil.offsetSecond(now, (int) RedisConstant.Authorization.ACCESS_TOKEN_CACHE_TIME);
        // 刷新令牌过期时间
        DateTime refreshTokenExpiresAt = DateUtil.offsetSecond(now, (int) RedisConstant.Authorization.REFRESH_TOKEN_CACHE_TIME);

        AuthInfo authInfo = authInfoConverter.toAuthInfo(userEntity);
        authInfo.setAccessToken(accessToken);
        authInfo.setRefreshToken(refreshToken);
        authInfo.setAccessTokenExpiresIn(accessTokenExpiresAt);
        authInfo.setRefreshTokenExpiresIn(refreshTokenExpiresAt);
        return authInfo;
    }

    private AuthInfo generateRefreshTokenJwt(UserEntity userEntity, ClientEnum clientEnum) {
        // 当前时间
        Date now = new Date();
        // 构建jwt对象
        JWT jwt = this.buildJWT(userEntity.getId(), clientEnum);
        // 构建accessToken payload
        AuthUser authUser = new AuthUser(userEntity.getId(), userEntity.getUsername(), userEntity.getAccount(), userEntity.getPhone(), userEntity.getEnable());
        // 设置accessToken payload
        jwt.setPayload(SecurityConstants.JwtConstants.PAYLOAD_AUTHORIZATION_USER, JSON.toJSONString(authUser));
        // 生成accessToken
        String accessToken = jwt.sign();
        // 缓存认证信息-对应客户端访问令牌
        redisService.set(RedisConstant.Authorization.clientAuthorizationCacheKey(clientEnum) + userEntity.getId(), accessToken, RedisConstant.Authorization.ACCESS_TOKEN_CACHE_TIME);
        // 访问令牌过期时间
        DateTime accessTokenExpiresAt = DateUtil.offsetSecond(now, (int) RedisConstant.Authorization.ACCESS_TOKEN_CACHE_TIME);
        AuthInfo authInfo = authInfoConverter.toAuthInfo(userEntity);
        authInfo.setAccessToken(accessToken);
        authInfo.setAccessTokenExpiresIn(accessTokenExpiresAt);
        return authInfo;
    }

    private JWT buildJWT(Long userId, ClientEnum clientEnum) {
        // 当前时间
        Date now = new Date();
        // 构建jwt对象
        JWT jwt = new JWT();
        // 签发时间
        jwt.setIssuedAt(now);
        // 签发者
        jwt.setIssuer(AppConstant.BASE_PACKAGES);
        // 密钥
        jwt.setKey(securityProperties.getToken().getSecret().getBytes());
        // 添加payload存放用户id
        jwt.setPayload(SecurityConstants.JwtConstants.PAYLOAD_AUTHORIZATION_USER_ID, userId);
        // 添加payload存放客户端类型
        jwt.setPayload(SecurityConstants.JwtConstants.PAYLOAD_CLIENT_CODE, clientEnum.code);
        return jwt;
    }

    private ClientEnum getClient(String client) {
        if (client == null) throw new UserFriendlyException("客户端错误", 450);
        for (ClientEnum value : ClientEnum.values()) {
            if (value.code.equals(client.toUpperCase())) {
                return value;
            }
        }
        throw new UserFriendlyException("客户端错误", 450);
    }
}
