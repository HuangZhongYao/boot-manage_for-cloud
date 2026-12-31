package org.github.bm.websocket.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.github.bm.websocket.base.SimpConstant;
import org.github.bm.websocket.service.IOnlineUserService;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import java.util.Map;

@Slf4j
@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final AuthHandshakeInterceptor authHandshakeInterceptor;
    private final AuthHandshakeHandler authHandshakeHandler;
    private final IOnlineUserService onlineUserService;

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // 注册STOMP端点
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*")
                .addInterceptors(authHandshakeInterceptor)// 添加握手拦截器
                .setHandshakeHandler(authHandshakeHandler);// 添加握手处理器
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // 配置消息代理            ！！注意如果websocket需要部署多个服务则不能使用简单代理了。需要依赖外部消息代理如RabbitMQ
        registry.enableSimpleBroker(SimpConstant.TOPIC_PREFIX, SimpConstant.QUEUE_PREFIX, SimpConstant.USER_DESTINATION_PREFIX)// 启用简单代理
                .setHeartbeatValue(new long[]{10000, 10000}) //设置心跳值10秒间隔
                .setTaskScheduler(taskScheduler()); //设置任务调度器
        registry.setApplicationDestinationPrefixes(SimpConstant.APP_DESTINATION_PREFIX); // 应用程序目的地前缀
        registry.setUserDestinationPrefix(SimpConstant.USER_DESTINATION_PREFIX); // 用户目的地前缀
    }


    /**
     * 配置用于心跳任务调度的TaskScheduler
     *
     * @return TaskScheduler实例
     */
    private TaskScheduler taskScheduler() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(1);
        scheduler.setThreadNamePrefix("websocket-heartbeat-");
        scheduler.initialize();
        return scheduler;
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            /**
             * 在消息发送到通道之前执行的回调方法
             * 这是消息处理链中的第一个环节，可以用来修改消息或执行前置处理
             *
             * @param message 要发送的消息对象
             * @param channel 消息将要发送到的通道
             * @return 处理后的消息对象，如果返回null则取消消息发送
             */
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                // 使用StompHeaderAccessor包装消息，便于访问STOMP协议相关头信息
                StompHeaderAccessor accessor = StompHeaderAccessor.wrap(message);
                // 获取WebSocket会话属性
                // 会话属性是在握手阶段由HandshakeInterceptor设置的
                // 包含了用户认证信息等上下文数据
                Map<String, Object> sessionAttributes = accessor.getSessionAttributes();

                // 从会话属性中获取用户ID
                // 在握手拦截器(AuthHandshakeInterceptor)中，已经将解析出的用户ID
                Long userId = null;
                if (sessionAttributes != null && sessionAttributes.containsKey(SimpConstant.SIMP_USER_KEY)){
                    userId = Long.valueOf(accessor.getSessionAttributes().get(SimpConstant.SIMP_USER_KEY).toString());
                }
                log.info("从会话属性中获取到用户ID: {}", userId);

                // 检查是否为CONNECT命令
                if (StompCommand.CONNECT.equals(accessor.getCommand())) {
                    if (userId != null) {
                        // 将用户ID设置到STOMP访问器中，使其成为Principal
                        // 这样在后续的消息处理方法中可以通过Principal参数获取当前用户信息
                        // 这样设置后，Controller中的Principal.getName()将返回用户ID字符串
                        // 设置Principal
                        accessor.setUser(StompPrincipal.builder().name(userId.toString()).build());
                        log.info("Principal已设置，用户ID: {}", userId);
                        // 添加用户到在线用户列表
                        onlineUserService.addOnlineUser(userId);
                    } else {
                        log.warn("会话属性中未找到用户信息，会话属性: {}", sessionAttributes);
                    }
                }else if (StompCommand.DISCONNECT.equals(accessor.getCommand())) {
                    if (userId != null) {
                        // 移除用户从在线用户列表
                        onlineUserService.removeOnlineUser(userId);
                    }
                }
                // 处理心跳消息
                if (message.getHeaders().containsKey("simpMessageType") && SimpMessageType.HEARTBEAT.equals(message.getHeaders().get("simpMessageType", SimpMessageType.class))) {
                    if (userId != null) {
                        // 添加用户到在线用户列表
                        onlineUserService.addOnlineUser(userId);
                    }
                }
                // 返回原始消息或修改后的消息 如果需要阻止消息处理，可以返回null
                return message;
            }
        });
    }
}