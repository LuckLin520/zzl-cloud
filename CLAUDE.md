# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 技术栈与版本

Spring Cloud Alibaba 微服务工程，版本组合固定（升级时三者须同步）：

- JDK **25**、Spring Boot **4.0.8**、Spring Cloud **2025.1.0**、Spring Cloud Alibaba **2025.1.0.0**
- Spring Cloud Gateway **5.x**（依赖 `spring-cloud-starter-gateway-server-webflux`，配置前缀为 `spring.cloud.gateway.server.webflux`，**不是** 旧版的 `spring.cloud.gateway.routes`）
- 其余依赖（MyBatis-Plus、Sa-Token + `sa-token-redis-template`、MapStruct、Hutool（密码 BCrypt）、Knife4j、`commons-pool2`（Lettuce 连接池））版本见 `pom.xml`，不用记
- **Knife4j 用的是社区 fork**：groupId 是 `com.baizhukui`（Knife4j Next），artifactId 为 `knife4j-openapi3-boot4-spring-boot-starter`，**不是** 官方的 `com.github.xiaoymin:knife4j-openapi3-jakarta-spring-boot-starter` —— 详见下文「Knife4j 注意事项」
- **Jackson 3**（`tools.jackson.*` 包，3.0.2），**不是** Jackson 2（`com.fasterxml.jackson.*`）—— 详见下文「Jackson 3 注意事项」

父 `pom.xml` 已配置阿里云 Maven 源；无 `mvnw` 包装器。

本机 git bash 的 PATH 里**没有** `mvn`，可用的 Maven 是 Maven Wrapper 缓存的发行版，跑任何 mvn 命令前先加 PATH：

```bash
export PATH="/c/Users/Administrator/.m2/wrapper/dists/apache-maven-3.9.16/56ba1f9f/bin:$PATH"
```

JDK25目录：D:\PROJECT_ENV\amazon_corretto_jdk-25.0.4.1

## 常用命令

```bash
# 整体编译（根目录）
mvn -q clean install -DskipTests

# 仅编译某模块及其依赖
mvn -q -pl service-sooboo/service-sooboo-server -am clean install -DskipTests

# 本地运行（需先 install common 与 api 模块）
mvn -pl service-sooboo/service-sooboo-server spring-boot:run
mvn -pl service-gateway spring-boot:run
```

依赖关系决定构建顺序：`common-base` → `common-app` / `service-sooboo-api` → `service-sooboo-server` / `service-gateway`。改了 `common-*` 或 `*-api` 后，消费方要重新 `install` 才能拿到新代码。

## 部署（deploy.sh）

把本地构建产物发布到生产服务器：比对 `Dockerfile`/`docker-compose.yml`（相同则跳过）→ 上传 jar（同名先备份）→ `docker compose up -d --build <服务>` 重建镜像重启容器。

- 目标：从项目根目录 `.env` 读取 `SSH_HOST` / `SSH_PORT` / `SSH_USER` / `REMOTE_BASE`（本机已配 SSH 免密，可非交互执行）
- 服务序号（顺序固定）：`1` = `service-sooboo`，`2` = `service-gateway`，`3` = `service-geo`
- 非交互执行：

  ```bash
  mvn clean install -DskipTests
  printf '1\ny\nn\n' | bash deploy.sh
  ```

- 回滚：远端旧 jar 备份为 `<名>-<时间戳>.jar`，`mv` 回去再 `docker compose up -d --build <服务>`
- **注意**：重建容器会清空 sa-token 的 token，前端需重新登录一次，属预期

### 约定：用户说「发布/部署某服务」

直接执行：`mvn clean install -DskipTests` → `bash deploy.sh` 喂对应序号 → 只回报结果（构建是否成功、容器是否 Up、启动日志有无异常），**不要额外做端到端验证或长篇分析**，除非用户明确要求。

## 模块结构

```
zzl-cloud (pom)
├── common (pom)
│   ├── common-base    基础设施：R、BaseDO、BusinessException、CodeEnum、BeanTool、PasswordUtil、BootstrapPrint
│   └── common-app     全局配置：JacksonConfig、MybatisPlusConfig、SwaggerConfig、GlobalExceptionHandler、BeanConfig
├── service-sooboo (pom)
│   ├── service-sooboo-api     对外契约：@HttpExchange Client + DTO/VO
│   └── service-sooboo-server  服务端实现，端口 8082
├── service-gateway            API 网关，端口 888，reactive/webflux
├── service-paytest            PayPal 沙箱测试服务，端口 8083
└── service-geo                IP 归属地 + 全球行政区划开放 API，端口 8084
```

**契约分层约定**：`*-api` 模块只放接口契约（`@HttpExchange` Client、DTO、VO），不含实现；`*-server` 依赖对应 `*-api`。服务间调用通过 `@HttpExchange` 接口（Spring HTTP Interface），不要在 server 模块里重复定义对外 DTO/VO。

## 包命名约定

- 公共模块：`com.zzl.commonbase.*` / `com.zzl.commonapp.*`
- 网关：`com.zzl.gateway.*`
- 业务服务：`com.zzl.<serviceName>.*`（如 `com.zzl.sooboo.*`），子包固定为 `controller` / `service`(+`service.impl`) / `mapper` / `model.entity|dto|vo` / `convert` / `config`
- MyBatis-Plus 实体别名扫描 `com.zzl.${spring.application.name}.model.entity`（见 application.yaml），**服务名必须与包名尾段一致**

## 关键架构约定

**接口统一用 POST**：全项目所有 HTTP 接口一律 `@PostMapping`，不使用 GET/PUT/DELETE。查询类接口也用 POST，参数走 `@RequestBody`（定义对应 query DTO），不用 `@RequestParam`/`@PathVariable`。这与网关加解密过滤器（只对非 GET 且带 body 的请求解密）配合，保证请求体可被统一加解密。新建接口务必遵守此约定。

**统一返回 `R<T>`**（`common-base` 的 `com.zzl.commonbase.utils.R`）：所有 Controller 返回 `R.ok(data)` / `R.error(...)`。`GlobalExceptionHandler`（`common-app`）已兜底 `Exception`/`BusinessException`/校验异常/数据完整性异常，业务异常请抛 `BusinessException`。

**实体基类 `BaseDO`**：`id`（`IdType.ASSIGN_ID`，雪花算法）、`createTime`、`updateTime`（`FieldFill.INSERT` / `INSERT_UPDATE`，由 `MyMetaObjectHandler` 自动填充）。业务 DO 继承它，不要再重复定义这三个字段。

**MyBatis-Plus 拦截器**（`MybatisPlusConfig`）：分页 + 乐观锁 + 防全表更新删除；`dev` profile 额外加载 `MybatisPlusLogInterceptor` 打印 SQL。新增拦截器在这里统一加。

**Sa-Token 鉴权**：每个业务服务在 `config/SaTokenConfigure` 里用 `SaInterceptor` 配置放行路径（如 `/auth/login`、`/auth/regist`），其余路径 `StpUtil.checkLogin()`。Token 通过 `Authorization` 头（Bearer 前缀）传递。

**密码加密用 `PasswordUtil`**（`common-base` 的 `com.zzl.commonbase.utils.PasswordUtil`）：`encode(raw)` / `matches(raw, encoded)`，底层是 Hutool 的 `cn.hutool.crypto.digest.BCrypt`。项目**不依赖 Spring Security**（`spring-security-crypto` 已移除），不要再引入 `PasswordEncoder`。密文为 `$2a$10$...`，与 `BCryptPasswordEncoder()` 默认参数一致，历史密文可直接校验。不要用 sa-token 自带的 `cn.dev33.satoken.secure.BCrypt` —— 该类已废弃、官方不再维护。

**网关加解密**（`service-gateway`）：`lin-crypto.enabled=true` 时，`GlobalRequestFilter`（`@Order(-9)`）对非 GET 且不在白名单的请求解密请求体——**密钥在请求体内携带**（`base64(IV||RSA(AES key)||AES-CBC 密文)`，RSA PKCS1v1.5/AES-128-CBC，私钥由环境变量 `CRYPTO_PRIVATE_KEY` 注入，勿提交仓库），并把 AES key 存 exchange；`GlobalResponseFilter` 用同一密钥加密响应体（`base64(IV||密文)`）。**GET 不参与加解密**（sooboo 约定，查询接口一律 POST；GET 打到加密路径会因响应无密钥而 500）；客户端空参数也要加密空体（`''`），否则网关解不出密钥。前端需配合加解密；调试接口可加白名单或关 `lin-crypto.enabled`。

## service-geo（IP 归属地 + 全球行政区划 + 开放平台）

开放 API 服务（Sa-Token 用户体系 + API Key 按次计费 + Next.js 门户），包 `com.zzl.geo.*`，应用名 `geo`，数据库 `geo`（JDBC 参数 `createDatabaseIfNotExist=true` 自动建库，表由 `classpath:geo/schema.sql` 幂等创建）。

**开放查询接口**（查询均为 GET + query 参数，`/data/refresh/*` 触发类为 POST；直连 8084 或经网关 `/geo/**` StripPrefix；**全部要求鉴权计费**，见下方开放平台）：
- `/ip/lookup`：域名/IP 归属地（基础版）。query `{payload?, lang?}`，payload 支持 IPv4/IPv6 或域名（自动 DNS 解析），为空取请求方 IP（X-Forwarded-For 第一个公网地址 → X-Real-IP → remoteAddr）；仅 GeoLite2-City/ASN mmdb 原生字段，无增强、零 DB 查询
- `/ip/lookup/pro`：域名/IP 归属地（增强版）。query 同上，mmdb 命中 + CSC 国家级增强（区号/货币/国旗等）合并视图；VO 含 `query`（原始入参）与 `ip`（域名时为解析结果）
- `/division/countries`、`/division/countries/detail`、`/division/states`、`/division/cities`、`/division/tree`：国家/州省/城市查询（入参 DTO 自动绑 query 参数）；均支持 `lang` 参数（如 zh-CN/ja/ko），传入后 VO 返回 `localizedName`（取 CSC 译文，回退英文名；语言偏好见 `common/LocalizedNames`）
- `/data/status`（GET）、`/data/refresh/geolite`、`/data/refresh/csc`（POST）：数据源版本状态与手动触发更新——**ADMIN 专属**（`PortalAuthInterceptor` 按 `/data/**` 前缀要求登录 + ADMIN 角色；刷新走启动/cron 时不经 HTTP，不受影响）

GET 接口的 DTO 入参必须加 `@ParameterObject`（`org.springdoc.core.annotations`）——否则 springdoc 只按一个整体对象渲染；字段说明写在字段 `@Schema` 上。**文档分组与生产收敛**：springdoc 分组 `open`（所有环境，仅 `/ip/**`、`/division/**`、`/portal/products` 公开接口）是门户文档页的数据源——用户端永远只拿这一份（匿名拉取，故不能像 sooboo 那样用 Sa-Token 把文档锁到登录后）；dev 保留全量文档（common-app default 组 + 无分组端点，Knife4j 调试用）；prod 只需两开关并已实测：`zzl.openapi.default-group.enabled=false`（关 common-app 全量组，被放行的 swagger-config 才不会泄露组清单）+ `geo.docs.hide-full=true`（`ProdDocsGuardConfig` 守卫：模式复用 `CommonConst.SWAGGER_URI_CONST` 追加 `/swagger-ui/**`，只放行 open 与 swagger-config，其余 404 隐藏而非 401——401 会暴露端点存在性）。**knife4j-next fork 实测：`knife4j.enable=false` 与 `springdoc.swagger-ui.enabled=false` 拦不住任何 UI 端点（doc.html、/swagger-ui/**、/webjars/** 照常 200），对防暴露无效，prod 已删**；官方 `knife4j.production=true` 会对 /doc.html、/v3/api-docs、/swagger-ui 一律 403——连 open 组也 403，geo 不能用（门户要匿名拉 open 组），sooboo 已用它封住 /sooboo/v3/api-docs 经网关明文暴露的洞（其 webjars 静态资源仍 200，无数据）；本项目错误统一 HTTP 200 + JSON 体，探测时看响应体而非状态码。参数/响应文档只维护 `@Schema` 一处。

**开放平台**（`platform` 包 + `api_*` 表）：Sa-Token 登录（boot4 starter 1.45.0，会话存 redis db4；配置与 sooboo 对齐——token 经 header `Authorization: Bearer <token>` 携带，`timeout` 7 天，`max-login-count: 1` + `is-share: false` 即单设备在线新登录挤掉旧登录，`is-read-cookie: false`；全局登录拦截 `SaTokenConfigure` 与 sooboo 同款，排除文档端点、开放 API 与门户公开端点，ADMIN 角色校验与禁用踢出仍在 `PortalAuthInterceptor`）+ API Key 按次计费：
- **计费链路**：`ApiKeyInterceptor`（/ip/**、/division/**）校验 `X-API-Key` 请求头（兼容 `apiKey` 参数）→ SHA-256 查 `api_key` → 校验 Key/账号状态 → `ProductService` 内存缓存按 method+path 精确匹配 `api_product` → 余额预检；`BillingAdvice`（ResponseBodyAdvice）在响应 `R.success=true` 时才扣费（`UPDATE ... AND balance >= ?` 原子防透支）+ 写流水/调用日志，失败只记日志不扣费。**未定价接口放行不计费**；改价经 `ProductService.reload()` 即时生效 + 5 分钟兜底刷新
- **门户接口**（`/portal/**`）：`/portal/auth/*` 注册（邮箱验证码，`EmailCodeService` 内存存码 + `EmailCodeMailer` 异步发信，SMTP 与 service-sooboo 共用 `MAIL_USERNAME` 配置的发信邮箱）/登录（`account` 邮箱优先、兼容老用户名）/改密（公开：login/register/sendCode/products）、`/portal/keys` Key CRUD（明文仅创建返回一次，库存 SHA-256）、`/portal/overview|stats/*|transactions|call-logs` 控制台、`/portal/admin/*` 管理端（`PortalAuthInterceptor` 按 URI 前缀判 ADMIN 角色；禁用用户即 `StpUtil.logout` 踢下线）。`PortalCorsConfig` 只注册拦截器——**CORS 统一由网关 globalcors 处理**（服务侧若再配会与网关叠加出重复 ACAO 头，浏览器直接报错）
- **引导**：`AdminInitializer` 在无 ADMIN 时创建 `admin` 账号（密码取环境变量 `GEO_ADMIN_INIT_PASSWORD`，未配置则跳过引导，上线后务必修改）；新用户注册赠送 `geo.portal.register-gift`（默认 ¥1）余额（GIFT 流水）
- **充值**：暂无在线支付，由客服（前端环境变量 `NEXT_PUBLIC_CONTACT_QQ` / `NEXT_PUBLIC_CONTACT_WECHAT` / `NEXT_PUBLIC_CONTACT_EMAIL` 配置）在管理后台「用户管理→充值」手动加余额（正充值/负调减，RECHARGE/ADJUST 流水）

**门户前端** `geo-portal/`（Next.js 15 + Tailwind v4 + 手写 shadcn 风格组件 + next-themes + 自研 zh/en i18n + recharts；`src/lib/crypto.ts` 按 lin-crypto 协议加密——请求体 `base64(IV||RSA(AES key)||AES-CBC)`、响应 `base64(IV||AES-CBC)`，api() 非 GET 一律加密（空参加密空串，与 sooboo 前端 http.ts 一致；GET 直接抛错），文档端点明文直连）：官网（首页/定价/文档/客服）+ 用户控制台（概览/密钥/统计/账单）+ 管理后台（概览/定价/用户/密钥）。**API 统一走 service-gateway（888）的 `/geo/**` 路由（StripPrefix 转发 8084）**：`NEXT_PUBLIC_API_BASE` 从本地 `.env`（dev）/`.env.production`（生产，均不入库，模板见 `.env.example`）读取，构建期内联，改 base 必须重新 build。后端 Long/ID 在 JSON 里序列化为字符串，前端 id/计数一律按 string 接收再 `Number()`。
  **生产构建防护**（next.config.ts）：**仅生产构建生效，dev 不混淆、不删 console**（否则破坏 HMR 报 `__webpack_require__ is not defined`）；`compiler.removeConsole` 删除全部 console；webpack-obfuscator 仅混淆客户端 chunk（`_0x` 十六进制变量名 + 字符串 base64 加密 + `\x` Unicode 编码 + 控制流平坦化 + selfDefending），排除 framework/main/main-app/webpack/polyfills 运行时 chunk（multimatch 按含目录路径匹配，排除模式必须带 `**/` 前缀）。**前端防调试**：已移除 `devtools-guard.tsx`（React 层 devtools-detector + 窗口尺寸差 + CDP 标记 → `location.replace("about:blank")`）；改在混淆层开启 `debugProtection: true` + `debugProtectionInterval: 3000`（每 3s 一次 `debugger` 检查，调试器一附加页面即被冻结；**interval=0 时该机制完全不生效**）。二者同为纯前端威慑、同样可被绕过（DevTools 里点一次 🚫 Deactivate breakpoints 即失效且可逆；CDP 不启用 Debugger domain 时完全不触发），安全边界仍在后端鉴权与按次计费。**代价：自动化测试生产产物会被卡死**（Playwright/Puppeteer 会启用 Debugger domain），该选项编译期固定、无环境变量开关，测生产产物需临时关掉它或改挂 skipAllPauses。

**数据源自动更新**（`updater` 包）：两个数据源都跟随 GitHub Release tag 判断新旧，任一环节失败均不影响旧数据在线服务：
- `P3TERX/GeoLite.mmdb`（每日发布）：GeoLite2-City/ASN mmdb。文件名带版本（`GeoLite2-City-<tag>.mmdb`）落在 `geo.data.dir`（prod 容器挂载 named volume `geo-data:/app/data`），下载 → 构造 DatabaseReader 校验 → `MmdbRegistry` 原子换引用（旧 reader 延迟 30s 关闭，旧文件 60s 后清理）
- `dr5hn/countries-states-cities-database`：`json-countries+states+cities.json.gz`（国家→州→城市分层，导入时反规范化）+ **`csv-translations.csv.gz`**（约 296 万行，country/state/city 五级 × 19 语言多语言名称，`place_id` 与各表 id 对齐）。主数据流式解析进 `geo_*_stage` 影子表；翻译流式灌进 `geo_translation_stage` 临时表后用 `JSON_OBJECTAGG` 聚合进主表 `translations` JSON 列（国家级沿用合并 JSON 自带的 translations）。翻译环节失败只降级（translations 为空），不阻塞主数据换版。成功后单条 `RENAME TABLE` 原子换名（旧主表轮回成为影子表）。**升级注意**：主表加列后，老环境需先 `DROP TABLE IF EXISTS geo_*_stage`（或 drop 库重建），否则旧影子表缺列会导致导入失败
- 触发时机：启动后异步（`ApplicationReadyEvent`，geolite→csc **串行**各查各的，日志分开打印——共用 CAS 锁，不能并行提交否则一方被跳过）、**按数据集独立 cron**（`geo.update.geo-lite.cron` 默认 15:30、`geo.update.csc.cron` 默认 00:40，分别贴合上游发布时间 ~14:20 / ~00:30）、`POST /data/refresh/geolite`、`POST /data/refresh/csc` 手动（单数据集）；所有入口共用 CAS 锁防并发，协调器只有 `refreshDataset`/`refreshDatasetAsync` 单数据集入口
- 下载可配镜像前缀 `geo.update.mirror`（如 `https://ghproxy.net/`），仅作用于文件下载

**其他**：JDBC URL 带 `rewriteBatchedStatements=true`（15 万城市批量导入必需）；根 pom 的 `<maven.compiler.proc>full</maven.compiler.proc>` 是 JDK 23+ 命令行构建 Lombok/MapStruct 必需项，勿删。common-app 的 `MybatisPlusLogInterceptor`（仅 dev 注册）对参数量 >1000 的批量语句只打摘要不逐参渲染——`showSql` 逐参 `replaceFirst` 是平方级成本，曾把 geo 批量导入拖慢 10 倍，勿删该保护。


## Jackson 3 注意事项（重要）

项目用 **Jackson 3**（`tools.jackson.*`），全局配置在 `common-app` 的 `JacksonConfig.jsonCustomizer()`（`JsonMapperBuilderCustomizer` Bean）。从 Jackson 2 迁移/参考旧代码时注意：

- `JsonDeserializer` → **`ValueDeserializer`**（`tools.jackson.databind.ValueDeserializer`）；自定义反序列化器继承它，`deserialize` 方法 `throws JacksonException`。
- **`SerializationFeature.WRITE_DATES_AS_TIMESTAMPS` 已移除**，时间默认序列化为 ISO 字符串，不要再 disable。
- JSR310 时间支持**内置**于 `jackson-databind`（`tools.jackson.databind.ext.javatime.*`），**无需** `jackson-datatype-jsr310` / `JavaTimeModule`。`LocalDateTimeConfig` 里基于 `com.fasterxml.jackson.*`（Jackson 2）的 `getJavaTimeModule()` 是遗留死代码，不要复用。
- 枚举空字符串转 null：`builder.withCoercionConfig(LogicalType.Enum, c -> c.setCoercion(CoercionInputShape.EmptyString, CoercionAction.AsNull))`。
- `Long`→`String`（防前端精度丢失）已全局配置。

`LocalDateTimeConfig` 中给 `@RequestParam`/`@PathVariable` 用的 `Converter<String, LocalDate/LocalTime/LocalDateTime>` Bean 与 JSON 无关，是另一条链路。

## 运行时依赖

- **Nacos**：README 标注注册中心为 Nacos（127.0.0.1:8848），但当前 `@EnableDiscoveryClient` 与 `nacos-discovery` 依赖均被注释，网关用**直连**路由：dev 是 `http://127.0.0.1:8082`，prod 是 `http://zzl-sooboo:8082`（compose 服务名）。启用 Nacos 需解开注释并改 `lb://service-sooboo`。
- **MySQL**：库名、主机、账号密码均由 `.env` 中 `SOOBOO_DB_NAME` / `GEO_DB_NAME` / `DB_HOST` / `DB_PORT` / `DB_USERNAME` / `DB_PASSWORD` 注入（compose 用 `MYSQL_ROOT_PASSWORD`，须与 `DB_PASSWORD` 保持一致；dev 默认 `127.0.0.1:3306`，prod 默认 `mysql:3306`）。
- **Redis**：sa-token 的 token 持久化（`common-base` 引入 `sa-token-redis-template` → 生效时启动日志会打印「全局组件 SaTokenDao 载入成功: cn.dev33.satoken.dao.SaTokenDaoForRedisTemplate」）。dev `127.0.0.1:6379` db **2** 无密码；prod 走 compose 的 `redis` 服务，密码由 `.env` 中 `REDIS_PASSWORD` 注入。
  - key 形如 `Authorization:login:token:<token>`（前缀取自 `sa-token.token-name`）。查：`redis-cli -n 2 --scan --pattern 'Authorization:login:*'`
  - 若 redis 密码含 `#`：写在 `.env` 中请用引号包住；直接写 YAML 时也必须加引号，否则 `#` 之后会被当注释吃掉。
  - `spring.data.redis.*` **必须挂在 `spring` 下**，缩进到 `spring.datasource` 里不会报错，只会被静默忽略并退回默认值（`localhost:6379` + `db 0`）——排查「配置了却没生效」先看缩进。
  - `lettuce.pool.*` 依赖 `commons-pool2`（已引入）；显式写 `pool.enabled: true` 却没引该依赖会 `NoClassDefFoundError` 启动失败。另注意 Lettuce 默认 `shareNativeConnection=true`，普通命令走单条共享连接，连接池只作用于阻塞命令和事务。
- 默认 profile 为 `dev`；prod 由 compose 的 `JAVA_TOOL_OPTIONS=-Dspring.profiles.active=prod` 指定。
