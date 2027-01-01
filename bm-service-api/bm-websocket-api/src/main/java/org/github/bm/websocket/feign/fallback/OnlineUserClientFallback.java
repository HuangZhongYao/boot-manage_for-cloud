package org.github.bm.websocket.feign.fallback;

import lombok.extern.slf4j.Slf4j;
import org.github.bm.user.entity.UserEntity;
import org.github.bm.websocket.feign.IOnlineUserClient;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Time 2025-09-08 14:43
 * CreatedBy IntelliJ IDEA By HuangZhongYao
 */
@Slf4j
@Component
public class OnlineUserClientFallback implements IOnlineUserClient {
    @Override
    public Boolean addOnlineUser(Long userId) {
        log.warn("[Feign降级] addOnlineUser 调用失败, userId={}", userId);
        return null;
    }

    @Override
    public Boolean removeOnlineUser(Long userId) {
        log.warn("[Feign降级] removeOnlineUser 调用失败, userId={}", userId);
        return null;
    }

    @Override
    public Boolean isOnline(Long userId) {
        log.warn("[Feign降级] isOnline 调用失败, userId={}", userId);
        return null;
    }

    @Override
    public List<UserEntity> getOnlineUserList() {
        log.warn("[Feign降级] getOnlineUserList 调用失败");
        return List.of();
    }

    @Override
    public List<Long> getOnlineUserIdList() {
        log.warn("[Feign降级] getOnlineUserIdList 调用失败");
        return List.of();
    }
}
