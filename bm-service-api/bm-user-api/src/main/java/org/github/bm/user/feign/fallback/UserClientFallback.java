package org.github.bm.user.feign.fallback;

import lombok.extern.slf4j.Slf4j;
import org.github.bm.user.entity.UserEntity;
import org.github.bm.user.feign.IUserClient;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Time 2025-09-01 16:56
 * CreatedBy IntelliJ IDEA By HuangZhongYao
 */
@Slf4j
@Component
public class UserClientFallback implements IUserClient {
    /**
     * 根据ID查询用户
     *
     * @param id 用户 ID
     * @return 用户实体
     */
    @Override
    public UserEntity getUserByID(Serializable id) {
        log.warn("[Feign降级] getUserByID 调用失败, id={}", id);
        return null;
    }

    /**
     * 根据ID列表查询用户
     *
     * @param ids ID列表
     * @return 用户实体列表
     */
    @Override
    public List<UserEntity> getUserByIDList(List<Long> ids) {
        log.warn("[Feign降级] getUserByIDList 调用失败, ids={}", ids);
        return List.of();
    }

    /**
     * 根据账号查询用户
     *
     * @param account 账号
     * @return 用户实体
     */
    @Override
    public UserEntity getUserByAccount(String account) {
        log.warn("[Feign降级] getUserByAccount 调用失败, account={}", account);
        return null;
    }

    /**
     * 获取所有用户ID列表
     *
     * @return 用户ID列表
     */
    @Override
    public List<Long> getAllUserIdList() {
        log.warn("[Feign降级] getAllUserIdList 调用失败");
        return List.of();
    }

    /**
     * 根据组织ID列表查询组织用户
     *
     * @param ids 组织ID列表
     * @return 组织用户列表
     */
    @Override
    public List<UserEntity> getOrganizationUserListByOrganizationIdList(List<Long> ids) {
        log.warn("[Feign降级] getOrganizationUserListByOrganizationIdList 调用失败, ids={}", ids);
        return List.of();
    }

    /**
     * 根据组织ID列表查询组织用户ID列表
     *
     * @param ids 组织ID列表
     * @return 组织用户ID列表
     */
    @Override
    public List<Long> getOrganizationUserIdListByOrganizationIdList(List<Long> ids) {
        log.warn("[Feign降级] getOrganizationUserIdListByOrganizationIdList 调用失败, ids={}", ids);
        return List.of();
    }

    @Override
    public Boolean updateLastLoginTime(List<Long> ids, @RequestParam("time") LocalDateTime time) {
        log.warn("[Feign降级] updateLastLoginTime 调用失败, ids={}", ids);
        return false;
    }
}
