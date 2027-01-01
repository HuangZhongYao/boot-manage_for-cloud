
package org.github.bm.gateway.filter;

import cn.hutool.core.util.StrUtil;
import cn.hutool.jwt.JWT;
import cn.hutool.jwt.JWTUtil;
import com.alibaba.fastjson2.JSON;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.github.bm.base.base.response.ErrorResponse;
import org.github.bm.base.base.response.ResponseCode;
import org.github.bm.base.constant.RedisConstant;
import org.github.bm.base.constant.ServiceEnum;
import org.github.bm.base.enums.ClientEnum;
import org.github.bm.base.prop.SecurityProperties;
import org.github.bm.base.security.SecurityConstants;
import org.github.bm.core.service.IRedisService;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;


@Slf4j
@Component
@RequiredArgsConstructor
public class AuthFilter implements GlobalFilter, Ordered {
    private final SecurityProperties securityProperties;
    private final IRedisService redisService;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // 获取请求路径
        String path = exchange.getRequest().getURI().getPath();
        // 是否是放行路径
        if (SecurityConstants.isSkip(true, path, null, securityProperties)) {
            // 透传原始请求路径给下游服务
            exchange = exchange.mutate()
                    .request(exchange.getRequest().mutate()
                            .header(SecurityConstants.REQUEST_SOURCE_PATH, path)
                            .build())
                    .build();
            return chain.filter(exchange);
        }
        // 获取响应对象
        ServerHttpResponse response = exchange.getResponse();
        // 获取令牌
        String headerToken = exchange.getRequest().getHeaders().getFirst(SecurityConstants.AUTH_HEADER_KEY);
        String paramToken = exchange.getRequest().getQueryParams().getFirst(SecurityConstants.AUTH_HEADER_KEY);
        String token = StrUtil.isNotBlank(headerToken) ? headerToken : paramToken;
        // 验证是否携带令牌
        if (StrUtil.isBlank(token)) {
            return this.error(response, path, "请登录后重试", ResponseCode.NOT_LOGIN.code);
        }
        //  令牌前缀验证
        if (!token.startsWith(SecurityConstants.AUTH_HEADER_PREFIX)) {
            return this.error(response, path, "令牌验证失败", ResponseCode.REQUEST_FAILED.code);
        }
        // 验证令牌有效性
        token = token.substring(SecurityConstants.AUTH_HEADER_PREFIX.length());
        if (!JWTUtil.verify(token, securityProperties.getToken().getSecret().getBytes())) {
            return this.error(response, path, "令牌验证失败", ResponseCode.REQUEST_FAILED.code);
        }
        // 解析令牌
        JWT jwt = JWTUtil.parseToken(token);
        // 获取令牌payload中用户信息
        String authUser = (String) jwt.getPayload(SecurityConstants.JwtConstants.PAYLOAD_AUTHORIZATION_USER);
        Object authUserId = jwt.getPayload(SecurityConstants.JwtConstants.PAYLOAD_AUTHORIZATION_USER_ID);
        // 获取令牌payload中客户端类型
        Object clientCode = jwt.getPayload(SecurityConstants.JwtConstants.PAYLOAD_CLIENT_CODE);
        // 验证令牌是否过期
        if (checkExpires(authUserId, clientCode, token)) {
            return this.error(response, path, "令牌已过期", ResponseCode.LOGIN_EXPIRED.code);
        }

        // 透传请求上下文信息给下游服务
        exchange = exchange.mutate()
                .request(exchange.getRequest().mutate()
                        .header(SecurityConstants.REQUEST_SOURCE_PATH, path)
                        .header(SecurityConstants.GATEWAY_AUTHORIZATION_CONTEXT_HOLDER_KEY, authUser)
                        .header(SecurityConstants.GATEWAY_AUTHORIZATION_CONTEXT_USER_ID_HOLDER_KEY, authUserId.toString())
                        .header(SecurityConstants.REQUEST_SOURCE, ServiceEnum.APPLICATION_GATEWAY.name)
                        .header(SecurityConstants.GATEWAY_AUTHORIZATION_KEY, securityProperties.getInternalValid().getToken())
                        .build())
                .build();

        return chain.filter(exchange);
    }

    /**
     * 检查token是否过期
     *
     * @param authUserId 用户ID
     * @param clientCode 客户端类型编码
     * @param token      令牌
     * @return true:过期
     */
    private boolean checkExpires(Object authUserId, Object clientCode, String token) {
        // 客户端类型缺失或非法，视为过期
        if (clientCode == null) return true;
        ClientEnum clientEnum = null;
        for (ClientEnum value : ClientEnum.values()) {
            if (value.code.equals(clientCode.toString())) {
                clientEnum = value;
                break;
            }
        }
        if (clientEnum == null) return true;
        // 按客户端类型精确获取该端的访问令牌
        Object authorizationToken = redisService.get(RedisConstant.Authorization.clientAuthorizationCacheKey(clientEnum) + authUserId.toString());
        // 获取不到或与当前令牌不一致，视为过期
        return authorizationToken == null || !StrUtil.equals(authorizationToken.toString(), token);
    }

    private Mono<Void> error(ServerHttpResponse response, String path, String msg, int code) {
        log.warn("网关鉴权拦截：path={}, code={}, msg={}", path, code, msg);
        response.setStatusCode(HttpStatus.OK);
        response.getHeaders().add(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
        String result = JSON.toJSONString(new ErrorResponse(code, msg, path, false));
        DataBuffer buffer = response.bufferFactory().wrap(result.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Flux.just(buffer));
    }

    @Override
    public int getOrder() {
        return Integer.MIN_VALUE;
    }

}
