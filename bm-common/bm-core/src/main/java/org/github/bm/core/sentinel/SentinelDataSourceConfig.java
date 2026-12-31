package org.github.bm.core.sentinel;

import com.alibaba.csp.sentinel.datasource.ReadableDataSource;
import com.alibaba.csp.sentinel.datasource.nacos.NacosDataSource;
import com.alibaba.csp.sentinel.slots.block.degrade.DegradeRule;
import com.alibaba.csp.sentinel.slots.block.degrade.DegradeRuleManager;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRule;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRuleManager;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.github.bm.base.launch.NacosConstant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Properties;

/**
 * Sentinel 规则 Nacos 持久化配置。
 * <p>
 * 作用：把 Sentinel 的流控（flow）与熔断（degrade）规则接入 Nacos，解决「控制台创建的规则
 * 重启后丢失」的问题。规则以 JSON 形式存放在 Nacos，DataId 约定为 {@code <服务名>-flow-rules}、
 * {@code <服务名>-degrade-rules}，Group 与命名空间跟随项目既有的 Nacos 配置。
 * <p>
 * 客户端启动时从 Nacos 拉取规则注册到 Sentinel；运行期间 Nacos 上的规则变更会实时下发并刷新，
 * 无需重启服务。
 * <p>
 * 说明：
 * <ul>
 *   <li>仅在 {@code spring.cloud.sentinel.enabled=true} 时生效（与项目 Sentinel 总开关联动）；
 *       关闭时本类不加载，不会建立多余的 Nacos 连接或打印规则缺失日志。</li>
 *   <li>这里只演示流控 + 熔断两类最常用的规则；热点（ParamFlow）、系统（System）、授权（Authority）
 *       规则可用同样的方式分别接入 ParamFlowRuleManager / SystemRuleManager / AuthorityRuleManager。</li>
 *   <li>Nacos 配置中 DataId 需要区分环境，命名空间已由 {@code spring.cloud.nacos.config.namespace} 决定，
 *       无需在 DataId 中再拼接环境。</li>
 *   <li>规则 JSON 示例见 {@code doc/sentinel/bm-example-flow-rules.json}。</li>
 * </ul>
 *
 * @author HuangZhongYao
 */
@Slf4j
@Configuration
@ConditionalOnProperty(name = "spring.cloud.sentinel.enabled", havingValue = "true")
public class SentinelDataSourceConfig {

    /**
     * 应用名（用于拼接 DataId，如 bm-example-flow-rules）
     */
    @Value("${spring.application.name}")
    private String appName;

    /**
     * Nacos 配置中心地址
     */
    @Value("${spring.cloud.nacos.config.server-addr}")
    private String serverAddr;

    /**
     * Nacos 用户名
     */
    @Value("${spring.cloud.nacos.username}")
    private String nacosUsername;

    /**
     * Nacos 密码
     */
    @Value("${spring.cloud.nacos.password}")
    private String nacosPassword;

    /**
     * Nacos 配置中心命名空间（跟随项目环境）
     */
    @Value("${spring.cloud.nacos.config.namespace}")
    private String namespace;

    /**
     * Nacos 配置分组，复用项目统一的 DEFAULT_GROUP
     */
    @Value("${spring.cloud.nacos.config.group:" + NacosConstant.NACOS_CONFIG_GROUP + "}")
    private String group;

    /**
     * 流控规则 DataId 后缀
     */
    private static final String FLOW_RULE_SUFFIX = "-flow-rules";

    /**
     * 熔断规则 DataId 后缀
     */
    private static final String DEGRADE_RULE_SUFFIX = "-degrade-rules";

    /**
     * 构建 Nacos 客户端连接配置（含命名空间）。
     * <p>
     * 关键：{@link NacosDataSource} 的 {@code (serverAddr, group, dataId, converter)} 构造方法
     * 内部只设置 serverAddr，不携带 namespace，导致读取的是 public 命名空间。而本项目的
     * Sentinel 规则配置存放在独立的命名空间（dev/test/prod），必须显式传入 namespace 才能读到。
     */
    private Properties buildNacosProperties() {
        Properties properties = new Properties();
        properties.setProperty("serverAddr", serverAddr);
        properties.setProperty("namespace", namespace);
        properties.setProperty("username", nacosUsername);
        properties.setProperty("password", nacosPassword);
        return properties;
    }

    /**
     * 启动时从 Nacos 加载流控规则并注册到 Sentinel。
     */
    @PostConstruct
    public void initFlowRules() {
        try {
            ReadableDataSource<String, List<FlowRule>> flowRuleDataSource =
                    new NacosDataSource<>(buildNacosProperties(), group, appName + FLOW_RULE_SUFFIX,
                            source -> JSON.parseObject(source, new TypeReference<List<FlowRule>>() {
                            }));
            FlowRuleManager.register2Property(flowRuleDataSource.getProperty());
            log.info("Sentinel 流控规则已接入 Nacos，DataId=[{}]，Group=[{}]，namespace=[{}]",
                    appName + FLOW_RULE_SUFFIX, group, namespace);
        } catch (Exception e) {
            // 流控规则加载失败不影响服务启动，仅记录日志，避免 Nacos 短暂不可用时阻断启动
            log.error("Sentinel 流控规则接入 Nacos 失败，DataId=[{}]，请检查 Nacos 配置是否存在", appName + FLOW_RULE_SUFFIX, e);
        }
    }

    /**
     * 启动时从 Nacos 加载熔断规则并注册到 Sentinel。
     */
    @PostConstruct
    public void initDegradeRules() {
        try {
            ReadableDataSource<String, List<DegradeRule>> degradeRuleDataSource =
                    new NacosDataSource<>(buildNacosProperties(), group, appName + DEGRADE_RULE_SUFFIX,
                            source -> JSON.parseObject(source, new TypeReference<List<DegradeRule>>() {
                            }));
            DegradeRuleManager.register2Property(degradeRuleDataSource.getProperty());
            log.info("Sentinel 熔断规则已接入 Nacos，DataId=[{}]，Group=[{}]，namespace=[{}]",
                    appName + DEGRADE_RULE_SUFFIX, group, namespace);
        } catch (Exception e) {
            log.error("Sentinel 熔断规则接入 Nacos 失败，DataId=[{}]，请检查 Nacos 配置是否存在", appName + DEGRADE_RULE_SUFFIX, e);
        }
    }
}
