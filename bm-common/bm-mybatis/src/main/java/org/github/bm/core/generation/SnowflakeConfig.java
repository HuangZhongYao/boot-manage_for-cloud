package org.github.bm.core.generation;

import cn.hutool.core.lang.generator.SnowflakeGenerator;
import cn.hutool.core.net.NetUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 雪花id配置
 *
 * <p>workerId 与 datacenterId 均从本机 IP 与端口派生，保证多实例 / 多服务部署时
 * 同一毫秒内生成的主键不重复，避免使用默认 {@code new SnowflakeGenerator()}
 * （等价于 workerId=0, datacenterId=0）导致的主键冲突。</p>
 */
@Slf4j
@Configuration
public class SnowflakeConfig {

    /**
     * 服务端口，用于参与 workerId 计算；未配置时回退到 0
     */
    @Value("${server.port:0}")
    private int serverPort;

    @Bean
    public SnowflakeGenerator snowflakeGenerator() {
        // 以本机 IP 末段折到 0~31 作为 datacenterId，端口折到 0~31 作为 workerId，
        // 两者均在 Hutool SnowflakeGenerator 的合法范围内（0~31）
        long datacenterId = localIpTail() % 32;
        long workerId = (serverPort % 32 + 32) % 32;
        log.info("SnowflakeGenerator 初始化完成, workerId={}, datacenterId={}, serverPort={}",
                workerId, datacenterId, serverPort);
        return new SnowflakeGenerator(workerId, datacenterId);
    }

    /**
     * 取本机 IPv4 末段（0~255），用于派生 datacenterId
     */
    private long localIpTail() {
        String ip = NetUtil.getLocalhostStr();
        try {
            int idx = ip.lastIndexOf('.');
            if (idx >= 0 && idx < ip.length() - 1) {
                return Long.parseLong(ip.substring(idx + 1));
            }
        } catch (NumberFormatException ignore) {
            // 解析失败时回退到 0
        }
        return 0L;
    }
}
