package org.github.bm.system.feign.fallback;

import lombok.extern.slf4j.Slf4j;
import org.github.bm.system.entity.OrganizationEntity;
import org.github.bm.system.feign.IOrganizationClient;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * Time 2025-09-01 16:27
 * CreatedBy IntelliJ IDEA By HuangZhongYao
 */
@Slf4j
@Component
public class OrganizationClientFallback implements IOrganizationClient {
    @Override
    public Set<Long> getOrganizationAndSubOrganizationIdList(Long organizationId) {
        log.warn("[Feign降级] getOrganizationAndSubOrganizationIdList(Long) 调用失败, organizationId={}", organizationId);
        return Set.of();
    }

    @Override
    public Set<Long> getOrganizationAndSubOrganizationIdList(List<Long> ids) {
        log.warn("[Feign降级] getOrganizationAndSubOrganizationIdList(List) 调用失败, ids={}", ids);
        return Set.of();
    }

    @Override
    public List<OrganizationEntity> getOrganizationAndSubOrganization(Long organizationId) {
        log.warn("[Feign降级] getOrganizationAndSubOrganization 调用失败, organizationId={}", organizationId);
        return List.of();
    }

    @Override
    public List<OrganizationEntity> getOrganizationByIds(List<Long> ids) {
        log.warn("[Feign降级] getOrganizationByIds 调用失败, ids={}", ids);
        return List.of();
    }
}
