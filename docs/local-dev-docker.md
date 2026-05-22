# 本地容器化启动

本方案用于本地开发和演示，目标是避免在宿主机安装 Java、Maven、Node 项目依赖或 MySQL。宿主机只需要 Docker Desktop 或兼容的 Docker Compose 环境。

## 启动

在仓库根目录执行：

```powershell
docker compose up --build
```

启动完成后访问：

```text
http://localhost:10011/
```

服务端口：

- 前端：`10011`
- 后端：`10010`
- MySQL：`3306`

## 停止

```powershell
docker compose down
```

如果需要同时删除本地数据库和向量数据卷：

```powershell
docker compose down -v
```

## 数据初始化

MySQL 首次创建数据卷时会执行：

```text
yxtyg-admin/src/main/resources/db/init.sql
```

如果 `init.sql` 后续有变化，已有数据卷不会自动重新初始化。需要重新初始化时，先执行：

```powershell
docker compose down -v
docker compose up --build
```

## 配置说明

前端开发服务器默认将 `/api` 代理到 `http://localhost:10010`。在容器内运行时，`docker-compose.yml` 通过环境变量覆盖为：

```text
API_PROXY_TARGET=http://backend:10010
```

后端数据库配置通过 Spring Boot 环境变量覆盖到 Compose 内部 MySQL 服务：

```text
SPRING_DATASOURCE_URL=jdbc:mysql://mysql:3306/yxtyg_db...
```

日志写入容器内 `/tmp/yxtyg-logs`，向量数据写入 Docker 命名卷 `yxtyg_vector_data`，避免在宿主机生成运行产物。

## 前提

当前方案不要求宿主机安装 Java、Maven、Node 依赖或 MySQL，但要求 `docker` 和 `docker compose` 命令可用。
