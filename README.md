# zzl-cloud

基于 **Spring Cloud Alibaba** 的微服务示例工程。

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
└── service-gateway             API 网关，端口 8080
```
