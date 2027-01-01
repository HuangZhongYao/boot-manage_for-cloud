package org.github.bm.websocket.feign.fallback;

import lombok.extern.slf4j.Slf4j;
import org.github.bm.websocket.base.WebSocketMessage;
import org.github.bm.websocket.dto.NotificationMessagePayloadDTO;
import org.github.bm.websocket.feign.IWebSocketClient;
import org.springframework.stereotype.Component;

/**
 * Time 2025-09-08 09:56
 * CreatedBy IntelliJ IDEA By HuangZhongYao
 */
@Slf4j
@Component
public class WebSocketClientFallback implements IWebSocketClient {
    @Override
    public Integer sendNotificationMessage(WebSocketMessage<NotificationMessagePayloadDTO> message) {
        log.warn("[Feign降级] sendNotificationMessage 调用失败");
        return 0;
    }

    @Override
    public Integer sendPublicNotificationMessage(WebSocketMessage<NotificationMessagePayloadDTO> message) {
        log.warn("[Feign降级] sendPublicNotificationMessage 调用失败");
        return 0;
    }
}
