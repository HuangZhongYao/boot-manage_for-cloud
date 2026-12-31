package org.github.bm.system.feign;

import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.github.bm.system.entity.OrganizationEntity;
import org.github.bm.system.service.IOrganizationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

/**
 * Time 2025-09-01 16:35
 * CreatedBy IntelliJ IDEA By HuangZhongYao
 */
@Hidden
@RestController
@RequiredArgsConstructor
public class OrganizationClient implements IOrganizationClient {
    private final IOrganizationService organizationService;

    @Override
    public Set<Long> getOrganizationAndSubOrganizationIdList(Long organizationId) {
        return organizationService.getOrganizationAndSubOrganizationId(organizationId);
    }

    @Override
    public Set<Long> getOrganizationAndSubOrganizationIdList(List<Long> ids) {
        return organizationService.getOrganizationAndSubOrganizationIdList(ids);
    }

    /**
     * 获取组织及子组织列表
     *
     * @param organizationId 组织ID
     * @return 当前组织及子组织列表
     */
    @Override
    @GetMapping(GET_ORGANIZATION_AND_SUB_ORGANIZATION)
    public List<OrganizationEntity> getOrganizationAndSubOrganization(Long organizationId) {
        return organizationService.queryOrganizationAndSubOrganization(organizationId);
    }

    /**
     * 根据组织id列表查询组织
     *
     * @param ids 组织ID列表
     * @return 组织列表
     */
    @Override
    @GetMapping(GET_ORGANIZATION_BY_IDS)
    public List<OrganizationEntity> getOrganizationByIds(List<Long> ids) {
        return organizationService.queryOrganizationByIds(ids);
    }
}
