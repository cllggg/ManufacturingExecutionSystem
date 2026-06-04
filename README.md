# 离散制造 MES 系统 / Discrete Manufacturing MES

面向离散制造中小企业的**轻量级生产执行管理系统**，聚焦工单执行、质量追溯、异常闭环三大核心场景。

> **版权 © 2026 liyijia · MES 智造平台 v1.0**

## 项目概述

### 目标用户

- 汽车零部件、机械加工、电子元器件、模具制造、五金制品等离散制造企业
- 年营收 1000 万 - 5 亿，产线 1-10 条，员工 20-300 人
- 车间执行仍靠纸质工单/Excel，希望低成本实现数字化

### 核心功能模块

| 模块 | 功能 |
|------|------|
| **Dashboard 仪表盘** | 生产看板、质量统计、异常监控、快捷操作、WebSocket 实时刷新 |
| **工单管理** | 工单创建/下发/执行/完工全生命周期管理、状态统计卡片、KPI 进度 |
| **生产报工** | 扫码报工、合格/不良数量填报、进度追踪、不良登记一键联动 |
| **质量管理** | 不良代码登记、责任分类、处理方式管理、工单号自动关联 |
| **异常管理** | 异常上报/受理/处理/关闭全流程闭环、超时升级、行级闪烁提醒 |
| **基础资料** | 产品/工序/产线/设备/人员/不良代码/异常类型管理、CSV 导入导出 |
| **追溯查询** | 工单/序列号/产品三种维度全链路生产追溯（报工-不良-异常） |
| **系统管理** | 用户/角色/权限管理，操作审计日志 |
| **实时通知** | WebSocket 推送工单/报工/异常事件，铃铛未读数与下钻 |
| **体验增强** | 浅色/深色主题切换、全局键盘快捷键、移动端响应式布局 |

### 技术栈

| 层级 | 技术 |
|------|------|
| **后端** | Spring Boot 3.2 + JDK 17 + Maven |
| **前端** | Vue 3 + TypeScript + Vite + Element Plus |
| **数据库** | PostgreSQL 15+ |
| **缓存** | Redis 7.0 |
| **对象存储** | MinIO（文件/图片存储） |
| **部署** | Docker Compose |
| **API 文档** | SpringDoc OpenAPI (Swagger) |

---

## 快速开始

### 环境要求

- **Node.js** >= 18.0（推荐 20.x）
- **JDK** >= 17
- **Maven** >= 3.9
- **Docker** + Docker Compose（推荐，用于基础设施）
- **PostgreSQL** 15+（如不使用 Docker）
- **Redis** 7.0（如不使用 Docker）

### 第一步：启动基础设施（PostgreSQL + Redis + MinIO）

```bash
# 在项目根目录执行
cd ManufacturingExecutionSystem
docker compose up -d
```

启动后验证：
- PostgreSQL: `localhost:5432`（用户 `mes_user`，密码 `mes_pass_2026`，库 `mes_db`）
- Redis: `localhost:6379`（密码 `redis_pass_2026`）
- MinIO: 控制台 `http://localhost:9090`（用户 `minio_admin`，密码 `minio_pass_2026`）

### 第二步：启动后端服务

```bash
cd mes-server
mvn clean package -DskipTests
java -jar target/mes-server-1.0.0-MVP.jar
```

或使用 Maven 直接运行开发模式：

```bash
cd mes-server
mvn spring-boot:run
```

后端服务默认启动在 `http://localhost:8080`。

API 文档访问：`http://localhost:8080/swagger-ui.html`

### 第三步：启动前端开发服务器

```bash
cd mes-web
npm install
npm run dev
```

前端开发服务器默认启动在 `http://localhost:3000`。

### 第四步：登录系统

打开浏览器访问 `http://localhost:3000`

测试账号：

| 用户名 | 密码 | 角色 |
|--------|------|------|
| `admin` | `admin123` | 系统管理员（所有权限） |
| `operator` | `operator123` | 操作员（工单执行、报工） |
| `inspector` | `inspector123` | 质检员（不良登记、质量管理） |

---

## 生产部署

### 方式一：Docker Compose 全量部署（推荐）

项目根目录已包含完整 `docker-compose.yml`，如需将后端+前端一并部署，补充以下 `mes-server` 和 `mes-web` 服务定义：

```yaml
# 在 docker-compose.yml 中添加（示例）
services:
  # ... 已有 postgres, redis, minio ...

  mes-server:
    build: ./mes-server
    container_name: mes-server
    ports:
      - "8080:8080"
    environment:
      SPRING_PROFILES_ACTIVE: prod
    depends_on:
      postgres:
        condition: service_healthy
      redis:
        condition: service_healthy
    networks:
      - mes-network

  mes-web:
    image: nginx:alpine
    container_name: mes-web
    ports:
      - "80:80"
    volumes:
      - ./mes-web/dist:/usr/share/nginx/html
      - ./nginx.conf:/etc/nginx/conf.d/default.conf
    depends_on:
      - mes-server
    networks:
      - mes-network
```

构建前端生产包：

```bash
cd mes-web
npm run build
# 产物在 mes-web/dist/ 目录
```

### 方式二：传统部署

1. 打包前端：

```bash
cd mes-web
npm run build        # 产出 dist/ 目录
```

2. 将 `dist/` 目录部署到 Nginx：

```nginx
# nginx.conf 配置示例
server {
    listen 80;
    server_name your-domain.com;

    root /path/to/mes-web/dist;
    index index.html;

    # API 代理
    location /api/ {
        proxy_pass http://backend-ip:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }

    # WebSocket 代理
    location /ws/ {
        proxy_pass http://backend-ip:8080;
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection "upgrade";
    }

    # SPA 路由支持
    location / {
        try_files $uri $uri/ /index.html;
    }
}
```

3. 后端打包部署：

```bash
cd mes-server
# 打包时排除 dev 依赖
mvn clean package -DskipTests -Pprod
# 使用生产配置启动
java -jar target/mes-server-1.0.0-MVP.jar --spring.profiles.active=prod
```

---

## 系统配置

### 后端配置（application.yml / application-prod.yml）

关键配置项：

```yaml
server:
  port: 8080                    # 服务端口

spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/mes_db   # 数据库连接
    username: mes_user
    password: mes_pass_2026
  data:
    redis:
      host: localhost
      port: 6379
      password: redis_pass_2026

jwt:
  secret: <256位密钥>           # JWT 密钥，生产环境务必修改
  expiration: 86400000          # Token 过期时间（24小时）
```

> **安全提醒**：生产部署前**必须修改**以下默认密码/密钥：
> - `jwt.secret` — 改为随机生成的 256 位以上密钥
> - PostgreSQL 密码
> - Redis 密码
> - MinIO 密码

### 前端配置（vite.config.ts）

```typescript
proxy: {
  '/api': {
    target: 'http://localhost:8080',  // 后端地址
    changeOrigin: true
  }
}
```

生产环境通过 nginx 反向代理，前端无需直接配置后端地址。

---

## 数据库初始化

首次启动 Docker 时，`init.sql` 会自动执行，完成建表和数据初始化。

如需手动初始化：

```bash
# 导入到 PostgreSQL
psql -h localhost -U mes_user -d mes_db < init.sql
```

初始化内容包括：
- 系统表：用户、角色、权限、审计日志
- 业务表：工单、报工、不良、异常、基础资料
- 测试数据：示例产品、工序、产线、工单、用户

---

## 运维指南

### 查看日志

```bash
# 后端日志（默认输出到控制台）
docker logs -f mes-server

# PostgreSQL 日志
docker logs -f mes-postgres

# Redis 日志
docker logs -f mes-redis
```

如需将日志持久化到文件，修改 `application.yml`：

```yaml
logging:
  file:
    name: /var/log/mes/server.log
  level:
    com.mes: INFO
    # 调试时改为 DEBUG 可查看 SQL
    # com.mes: DEBUG
```

### 数据备份

```bash
# PostgreSQL 备份
docker exec -t mes-postgres pg_dump -U mes_user mes_db > backup_$(date +%Y%m%d).sql

# 恢复
cat backup.sql | docker exec -i mes-postgres psql -U mes_user mes_db
```

### 健康检查

| 组件 | 检查方式 |
|------|---------|
| 后端服务 | `curl http://localhost:8080/actuator/health` |
| 前端页面 | 浏览器访问 `http://localhost:3000` |
| PostgreSQL | `docker exec mes-postgres pg_isready -U mes_user` |
| Redis | `docker exec mes-redis redis-cli -a redis_pass_2026 ping` |

### 常见问题排查

**1. 前端请求接口报 401**

- 登录 Token 过期，重新登录
- 检查 Nginx 代理配置是否正确
- 确认后端服务正常运行

**2. 数据库连接失败**

```bash
# 检查 PostgreSQL 是否启动
docker ps | grep postgres

# 检查连接信息
docker logs mes-postgres | tail -20
```

**3. Redis 连接失败**

```bash
# 检查 Redis 是否启动
docker ps | grep redis

# 测试连接
docker exec mes-redis redis-cli -a redis_pass_2026 ping
# 应返回 PONG
```

**4. 前端页面白屏/路由不生效**

- 确认 `npm run build` 成功，`dist/` 目录存在
- Nginx 配置是否包含 SPA 路由回退：`try_files $uri $uri/ /index.html;`

**5. 本地开发跨域问题**

- Vite 开发服务器已配置代理（`vite.config.ts`），前端通过 `/api` 访问后端
- 如使用独立部署（非 Vite 代理），后端已配置 CORS

---

## 开发指南

### 项目结构

```
ManufacturingExecutionSystem/
├── mes-server/                      # 后端 Spring Boot 项目
│   ├── src/main/java/com/mes/
│   │   ├── common/                  # 公共模块（安全、配置、异常、工具）
│   │   ├── system/                  # 系统管理（登录、用户、角色）
│   │   ├── masterdata/              # 基础资料（产品、工序、产线等）
│   │   ├── workorder/               # 工单管理
│   │   ├── report/                  # 生产报工
│   │   ├── quality/                 # 质量管理
│   │   ├── exception/               # 异常管理
│   │   └── dashboard/               # 仪表盘
│   ├── src/main/resources/
│   │   ├── application.yml          # 开发环境配置
│   │   ├── application-prod.yml     # 生产环境配置
│   │   └── mapper/                  # MyBatis XML 映射
│   ├── Dockerfile
│   └── pom.xml
├── mes-web/                         # 前端 Vue 3 项目
│   ├── src/
│   │   ├── api/                     # API 请求封装
│   │   ├── router/                  # 路由配置
│   │   ├── styles/                  # 全局样式
│   │   ├── components/              # 公共组件（Layout 等）
│   │   └── views/                   # 页面视图
│   │       ├── dashboard/           # 仪表盘 + 追溯查询
│   │       ├── workorder/           # 工单列表 + 详情
│   │       ├── report/              # 报工记录
│   │       ├── quality/             # 不良记录
│   │       ├── exception/           # 异常记录
│   │       ├── masterdata/          # 基础资料
│   │       └── system/              # 登录页 + 404
│   ├── package.json
│   └── vite.config.ts
├── docker-compose.yml               # 基础设施编排
├── init.sql                         # 数据库初始化脚本
└── 系统详细设计文档.md               # 完整设计文档
```

### 开发规范

- **后端**：遵循分层架构（Controller → Service → Repository/Entity），统一响应格式 `R<T>`
- **前端**：组件化开发，页面级组件放在 `views/`，公共组件放在 `components/`
- **API 路径**：`/api/v1/{module}/{action}`，如 `/api/v1/workorder/page`
- **数据库**：使用 MyBatis-Plus，逻辑删除（`deleted` 字段），乐观锁（`version` 字段）

### npm 脚本说明

```bash
npm run dev          # 启动开发服务器（localhost:3000）
npm run build        # 生产构建（输出 dist/）
npm run preview      # 预览生产构建
```

---

## 默认账号

| 用户名 | 密码 | 角色说明 |
|--------|------|---------|
| `admin` | `admin123` | 系统管理员：全部功能权限 |
| `operator` | `operator123` | 车间操作员：工单执行、生产报工 |
| `inspector` | `inspector123` | 质检员：不良登记、质量管理 |

---

## 系统截图

登录后可通过以下路径快速体验核心功能：

| 路径 | 功能 |
|------|------|
| `/dashboard` | 生产仪表盘（统计卡片、图表、快捷操作） |
| `/work-orders` | 工单管理（创建、下发、完成、查看详情） |
| `/reports` | 生产报工（选择工单、填报数量） |
| `/defects` | 不良登记（关联工单、不良代码、处理方式） |
| `/exceptions` | 异常上报（类型、等级、关联工单、暂停生产） |
| `/traceability` | 生产追溯（输入工单号查询全链路记录） |
| `/master-data` | 基础资料维护（产品、产线、人员等） |

---

## 体验增强特性

### 全局快捷键

| 键位 | 行为 |
|------|------|
| `i` | 跳转到工单管理 |
| `d` | 跳转到 Dashboard |
| `r` | 跳转到生产报工 |
| `e` | 跳转到异常管理 |
| `m` | 跳转到基础资料 |
| `/` | 聚焦到当前页面搜索框 |

### 主题切换

- 头部右侧"☀/🌙"按钮可在浅色/深色主题间切换，状态持久化到 localStorage
- 深色主题已覆盖 Element Plus 全组件：Table / Dialog / Drawer / Menu / Descriptions / Skeleton 等
- 所有自定义样式均通过 CSS 变量定义，主题切换实时生效

### 实时通知中心

- 头部铃铛显示未读数，超过 99 显示 `99+`
- WebSocket 端点：`ws://host:8080/ws/notify`，登录后自动连接
- 推送事件类型：`WORK_ORDER_STATUS` / `REPORT_SUBMITTED` / `EXCEPTION_REPORTED`
- 通知中心支持：单条标记已读、全部已读、清空
- 移动端响应式：抽屉式侧边栏

### CSV 导入导出（基础资料）

- MasterData 页面每个 Tab 支持：导出当前数据、下载模板、导入 CSV
- 模板自动生成表头，单行错误不阻塞其他行导入
- 支持 7 类基础资料：产品 / 工序 / 产线 / 班组 / 不良代码 / 人员 / 设备

### 报工 → 不良登记联动

- 报工数量 > 0 且有不良时，"登记不良"按钮直接带参跳转到不良登记页
- 携带参数：`workOrderId` / `defectQty` / `autoOpen=1`
- 不良登记页自动打开对话框并预填工单和数量

### 报工/异常/工单状态统计 API

- `GET /api/work-orders/stats` 返回按状态分组的工单数量
- 工单管理页顶部 7 张状态卡片实时展示各状态工单数
- 列表加载与统计加载隔离：统计失败不影响主列表渲染

### 前后端容错

- 所有列表接口支持 catch 容错：接口失败时显示空态 + 错误提示，不阻塞其他数据加载
- MasterData 7 类数据使用 `Promise.allSettled` 隔离单个失败请求
- 前端按 Element Plus 默认字号（13-14px）展示，无字体越界

---

## 版权信息

```
© 2026 liyijia · MES 智造平台 v1.0
© 2026 liyijia · Manufacturing Execution System
```

本系统由 liyijia 设计开发，面向离散制造中小企业的轻量级生产执行管理系统。未经授权，请勿用于商业用途。
合作微信：cllggg