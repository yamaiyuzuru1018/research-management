# 高校科研管理系统

Spring Boot 2 + Vue 2 的轻量教学项目，提供科研项目、过程、成果、反馈、学术活动、活动申请和日志管理。默认使用 H2 文件数据库，端口 8096。

## 启动

准备 JDK 17 与 Maven，在本目录运行：

```powershell
mvn spring-boot:run
```

访问 http://127.0.0.1:8096。数据库可通过 `DB_URL`、`DB_USER` 和 `DB_PASSWORD` 环境变量切换为 MySQL。详细步骤见 [设计文档](设计文档.md)。
