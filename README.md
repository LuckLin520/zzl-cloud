# zzl-cloud

> ## 开源产品与仓库导航
>
> | 产品 | 预览地址 | 前端 / 客户端 | 后端 |
> | --- | --- | --- | --- |
> | **SooBoo GeoApi** — IP 归属地与全球行政区划开放 API | [geo.sooboo.top](https://geo.sooboo.top) | 门户前端 [`geo-portal/`](geo-portal/)（本仓库） | [zzl-cloud](https://github.com/LuckLin520/zzl-cloud)（本仓库 `service-geo` + `service-gateway`） |
> | **SooBoo MySQL Client** — MySQL 桌面客户端 | [mysql.sooboo.top](https://mysql.sooboo.top) | [sooboo_mysql](https://github.com/LuckLin520/sooboo_mysql)（客户端源码，Tauri + React） | [zzl-cloud](https://github.com/LuckLin520/zzl-cloud)（本仓库 `service-sooboo` + `service-gateway`） |
> | **SooBoo Fences** — Windows 桌面图标整理工具 | [fences.sooboo.top](https://fences.sooboo.top) | [sooboo_fences](https://github.com/LuckLin520/sooboo_fences)（客户端源码，C# / WPF） | [zzl-cloud](https://github.com/LuckLin520/zzl-cloud)（本仓库 `service-sooboo` + `service-gateway`） |
>
> **前后端关系**：`zzl-cloud` 是三个产品的统一后端（Spring Cloud 微服务 + API 网关）。
> Geo 平台门户前端 `geo-portal/` 在本仓库内；两个桌面客户端为独立仓库：
> MySQL Client → [LuckLin520/sooboo_mysql](https://github.com/LuckLin520/sooboo_mysql)，
> Fences → [LuckLin520/sooboo_fences](https://github.com/LuckLin520/sooboo_fences)（两者的官网与 GitHub Releases 也托管在各自仓库）。

基于 **Spring Cloud Alibaba** 的微服务后端工程。

## 技术版本

| 组件 | 版本 |
| --- | --- |
| Spring Boot | 4.0.8 |
| Spring Cloud | 2025.1.0 |
| Spring Cloud Alibaba | 2025.1.0.0 |
| Spring Cloud Gateway | 5.0.0（使用 `spring-cloud-starter-gateway-server-webflux`） |
| 注册中心 | Nacos |
| JDK | 25 |


## 模块结构

```text
zzl-cloud
├── service-sooboo
│   ├── service-sooboo-api      service-sooboo 对外契约，包含 DTO、VO、@HttpExchange Client
│   └── service-sooboo-server   service-sooboo 服务端实现，端口 8082
├── service-geo                 IP 归属地 + 全球行政区划 + 开放平台，端口 8084
├── service-gateway             API 网关，端口 888
├── service-paytest             PayPal 沙箱测试服务，端口 8083
└── geo-portal                  Geo 开放平台门户前端（Next.js）
```

各服务启动方式、环境变量与部署说明见 [CLAUDE.md](CLAUDE.md) 与 `.env.example`。

## 开源协议

本项目基于 [MIT License](LICENSE) 开源。
