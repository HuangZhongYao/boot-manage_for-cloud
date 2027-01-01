package org.github.bm.system.feign.fallback;

import lombok.extern.slf4j.Slf4j;
import org.github.bm.system.entity.NotificationsRecordEntity;
import org.github.bm.system.feign.INotificationsClient;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Time 2025-09-08 15:57
 * CreatedBy IntelliJ IDEA By HuangZhongYao
 */
@Slf4j
@Component
public class NotificationsClientFallback implements INotificationsClient {
    @Override
    public Integer addNotificationsRecord(List<NotificationsRecordEntity> notificationsRecordEntityList) {
        log.warn("[Feign降级] addNotificationsRecord 调用失败, size={}",
                notificationsRecordEntityList == null ? 0 : notificationsRecordEntityList.size());
        return 0;
    }
}
