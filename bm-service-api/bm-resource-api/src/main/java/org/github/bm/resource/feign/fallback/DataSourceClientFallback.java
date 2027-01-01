package org.github.bm.resource.feign.fallback;

import lombok.extern.slf4j.Slf4j;
import org.github.bm.resource.entity.DataSourceEntity;
import org.github.bm.resource.feign.IDataSourceClient;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Time 2025-09-01 16:59
 * CreatedBy IntelliJ IDEA By HuangZhongYao
 */
@Slf4j
@Component
public class DataSourceClientFallback implements IDataSourceClient {
    /**
     * 获取全部数据源
     *
     * @return DataSourceVO
     */
    @Override
    public List<DataSourceEntity> getDataSourceAll() {
        log.warn("[Feign降级] getDataSourceAll 调用失败");
        return List.of();
    }

    @Override
    public boolean deleteDataSourceTest() {
        log.warn("[Feign降级] deleteDataSourceTest 调用失败");
        return false;
    }
}
