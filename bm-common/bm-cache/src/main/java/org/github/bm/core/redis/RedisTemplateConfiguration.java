package org.github.bm.core.redis;

import lombok.extern.slf4j.Slf4j;
import org.github.bm.core.service.IRedisService;
import org.github.bm.core.service.impl.RedisServiceImpl;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureBefore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;

/**
 * RedisTemplate 配置
 * <p>
 * 提供两种序列化策略，按场景选用：
 * <ul>
 *   <li>{@code stringRedisTemplate} / {@code IRedisService}：key、value 均为 String，用于 token、验证码、计数等纯字符串场景，跨服务（auth 写、gateway 读）存取一致。</li>
 *   <li>{@code redisTemplate}：key 为 String、value 为 JSON，用于缓存对象（配合 {@code @Cacheable} 或直接存对象）。</li>
 * </ul>
 */
@Slf4j
@EnableCaching
@AutoConfiguration
@AutoConfigureBefore(RedisAutoConfiguration.class)
public class RedisTemplateConfiguration {

	/**
	 * 对象缓存专用：key 用 String，value 用 JSON 序列化。
	 * 用于缓存 Java 对象，配合 {@code @Cacheable} 或直接存储对象。
	 */
	@Bean(name = "redisTemplate")
	@ConditionalOnMissingBean(name = "redisTemplate")
	public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory redisConnectionFactory) {
		RedisTemplate<String, Object> redisTemplate = new RedisTemplate<>();
		StringRedisSerializer stringSerializer = new StringRedisSerializer();
		GenericJackson2JsonRedisSerializer jsonSerializer = new GenericJackson2JsonRedisSerializer();
		// key 序列化
		redisTemplate.setKeySerializer(stringSerializer);
		redisTemplate.setHashKeySerializer(stringSerializer);
		// value 序列化：JSON
		redisTemplate.setValueSerializer(jsonSerializer);
		redisTemplate.setHashValueSerializer(jsonSerializer);
		redisTemplate.setConnectionFactory(redisConnectionFactory);
		log.info("RedisTemplate（JSON value）加载完成");
		return redisTemplate;
	}

	/**
	 * 字符串缓存专用：key、value 均为 String。
	 * 用于 token、验证码、计数等纯字符串场景，保证跨服务存取一致。
	 */
	@Bean(name = "stringRedisTemplate")
	@ConditionalOnMissingBean(name = "stringRedisTemplate")
	public StringRedisTemplate stringRedisTemplate(RedisConnectionFactory redisConnectionFactory) {
		StringRedisTemplate stringRedisTemplate = new StringRedisTemplate();
		stringRedisTemplate.setConnectionFactory(redisConnectionFactory);
		log.info("StringRedisTemplate（String value）加载完成");
		return stringRedisTemplate;
	}

	@Bean
	public CacheManager cacheManager(RedisConnectionFactory redisConnectionFactory) {
		// Spring Cache 缓存对象，value 用 JSON 序列化，key 用 String
		RedisCacheConfiguration redisCacheConfiguration = RedisCacheConfiguration.defaultCacheConfig()
				.entryTtl(Duration.ofHours(1))
				.serializeKeysWith(RedisSerializationContext.SerializationPair
						.fromSerializer(new StringRedisSerializer()))
				.serializeValuesWith(RedisSerializationContext.SerializationPair
						.fromSerializer(new GenericJackson2JsonRedisSerializer()));
		return RedisCacheManager
				.builder(RedisCacheWriter.nonLockingRedisCacheWriter(redisConnectionFactory))
				.cacheDefaults(redisCacheConfiguration).build();
	}

	/**
	 * 字符串缓存服务，内部绑定 StringRedisTemplate，语义为纯字符串。
	 */
	@Bean
	@ConditionalOnBean(StringRedisTemplate.class)
	public IRedisService redisUtils(StringRedisTemplate stringRedisTemplate) {
		log.info("注册 IRedisService 中...");
		return new RedisServiceImpl(stringRedisTemplate);
	}

}
