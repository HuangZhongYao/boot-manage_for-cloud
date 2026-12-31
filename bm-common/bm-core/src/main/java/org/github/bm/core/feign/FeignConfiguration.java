package org.github.bm.core.feign;

import cn.hutool.core.util.StrUtil;
import feign.RequestInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.github.bm.base.prop.SecurityProperties;
import org.github.bm.base.security.SecurityConstants;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * feign拦截器
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class FeignConfiguration {

    @Value("${spring.application.name}")
    private String appName;
    private final SecurityProperties securityProperties;

    @Bean(name = "feignRequestInterceptor")
    public RequestInterceptor feignRequestInterceptor() {
        log.info("注册Feign拦截器...");
        return template -> {
            // 获取请求
            RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
            if (null != requestAttributes) {
                ServletRequestAttributes servletRequestAttributes = (ServletRequestAttributes) requestAttributes;
                HttpServletRequest request = servletRequestAttributes.getRequest();
                // 透传内部调用验证token
                String internalToken = request.getHeader(SecurityConstants.GATEWAY_AUTHORIZATION_KEY);
                template.header(SecurityConstants.GATEWAY_AUTHORIZATION_KEY, internalToken);
                // 透传请求源
                String source = request.getHeader(SecurityConstants.REQUEST_SOURCE);
                source = StrUtil.isNotBlank(source) ? source + " -> " + appName : appName;
                template.header(SecurityConstants.REQUEST_SOURCE, source);
                // 透传请求源path
                String sourcePath = request.getHeader(SecurityConstants.REQUEST_SOURCE_PATH);
                template.header(SecurityConstants.REQUEST_SOURCE_PATH, sourcePath);
                // 透传请求上下文
                String authorizationContextHolder = request.getHeader(SecurityConstants.GATEWAY_AUTHORIZATION_CONTEXT_HOLDER_KEY);
                template.header(SecurityConstants.GATEWAY_AUTHORIZATION_CONTEXT_HOLDER_KEY, authorizationContextHolder);
                String authorizationUserIdContextHolder = request.getHeader(SecurityConstants.GATEWAY_AUTHORIZATION_CONTEXT_USER_ID_HOLDER_KEY);
                template.header(SecurityConstants.GATEWAY_AUTHORIZATION_CONTEXT_USER_ID_HOLDER_KEY, authorizationUserIdContextHolder);
            }else {
                // 添加内部调用验证token
                template.header(SecurityConstants.GATEWAY_AUTHORIZATION_KEY, securityProperties.getInternalValid().getToken());
            }
        };
    }
}
