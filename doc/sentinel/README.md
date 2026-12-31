# Sentinel 使用手册

本模块提供 Sentinel 限流/熔断能力，规则通过 Nacos 持久化，重启不丢、变更实时下发。

## 一、背景

Sentinel 官方控制台默认只把规则推送到**客户端内存**，客户端重启后规则丢失。本项目通过 `sentinel-datasource-nacos` 将规则接入 Nacos，实现规则持久化：

- 客户端启动时从 Nacos 拉取规则并注册到 Sentinel；
- 运行期间 Nacos 上的规则变更实时下发刷新，无需重启；
- 规则以 Nacos 配置形式管理，天然支持版本回滚与多环境隔离（命名空间）。

> **核心原则：规则只改 Nacos，Sentinel 控制台只做只读监控。**
> 官方控制台只把规则推进客户端内存、不写任何外部存储，在控制台上改规则「改完重启就丢」，且不会同步到 Nacos。因此规则的事实来源统一为 Nacos。

## 二、快速开始

1. 在 Nacos 对应命名空间下新建配置（以 `bm-example` 服务为例）：

   | DataId | 格式 | 说明 |
   | --- | --- | --- |
   | `bm-example-flow-rules` | JSON | 流控规则 |
   | `bm-example-degrade-rules` | JSON | 熔断规则 |

   内容参考 [bm-example-flow-rules.json](bm-example-flow-rules.json)、[bm-example-degrade-rules.json](bm-example-degrade-rules.json)。

2. 启动服务，启动日志出现以下两行即表示规则接入成功：

   ```
   Sentinel 流控规则已接入 Nacos，DataId=[bm-example-flow-rules]...
   Sentinel 熔断规则已接入 Nacos，DataId=[bm-example-degrade-rules]...
   ```

3. 并发压测验证限流是否触发（见「五、验证限流是否生效」）。

## 三、DataId 约定

| 规则类型 | DataId 格式 | Group | 示例 |
| --- | --- | --- | --- |
| 流控规则 | `<服务名>-flow-rules` | DEFAULT_GROUP | `bm-example-flow-rules` |
| 熔断规则 | `<服务名>-degrade-rules` | DEFAULT_GROUP | `bm-example-degrade-rules` |

- **每个服务单独建一套**：DataId 带服务名，`bm-user` 读 `bm-user-flow-rules`，`bm-system` 读 `bm-system-flow-rules`，互不影响。
- 命名空间跟随项目既有配置 `spring.cloud.nacos.config.namespace`，无需在 DataId 中拼接环境。

## 四、规则字段说明

### 流控规则（FlowRule）

```json
{
  "resource": "flowLimitResource",   // 资源名，与限流目标一致（见「两套限流机制」）
  "grade": 1,                        // 1=QPS 限流，0=并发线程数限流
  "count": 10,                       // 阈值
  "controlBehavior": 0,              // 0=直接拒绝，1=Warm Up，2=匀速排队
  "limitApp": "default",             // 来源，default 表示不限来源
  "strategy": 0                      // 0=直接，1=关联，2=链路
}
```

### 熔断规则（DegradeRule）

```json
{
  "resource": "degradeTest",
  "grade": 2,                 // 0=平均响应时间，1=异常比例，2=异常数
  "count": 5,                 // 阈值（响应时间 ms / 比例 / 异常个数）
  "timeWindow": 10,           // 熔断时长（秒）
  "minRequestAmount": 5,      // 最小请求数
  "statIntervalMs": 1000,     // 统计窗口
  "slowRatioThreshold": 0.5   // 慢调用比例（grade=0 时生效）
}
```

## 五、验证限流是否生效

限流需要**并发**请求才能触发（QPS 阈值是「每秒」的维度，串行点击打不满阈值）。验证方法：

```bash
# 并发 30 个请求，超过 count 阈值的部分应返回 429「请求过于频繁」
for i in $(seq 1 30); do
  curl -s "http://127.0.0.1:8270/test/sentinel/flow/demo?id=$i" > /tmp/r_$i.txt &
done
wait
cat /tmp/r_*.txt | sort | uniq -c | sort -rn
rm -f /tmp/r_*.txt
```

预期：约 `count` 个请求返回 `200`，其余返回 `code=429`「请求过于频繁，请稍后再试」。

> 若想快速看到效果，可临时把 `count` 改成 `1`，连续点几次即触发限流。

## 六、两套限流机制（重要）

Sentinel 在 Spring MVC 下有两套**独立**的拦截机制，资源名体系不同，**不能混用**：

| 机制 | 拦截入口 | 资源名 | 是否需注册切面 |
| --- | --- | --- | --- |
| **URL 拦截** | `SentinelWebInterceptor`（starter 自动注册，拦截 `/**`） | URL 路径，如 `/test/sentinel/flow/demo` | 否 |
| **注解切面** | `SentinelResourceAspect`（AOP，拦截 `@SentinelResource`） | 注解 `value`，如 `flowLimitResource` | 是 |

- **不注册切面也能限流**：因为 `SentinelWebInterceptor` 会自动按 URL 拦截，规则 `resource` 填 URL 路径即可生效。
- **本项目采用「注解切面」方案**：`SentinelDataSourceConfig` 中已通过 `@Bean` 注册 `SentinelResourceAspect`，`@SentinelResource` 注解才会生效，规则 `resource` 需填注解 `value`（如 `flowLimitResource`）。

代码示例：

```java
@SentinelResource(value = "flowLimitResource")
@GetMapping("/flow/demo")
public ApiResponse<String> flowLimitTest(@RequestParam("id") String id) {
    return ApiResponse.ok("限流接口正常响应：" + id);
}
```

规则中的 `resource` 必须与 `@SentinelResource(value=...)` 完全一致（**大小写敏感**）。

限流/熔断触发时抛出的 `BlockException` 由 `GlobalErrorController` 全局兜底处理，返回统一 `ErrorResponse`，业务代码无需写 `blockHandler`/`fallback`。

## 七、关键实现说明

核心配置类：`bm-core` 模块下的 `SentinelDataSourceConfig`。

1. **`@ConditionalOnProperty`**：配置类随 `spring.cloud.sentinel.enabled` 开关加载。`enabled=false` 时不加载、不连 Nacos、零副作用；`true` 时才拉取规则。
2. **`NacosDataSource` 必须显式传 namespace**：`NacosDataSource(serverAddr, group, dataId, converter)` 构造方法内部只设置 serverAddr，**不携带 namespace**，会去读 `public` 命名空间。规则配置在独立命名空间（dev/test/prod）时必须改用 `(Properties, group, dataId, converter)` 构造并 `properties.setProperty("namespace", ...)`，否则规则读不到（表现为 `FlowRuleManager` 为空、限流不触发）。本项目已按此方式处理。
3. **`SentinelResourceAspect` 需手动注册**：Spring Cloud Alibaba 的 Sentinel starter **不会自动注册**该切面，本项目已在配置类中通过 `@Bean` 注册，让 `@SentinelResource` 注解生效。

## 八、让「控制台修改」也持久化（可选）

当前方案解决的是「规则持久化 + 重启不丢 + Nacos 下发」。若仍希望 Sentinel 控制台可视化新增规则并自动落 Nacos，需改造控制台源码的推送模式（将 `FlowRuleV2Provider#publishRules` 等改为写入 Nacos），成本较高、需长期维护定制版 Dashboard。

**推荐做法**：把规则当作「配置」在 Nacos 中管理（走发布、灰度、回滚），Sentinel 控制台仅作只读监控。这样规则变更可审计、可回滚，更符合生产治理要求。

## 九、注意事项

1. **规则只改 Nacos**：Sentinel 控制台建的规则只进客户端内存，不写 Nacos，重启即丢。所有规则增删改统一在 Nacos 控制台进行。
2. **启动兜底**：若 Nacos 不可达，规则加载失败不会阻断服务启动（仅记录错误日志），但此时限流规则不生效。关键接口建议额外提供启动默认规则兜底。
3. **版本对齐**：`sentinel-datasource-nacos` 版本由 Spring Cloud Alibaba BOM 中的 `sentinel.version` 统一管理，不要手动升版本。
4. **资源名一致性**：规则里的 `resource` 必须与代码 `@SentinelResource(value=...)` 一致（大小写敏感），否则规则不生效。
5. **多环境**：不同环境使用不同 Nacos 命名空间，各自维护规则，互不干扰。
