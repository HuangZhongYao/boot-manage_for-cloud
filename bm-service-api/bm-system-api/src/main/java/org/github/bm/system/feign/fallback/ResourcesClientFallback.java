package org.github.bm.system.feign.fallback;

import lombok.extern.slf4j.Slf4j;
import org.github.bm.system.entity.ResourcesEntity;
import org.github.bm.system.feign.IResourcesClient;
import org.github.bm.system.vo.ResourcesTreeVO;
import org.github.bm.system.vo.ResourcesVO;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Time 2025-09-01 16:32
 * CreatedBy IntelliJ IDEA By HuangZhongYao
 */
@Slf4j
@Component
public class ResourcesClientFallback implements IResourcesClient {
    /**
     * 获取用户权限列表
     *
     * @param userId 用户id
     * @return 权限列表
     */
    @Override
    public List<ResourcesEntity> queryPermissionsListByUserId(Long userId) {
        log.warn("[Feign降级] queryPermissionsListByUserId 调用失败, userId={}", userId);
        return List.of();
    }

    /**
     * 获取用户权限列表 to ResourcesVo
     *
     * @param userId 用户id
     * @return 权限列表
     */
    @Override
    public List<ResourcesVO> queryPermissionsVoListByUserId(Long userId) {
        log.warn("[Feign降级] queryPermissionsVoListByUserId 调用失败, userId={}", userId);
        return List.of();
    }

    /**
     * 获取用户权限树
     *
     * @param userId 用户id
     * @return 权限树
     */
    @Override
    public List<ResourcesTreeVO> queryPermissionsTreeByUserId(Long userId) {
        log.warn("[Feign降级] queryPermissionsTreeByUserId 调用失败, userId={}", userId);
        return List.of();
    }
}
