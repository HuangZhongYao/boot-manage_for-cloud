package org.github.bm.gateway.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.github.bm.base.base.response.ErrorResponse;
import org.github.bm.base.base.response.ResponseCode;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.cloud.gateway.support.NotFoundException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.resource.NoResourceFoundException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.ConnectException;

/**
 * 网关全局异常处理
 */
@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
@Component
public class GatewayGlobalExceptionHandler implements ErrorWebExceptionHandler {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        ServerHttpResponse response = exchange.getResponse();

        // 已提交响应则不再处理
        if (response.isCommitted()) {
            return Mono.error(ex);
        }

        String path = exchange.getRequest().getURI().getRawPath()
                + (exchange.getRequest().getURI().getRawQuery() != null
                ? "?" + exchange.getRequest().getURI().getRawQuery()
                : "");

        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        response.setStatusCode(HttpStatus.OK);

        ErrorResponse errorResponse = new ErrorResponse();
        errorResponse.setPath(path);

        if (ex instanceof NotFoundException) {
            // 服务未找到
            errorResponse.setCode(ResponseCode.NOT_FOUND.getCode());
            errorResponse.setMessage("服务未找到");
            errorResponse.setSuccess(false);

        } else if (ex instanceof ConnectException) {
            // 下游服务不可用
            errorResponse.setCode(ResponseCode.FAILED.getCode());
            errorResponse.setMessage("服务不可用");
            errorResponse.setSuccess(false);
        } else if (ex instanceof WebClientRequestException) {
            // 下游服务不可用：ConnectException 常被 WebClient 包装为 WebClientRequestException
            log.error("网关下游服务不可用 path={}", path, ex);
            errorResponse.setCode(ResponseCode.FAILED.getCode());
            errorResponse.setMessage("服务不可用");
            errorResponse.setSuccess(false);
        } else if (ex instanceof NoResourceFoundException) {
            // 404
            errorResponse.setCode(ResponseCode.NOT_FOUND.getCode());
            errorResponse.setMessage(ResponseCode.NOT_FOUND.getMessage());
            errorResponse.setSuccess(false);
        } else if (ex instanceof org.springframework.web.ErrorResponseException ere) {
            // Knife4j Basic Auth 401、静态资源 405 等 Spring WebFlux 标准错误
            HttpStatusCode status = ere.getStatusCode();
            response.getHeaders().addAll(ere.getHeaders());
            response.setStatusCode(status);
            errorResponse.setCode(status.value());
            errorResponse.setMessage(status.value() == 401 ? "未认证" : ere.getMessage());
            errorResponse.setSuccess(false);
        }else {
            // 其他异常：打印完整堆栈，便于排查
            log.error("网关未分类异常 path={}, exType={}", path, ex.getClass().getName(), ex);
            errorResponse.setCode(ResponseCode.FAILED.getCode());
            errorResponse.setMessage(ResponseCode.FAILED.getMessage());
            errorResponse.setSuccess(false);
        }

        try {
            byte[] bytes = objectMapper.writeValueAsBytes(errorResponse);
            DataBuffer buffer = response.bufferFactory().wrap(bytes);
            return response.writeWith(Mono.just(buffer));
        } catch (Exception e) {
            log.error("网关异常 path={}, ex={}", path, ex.getMessage(), ex);
            return Mono.error(e);
        }
    }
}