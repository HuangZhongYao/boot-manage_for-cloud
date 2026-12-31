package org.github.bm.gateway.filter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.env.Environment;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

/**
 * 网关请求/响应日志过滤器。
 * <p>
 * 基于 WebFlux {@link GlobalFilter} 通过响应装饰器拦截响应体并打印。
 * <p>
 * 开关与截断长度均通过 Nacos 配置控制，且每次请求实时读取，修改后无需重启即可动态生效：
 * <ul>
 *   <li>{@code gateway.request-log.enabled}：是否开启日志，默认 false；</li>
 *   <li>{@code gateway.request-log.max-body-length}：响应体最大打印字节数，超过则省略剩余部分，默认 512。</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RequestLogFilter implements GlobalFilter, Ordered {

	private final Environment environment;

	/**
	 * 是否开启请求日志（实时读取，支持 Nacos 动态刷新）
	 */
	private boolean enabled() {
		return environment.getProperty("gateway.request-log.enabled", Boolean.class, Boolean.FALSE);
	}

	/**
	 * 响应体最大打印字节数（实时读取，支持 Nacos 动态刷新）
	 */
	private int maxBodyLength() {
		return environment.getProperty("gateway.request-log.max-body-length", Integer.class, 512);
	}

	@Override
	public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
		// 未开启日志，直接透传，零开销
		if (!enabled()) {
			return chain.filter(exchange);
		}

		long startNs = System.nanoTime();

		// 打印请求信息
		printRequest(exchange);

		// 包装响应，拦截响应体
		ServerHttpResponse originalResponse = exchange.getResponse();
		ServerHttpResponseDecorator decoratedResponse = new ServerHttpResponseDecorator(originalResponse) {
			@Override
			public Mono<Void> writeWith(org.reactivestreams.Publisher<? extends DataBuffer> body) {
				// 收集响应体字节，打印后原样回写到底层响应，确保响应数据正常下发
				return DataBufferUtils.join(body)
						.flatMap(buffer -> {
							byte[] bytes;
							try {
								bytes = readBytes(buffer);
								String content = formatBody(bytes);
								long tookMs = (System.nanoTime() - startNs) / 1_000_000;
								printResponse(exchange, getStatusCode() != null ? getStatusCode().value() : 0, content, tookMs);
							} finally {
								DataBufferUtils.release(buffer);
							}
							// 关键：把字节回写到底层响应
							DataBuffer dataBuffer = originalResponse.bufferFactory().wrap(bytes);
							return originalResponse.writeWith(Mono.just(dataBuffer));
						});
			}
		};

		return chain.filter(exchange.mutate().response(decoratedResponse).build());
	}

	/**
	 * 打印请求元信息（不读取请求体，避免影响下游转发）
	 */
	private void printRequest(ServerWebExchange exchange) {
		ServerHttpRequest request = exchange.getRequest();
		StringBuilder sb = new StringBuilder(256);
		sb.append("\n\n================  Gateway Request Start  ================\n");
		sb.append("===> {} {}\n");
		sb.append("===Query===  {}\n");
		sb.append("================  Gateway Request End    ================");
		log.info(sb.toString(),
				request.getMethod() != null ? request.getMethod().name() : "UNKNOWN",
				request.getURI().toString(),
				request.getQueryParams().toString());
	}

	/**
	 * 打印响应信息
	 */
	private void printResponse(ServerWebExchange exchange, int status, String body, long tookMs) {
		ServerHttpRequest request = exchange.getRequest();
		StringBuilder sb = new StringBuilder(256);
		sb.append("\n\n================  Gateway Response Start  ================\n");
		sb.append("<=== {} {} ({} ms)  status={}\n");
		sb.append("===Body===  {}\n");
		sb.append("================  Gateway Response End    ================");
		log.info(sb.toString(),
				request.getMethod() != null ? request.getMethod().name() : "UNKNOWN",
				request.getURI().getPath(),
				tookMs,
				status,
				body);
	}

	/**
	 * 读取 DataBuffer 中的字节（不消费原 buffer，由调用方负责 release）
	 */
	private byte[] readBytes(DataBuffer buffer) {
		ByteBuffer byteBuffer = ByteBuffer.allocate(buffer.readableByteCount());
		buffer.toByteBuffer(byteBuffer);
		return byteBuffer.array();
	}

	/**
	 * 格式化响应体，超过 {@link #maxBodyLength()} 则截断省略
	 */
	private String formatBody(byte[] bytes) {
		if (bytes == null || bytes.length == 0) {
			return "(empty)";
		}
		int maxLen = maxBodyLength();
		int length = bytes.length;
		if (length <= maxLen) {
			return new String(bytes, StandardCharsets.UTF_8);
		}
		// 截断，注意按字节截断可能切断多字节字符，这里按字符容错截取
		String truncated = new String(bytes, 0, maxLen, StandardCharsets.UTF_8);
		return truncated + String.format(" ...(省略剩余 %d 字节)", length - maxLen);
	}

	@Override
	public int getOrder() {
		// 优先级略低于最高，保证在路由前记录
		return Ordered.HIGHEST_PRECEDENCE + 1;
	}
}
