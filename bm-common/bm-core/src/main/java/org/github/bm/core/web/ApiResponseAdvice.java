package org.github.bm.core.web;

import cn.hutool.core.util.StrUtil;
import org.github.bm.base.base.response.ApiResponse;
import org.github.bm.base.security.SecurityConstants;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * 统一响应处理：为 {@link ApiResponse} 类型返回值自动补充请求路径 {@code path}。
 *
 * <p>触发时机：Controller 方法返回后、HttpMessageConverter 序列化之前。
 * 仅当返回体为 {@link ApiResponse} 且 {@code path} 为空时填充，不影响业务显式指定的 path，
 * 也不影响 {@code ErrorResponse} 等其它响应类型（其 path 由全局异常处理自行设置）。</p>
 *
 * <p>path 取值优先级：
 * <ol>
 *     <li>网关透传头 {@link SecurityConstants#REQUEST_SOURCE_PATH}：经网关转发或 Feign 内部调用时，
 *     保留客户端实际访问的原始路径，避免返回下游服务的内部路径；</li>
 *     <li>当前请求的 {@code request.getURI().getPath()}：直连服务或没有透传头时使用。</li>
 * </ol>
 *
 * @Desc ApiResponse 请求路径自动填充
 */
@RestControllerAdvice
public class ApiResponseAdvice implements ResponseBodyAdvice<Object> {

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        // 基于实际返回值（body）判断，兼容方法声明返回 Object、ResponseEntity<ApiResponse<?>> 等场景
        return true;
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType selectedContentType,
                                  Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                  ServerHttpRequest request, ServerHttpResponse response) {
        if (body instanceof ApiResponse<?> apiResponse && StrUtil.isBlank(apiResponse.getPath())) {
            apiResponse.setPath(resolvePath(request));
        }
        return body;
    }

    private String resolvePath(ServerHttpRequest request) {
        HttpHeaders headers = request.getHeaders();
        String sourcePath = headers.getFirst(SecurityConstants.REQUEST_SOURCE_PATH);
        return StrUtil.isNotBlank(sourcePath) ? sourcePath : request.getURI().getPath();
    }
}
