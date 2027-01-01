<p align="center">
  <a href="https://github.com/HuangZhongYao/boot-manage_for-cloud">
    <img alt="Boot Manage Admin Logo" width="200" src="./doc/picture/logo.png">
  </a>
</p>
<p align="center">
  <a href="./LICENSE">
    <img alt="MIT License" src="./doc/picture/license.svg"/>
  </a>
  <a href="https://github.com/HuangZhongYao/boot-manage_for-cloud" >
    <img alt="GitHub" width="20" src="./doc/picture/github.svg" >
  </a>
  <a href="https://gitee.com/smog_huang/boot-manage_for-cloud" >
    <img alt="Gitee" width="20" src="./doc/picture/gitee.svg" >
  </a>
</p>

# boot-manage (bm 后台管理系统模板--cloud版)

## 一、项目介绍
boot-manage admin 是一款极简风格的微服务架构后台管理模板。    
后端基于Java17、SpringBoot 3、SpringCloud Alibaba 轻量级实现只需要安装Nacos、Redis、MySQL即可启动。
内置集成分布式事务（Seata AT / TCC / XA 示例）、流量控制组件开箱即用  
前端使用 Vite + Vue3 + Naive UI + Pinia + Unocss + 无 Typescript降低门槛。

#### 技术栈
- <img width="20" src="./doc/picture/java.svg" > Java 17
- <img width="20" src="./doc/picture/springboot.svg" > SpringBoot 3.2.x
- <img width="20" src="./doc/picture/mybatis.svg" > Mybatis-Plus
- <img width="16" src="./doc/picture/jwt.svg" > JWT
- <img width="20" src="./doc/picture/swagger.svg" > knife4j-ui + Swagger 3
- <img width="20" src="./doc/picture/redis.svg" > Redis
- <img width="20" src="./doc/picture/mysql.svg" > MySQL 8

#### 特性
- 😋 遵守Restful API风格 。
- 😀 使用当前最新技术 Java17 + SpringBoot 3.x 。
- 😉 封装参数验证注解 ，基于`validation`封装常用非空、手机号、车牌号、邮箱、中文、非中文、IP、MAC... 常见类型数据参数验证, 减少90%校验参数代码。 源码中几乎很少看到判断参数的代码。
- 🍗 封装通用DTO ， 对于基础字段无需重复定义只需继承 `BaseXXXDTO`。
- 🤣 扩展Mybatis BaseMapper 查询结果转换类型、函数处理、批量操作。
- 🍔 封装`mapstruct`、`modelmapper`对象转换工具 ， VO、DTO、Entity之间互相转换一行代码搞定，结合函数式接口还可以在转换时添加逻辑。
- ⏲  LocalDateTime ， 日期类型使用Java8 更安全的LocalDateTime， 配置jackson消息转换器解决Java8 LocalDateTime序列化时`'T'`。

#### 配套前端
前端项目使用Vue3 + JavaScript 构建  

技术栈:
- <img width="16" src="./doc/picture/vue.svg" > Vue 3
- <img width="20" src="./doc/picture/pinia.svg" > Pinia
- <img width="16" src="./doc/picture/naiveui.svg" > Naive ui
- <img width="20" src="./doc/picture/unocss.svg" > Unocss

源码
- 源码 GitHub: [https://github.com/HuangZhongYao/boot-manage-ui_for-cloud](https://github.com/HuangZhongYao/boot-manage-ui_for-cloud)
- 源码 Gitee: [https://gitee.com/smog_huang/boot-manage-ui_for-cloud](https://gitee.com/smog_huang/boot-manage-ui_for-cloud)

## 二、架构图
![BM架构图.png](doc/picture/BM%E6%9E%B6%E6%9E%84%E5%9B%BE.png)

## 三、项目结构

```text
├─bm-auth                                                           #认证服务
├─bm-common                                                         #公共模块 工具类、常量、枚举、基类、启动器等
│  ├─bm-base                                                        #基础模块 实体/DTO/VO/枚举基类、常量、工具类、参数校验注解等（无数据源、无中间件依赖）
│  ├─bm-core                                                        #核心配置模块 mvc、过滤器、全局异常处理、sentinel、feign、knife4j 等配置
│  ├─bm-mybatis                                                     #持久层模块 mybatis-plus + 动态数据源 + 数据库驱动，按需引入
│  └─bm-cache                                                       #缓存模块 redis 能力（RedisTemplate 配置 + IRedisService），按需引入
├─bm-gateway                                                        #网关服务
├─bm-ops                                                            #Devops服务合集 如调度中心、监控服务、日志服务
│  └─bm-admin                                                       #SpringBoot Admin服务 监控和管理Spring Boot应用
├─bm-service                                                        #微服务合集
│  ├─bm-example                                                     #example服务 演示模块（含 Seata 分布式事务示例）
│  ├─bm-resource                                                    #资源服务 管理文件、数据源、短信配置、邮件配置等
│  ├─bm-system                                                      #系统服务 字典、组织、角色、菜单、公告通知等
│  ├─bm-user                                                        #用户服务 用户管理
│  └─bm-websocket                                                   #socket服务 长链接消息推送、在线用户管理
├─bm-service-api                                                    #服务对外暴露api合集 FeignClient、实体、DTO、VO等
│  ├─bm-example-api                                                 #example服务api
│  ├─bm-resource-api                                                #资源服务api
│  ├─bm-system-api                                                  #系统服务api
│  ├─bm-user-api                                                    #用户服务api
│  └─bm-websocket-api                                               #socket服务api
└─doc                                                               #文档
│   ├─nacos                                                         #Nacos 初始化配置
│   │─nginx                                                         #Nginx 配置
│   │─seata                                                         #Seata 配置
│   │  │─application.yml                                            #Seata 服务端配置文件
│   │  │─seata-2.0.0.sql                                            #seata 数据库初始化脚本
│   │  │─undo_log.sql                                               #AT 模式 undo_log 表创建脚本
│   │  └─tcc_fence_log.sql                                          #TCC 模式防悬挂表创建脚本
│   │─sql                                                           #SQL脚本
│   │  └─bm-initial-mysql.sql                                       #项目初始化脚本
└─README.md                                                         #项目自述文件
```

## 四、快速开始
### 环境要求
| 名称 | 版本     | 必要 | 说明 |
| --- |--------|----|--|
| JDK | &gt;= 17 | 是  | 建议JDK 17 |
| Maven | 3.8.x  | 是  |  |
| MySQL | 8.x.x  | 是  |  |
| Redis | 6.x.x  | 是  |  |
| Nacos | &gt;= 2.3.2 | 是  |  |
| Seata | &gt;= 2.0.0 | 否  | 建议2.0.0（客户端为2.1.0），默认AT模式，非必要安装不影响启动 |
| Sentinel | &gt;= 1.8.6 | 否  | 非必要安装不影响启动；限流规则已接入 Nacos 持久化，详见 [doc/sentinel/README.md](doc/sentinel/README.md) |

### 启动项目
#### 配置中间件
  - 初始化数据库  
    创建数据库`bm`字符集`utf8mb4`排序规则`utf8mb4_general_ci`并导入 [doc/bm-initial-mysql.sql](doc/sql/bm-initial-mysql.sql)
  - 启动Redis  
  - 启动Nacos  
    导入nacos配置[doc/nacos/]()目录下的配置
  - 启动Sentinel (可选)
  - 启动Seata (可选)  
    导入 [doc/seata/seata-2.0.0.sql](doc/seata/seata-2.0.0.sql) 后使用 [doc/seata/application.yml](doc/seata/application.yml) 启动；AT 模式需在业务库创建 [undo_log](doc/seata/undo_log.sql)，TCC 模式需创建 [tcc_fence_log](doc/seata/tcc_fence_log.sql)，详见 [开发文档.md](开发文档.md) 第六节
#### 修改配置
- nacos配置  
 修改`bm.yml` 中数据源、Redis 连接信息 
    ```yaml
    bm:
      # 安全配置
      security:
        # 跳过鉴权的uri路径
        skip-url:
         - /bm-example/**
         - /bm-websocket/**
         - /**/v3/api-docs
         - /**/v2/api-docs
         - /bm-auth/auth/login
         - /bm-auth/auth/refreshToken
         - /bm-datareport/ureport/**
         - /ureport/preview
         - /favicon.ico
         - /bm-auth/encryption/getEncryptionPublicKey
        token:
          # token密钥
          secret: "zuuzYao-bm.9d4c8b1e3f5d7a0b2c9d8e7f6a5b"
          # token前缀
          prefix: "Bearer "
        # 内部调用认证配置
        internal-valid:
          # 开启后服务调用只能由服务之间发起调用,外部不能调用! 适用于网关和服务都暴露在外网中情况
          enable: false
          # 认证令牌
          token: "bm-internal-token-zuuzYao-bm-Z2l0aHViLXp1dXVZYW8="
      # 定义数据源
      datasource:
        url: jdbc:mysql://127.0.0.1:3306/bm?useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai
        username: root
        password: "123456"
      # redis数据源
      data:
        redis:
          host: 127.0.0.1
          port: 6379
          password: 
          database: 15
    ```
- 启动常量 [LauncherConstant.java](bm-common/src/main/java/org/github/bm/common/launch/LauncherConstant.java)  
    修改dev环境Nacos启动参数   
    Sentinel 等不是必要的如果用到则配置,不配置也不影响项目启动
    ```java
    public interface LauncherConstant {
    
        interface NacosConstant {
            /**
             * nacos用户名如果开启认证则填写
             */
            String NACOS_USERNAME = "";
            /**
             * nacos密码如果开启认证则填写
             */
            String NACOS_PASSWORD = "";
            /**
             * nacos dev 命名空间 id ,为空为public
             */
            String NACOS_DEV_NAMESPACE = "9a019fa4-2b71-48d1-bf7c-23f4e4c0395a";
    
            /**
             * nacos test 命名空间 id ,为空为public
             */
            String NACOS_TEST_NAMESPACE = "3ae2a34e-8ac6-46c3-bcb5-1c4eb6195dcf";
    
            /**
             * nacos prod 命名空间 id ,为空为public
             */
            String NACOS_PROD_NAMESPACE = "a64b1361-f8c7-46d9-95c7-ea2ad9d336b4";
    
            /**
             * nacos dev 地址
             */
            String NACOS_DEV_ADDR = "127.0.0.1:8848";
    
            /**
             * nacos prod 地址
             */
            String NACOS_PROD_ADDR = "192.168.1.219:8848";
    
            /**
             * nacos test 地址
             */
            String NACOS_TEST_ADDR = "192.168.1.219:8848";
        }
    
        interface SentinelConstant {
            /**
             * sentinel dev 地址
             */
            String SENTINEL_DEV_ADDR = "127.0.0.1:8858";
    
            /**
             * sentinel prod 地址
             */
            String SENTINEL_PROD_ADDR = "192.168.1.219:8858";
    
            /**
             * sentinel test 地址
             */
            String SENTINEL_TEST_ADDR = "192.168.1.219:8858";
        }
    }
    ```
#### 启动服务
启动全部服务没有先后顺序
- 启动 网关服务`GateWayApplication`
- 启动 认证服务`AuthApplication`
- 启动 系统服务`SystemApplication`
- 启动 用户服务`UserApplication`
- 启动 资源服务`ResourceApplication`
- 启动 WebSocket服务`WebSocketApplication`
- 启动 Springboot监控服务`AdminApplication` 可选
- 启动 演示服务`ExampleApplication` 可选  


### 编译打包

```shell
# 全部打包
mvn clean package

# 打包指定模块 bm-gateway
mvn clean package -pl bm-gateway -am

# 打包指定模块 bm-system
mvn clean package -pl bm-service/bm-system -am

```

### 网关请求日志
网关服务 `bm-gateway` 内置请求/响应日志过滤器（`RequestLogFilter`），打印请求方法、路径、Query 参数、响应状态码与响应体。
基于 WebFlux `GlobalFilter` 实现，通过 Nacos 配置开关，**修改后实时生效，无需重启**。

在网关的 Nacos 配置文件中配置：
```yaml
gateway:
  request-log:
    # 是否打印网关请求/响应日志，生产环境推荐关闭
    enabled: true
    # 响应体最大打印字节数，超出省略剩余部分
    max-body-length: 1024
```

说明：
- `enabled`：总开关，默认 `false`。设为 `false` 时过滤器直接透传，零开销。
- `max-body-length`：响应体最大打印字节数，默认 `512`。响应体超过该长度时，只打印前 N 字节并追加 `...(省略剩余 N 字节)`。
- 请求体默认不读取（避免缓存 body 影响下游转发），如需打印请求体请自行扩展。

> ⚠️ 注意：当前实现会将响应体整体缓冲到内存再打印，对 JSON/文本接口无影响；若有大文件下载、SSE 等流式响应走网关，建议对非 `application/json`/`text/*` 的响应关闭 body 收集，防止内存占用过高。

### 分布式事务（Seata）
在 Nacos `bm.yml` 中将 `seata.enabled` 设为 `true` 即可启用，默认 **AT 模式**；模式切换通过 `seata.data-source-proxy-mode`（`AT` / `XA`）全局配置。完整配置、模式对比与注意事项见 [开发文档.md](开发文档.md) 第六节。

演示代码：[ExampleGlobalTransactionsController.java](bm-service/bm-example/src/main/java/org/github/bm/example/web/ExampleGlobalTransactionsController.java)（`bm-example`，端口 `8270`）

| 模式 | 演示接口 | 说明 |
| --- | --- | --- |
| AT | `GET /test/transactions/?simulateFailure=true` | `@GlobalTransactional` 跨表事务，`simulateFailure=true` 验证 `undo_log` 回滚 |
| `@GlobalLock` | `GET /test/transactions/at/global-lock` | 本地事务检查 AT 全局锁，防止脏写 |
| TCC | `GET /test/transactions/tcc?simulateFailure=true` | Try / Confirm / Cancel 两阶段，配合 `tcc_fence_log` 防悬挂 |
| XA | `GET /test/transactions/xa?simulateFailure=true` | 需先配置 `seata.data-source-proxy-mode: XA` 并重启 |

> ⚠️ 注意：目前仅 `bm-example` 引入 Seata starter，Feign 下游服务（如 `bm-resource`）需同样引入才能透传 XID 并参与全局回滚；Saga 模式未引入 `seata-saga-engine`，暂未提供示例。

## 五、参考文档
#### SpringBoot、SpringCloud Alibaba、SpringCloud及组件[版本选择参考](https://sca.aliyun.com/docs/2023/overview/version-explain/)
![img.png](doc/picture/img.png)

#### 