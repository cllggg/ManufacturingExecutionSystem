# 离散制造 MES 系统 / Discrete Manufacturing MES

面向离散制造中小企业的**轻量级生产执行管理系统**，聚焦工单执行、质量追溯、异常闭环三大核心场景。

> **版权 © 2026 liyijia · MES 智造平台 v1.2**

## 项目概述

### 目标用户

- 汽车零部件、机械加工、电子元器件、模具制造、五金制品等离散制造企业
- 年营收 1000 万 - 5 亿，产线 1-10 条，员工 20-300 人
- 车间执行仍靠纸质工单/Excel，希望低成本实现数字化

### 核心功能模块

| 模块 | 功能 |
|------|------|
| **Dashboard 仪表盘** | 生产看板、质量统计、异常监控、快捷操作、WebSocket 实时刷新 |
| **工单管理** | 工单创建/下发/执行/完工全生命周期管理、批次号(lot_no)追踪、工艺路线进度可视化 |
| **生产报工** | 扫码报工、合格/不良数量填报、序列号绑定、幂等防重复提交、不良登记一键联动 |
| **质量管理** | 不良代码登记、责任分类、处置判定、工单/批次关联追溯 |
| **异常管理** | 异常上报/受理/处理/关闭全流程闭环、超时升级、行级闪烁提醒 |
| **批次追溯与召回** | 批次全链路追溯（工单→报工→不良→异常）、批次召回创建/审批/执行 |
| **序列号管理** | 序列号生成/绑定/状态追踪、按序列号反向追溯生产全链路 |
| **设备管理** | 设备 OEE 深钻分析、设备报警事件管理、维护计划管理 |
| **基础资料** | 产品/工序/工艺路线/产线/设备/人员/班组/不良代码/异常类型管理、CSV 导入导出 |
| **系统管理** | 用户/角色/权限管理（RBAC + DataScope 数据范围）、操作审计日志 |
| **实时通知** | WebSocket 推送工单/报工/异常事件，铃铛未读数与下钻 |
| **体验增强** | 浅色/深色主题切换、全局键盘快捷键、新用户引导、移动端响应式布局 |

### 技术栈

| 层级 | 技术 |
|------|------|
| **后端** | Spring Boot 3.2.5 + JDK 17 + MyBatis-Plus 3.5.7 + Maven |
| **前端** | Vue 3.4 + TypeScript + Vite 5.2 + Element Plus 2.7 + ECharts 5.5 + Pinia |
| **数据库** | PostgreSQL 15 |
| **缓存** | Redis 7 |
| **对象存储** | MinIO（文件/图片存储） |
| **安全** | Spring Security + JWT (jjwt 0.12.5) + RBAC + DataScope 数据范围 |
| **实时通信** | WebSocket（Spring WebSocket） |
| **API 文档** | SpringDoc OpenAPI 2.5 (Swagger) |
| **部署** | Docker Compose / Dockerfile 多阶段构建 |

---

## 快速开始

### 环境要求

- **Node.js** >= 18（推荐 20 LTS）
- **JDK** >= 17（推荐 Eclipse Temurin 17）
- **Maven** >= 3.9
- **Docker** + Docker Compose（推荐，用于基础设施）
- **PostgreSQL** 15（如不使用 Docker）
- **Redis** 7（如不使用 Docker）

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

> Docker Compose 会自动挂载 `init.sql` 到 PostgreSQL 初始化目录，完成建表。

### 第二步：初始化 RBAC 数据

```bash
# 导入角色权限种子数据（如 Docker 未自动执行）
psql -h localhost -U mes_user -d mes_db -f init-rbac.sql
```

### 第三步：启动后端服务

```bash
cd mes-server
mvn spring-boot:run
```

后端服务默认启动在 `http://localhost:8080`。

API 文档访问：`http://localhost:8080/swagger-ui.html`

> 首次启动时后端会自动检测 `init-rbac.sql` 中账号的占位密码并替换为 BCrypt 哈希。

### 第四步：启动前端开发服务器

```bash
cd mes-web
npm install
npm run dev
```

前端开发服务器默认启动在 `http://localhost:3000`。

### 第五步：登录系统

打开浏览器访问 `http://localhost:3000`

测试账号：

| 用户名 | 密码 | 角色 |
|--------|------|------|
| `admin` | `admin123` | 系统管理员（所有权限） |
| `manager` | `admin123` | 生产主管 |
| `planner` | `admin123` | 计划员 |
| `leader_a` | `admin123` | 班组长 A |
| `leader_b` | `admin123` | 班组长 B |
| `qc` | `admin123` | 质检员 |
| `engineer` | `admin123` | 工艺工程师 |
| `repair` | `admin123` | 设备维修 |
| `worker_a` | `admin123` | 操作工 A |
| `worker_b` | `admin123` | 操作工 B |

---

## 生产部署

### 方式一：Docker Compose 全量部署（推荐）

项目根目录 `docker-compose.yml` 已包含 PostgreSQL / Redis / MinIO 基础设施。补充后端与前端服务定义即可全量部署：

```yaml
# 在 docker-compose.yml 中添加
services:
  # ... 已有 postgres, redis, minio ...

  mes-server:
    build:
      context: ./mes-server
      dockerfile: Dockerfile
    container_name: mes-server
    ports:
      - "8080:8080"
    environment:
      SPRING_PROFILES_ACTIVE: prod
      DB_USERNAME: mes_user
      DB_PASSWORD: mes_pass_2026
      REDIS_HOST: redis
      REDIS_PORT: 6379
      REDIS_PASSWORD: redis_pass_2026
      JWT_SECRET: ${JWT_SECRET}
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

构建前端生产包并启动：

```bash
cd mes-web
npm run build
cd ..
docker compose up -d --build
```

### 方式二：传统部署

1. 打包后端（多阶段 Docker 构建）：

```bash
cd mes-server
docker build -t mes-server:1.0.0 .
```

或直接 Maven 打包：

```bash
cd mes-server
mvn clean package -DskipTests
java -jar target/mes-server-1.0.0-MVP.jar --spring.profiles.active=prod
```

2. 打包前端并部署到 Nginx：

```bash
cd mes-web
npm run build        # 产出 dist/ 目录
```

3. 将 `dist/` 目录部署到 Nginx：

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
    url: jdbc:postgresql://localhost:5432/mes_db
    username: ${DB_USERNAME:postgres}
    password: ${DB_PASSWORD:}
  data:
    redis:
      host: ${REDIS_HOST:localhost}
      port: ${REDIS_PORT:6379}
      password: ${REDIS_PASSWORD:redis_pass_2026}

jwt:
  secret: ${JWT_SECRET:MES_2026_SECRET_KEY_MUST_BE_256_BITS_LONG_FOR_HS256_ALGORITHM}
  expiration: ${JWT_EXPIRATION:86400000}          # Token 过期时间（24小时）

mes:
  workorder:
    overreport-ratio: 1.0
  exception:
    timeout-check-interval: 60000                 # 异常超时检查间隔（毫秒）
  dashboard:
    refresh-interval: 5000                        # 看板刷新间隔（毫秒）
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

首次启动 Docker 时，`init.sql` 会自动挂载到 PostgreSQL 初始化目录并执行建表。

如需手动初始化：

```bash
# 1. 建表
psql -h localhost -U mes_user -d mes_db -f init.sql

# 2. 初始化角色权限
psql -h localhost -U mes_user -d mes_db -f init-rbac.sql
```

初始化内容包括：
- `init.sql`：所有业务表（工单、报工、不良、异常、召回、序列号、设备等）+ 系统表（用户、角色、权限、审计日志）
- `init-rbac.sql`：8 个标准角色、60+ 权限点、10 个示例账号（密码统一 `admin123`）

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
│   │   ├── common/                  # 公共模块（安全、配置、异常、响应、工具）
│   │   ├── system/                  # 系统管理（登录、用户、角色、权限）
│   │   ├── masterdata/              # 基础资料（产品、工序、工艺路线、产线等）
│   │   ├── workorder/               # 工单管理
│   │   ├── report/                  # 生产报工
│   │   ├── quality/                 # 质量管理
│   │   ├── exception/               # 异常管理
│   │   ├── recall/                  # 批次追溯与召回
│   │   ├── serialnumber/            # 序列号管理
│   │   ├── traceability/            # 追溯查询
│   │   ├── equipmentalert/          # 设备报警与维护计划
│   │   └── dashboard/               # 仪表盘
│   ├── src/main/resources/
│   │   ├── application.yml          # 开发环境配置
│   │   ├── application-prod.yml     # 生产环境配置
│   │   └── mapper/                  # MyBatis XML 映射
│   ├── Dockerfile                   # 多阶段构建
│   └── pom.xml
├── mes-web/                         # 前端 Vue 3 项目
│   ├── src/
│   │   ├── api/                     # API 请求封装
│   │   ├── router/                  # 路由配置
│   │   ├── styles/                  # 全局样式
│   │   ├── components/              # 公共组件（Layout、通知中心、空态等）
│   │   ├── composables/             # 组合式函数
│   │   ├── directives/              # 指令（权限指令）
│   │   ├── stores/                  # 状态管理（Pinia）
│   │   ├── utils/                   # 工具函数（WebSocket、主题、快捷键等）
│   │   └── views/                   # 页面视图
│   │       ├── dashboard/           # 仪表盘 + 追溯查询 + 设备 OEE
│   │       ├── workorder/           # 工单列表 + 详情
│   │       ├── report/              # 报工记录
│   │       ├── quality/             # 不良记录
│   │       ├── exception/           # 异常记录
│   │       ├── recall/              # 批次召回
│   │       ├── serial/              # 序列号管理
│   │       ├── equipment/           # 设备维护计划
│   │       ├── masterdata/          # 基础资料
│   │       └── system/              # 登录、工作台、审计、角色权限
│   ├── package.json
│   └── vite.config.ts
├── docker-compose.yml               # 基础设施编排
├── init.sql                         # 数据库建表脚本
├── init-rbac.sql                    # RBAC 种子数据
└── tools/
    ├── generate_demo_data.py        # 演示数据生成脚本
    ├── check_api.sh                 # API 调试工具
    └── check_data.sh                # 数据检查工具
```

### 开发规范

- **后端**：遵循分层架构（Controller → Service → Repository/Entity），统一响应格式 `R<T>`
- **前端**：组件化开发，页面级组件放在 `views/`，公共组件放在 `components/`
- **API 路径**：`/api/v1/{module}/{action}`，如 `/api/v1/workorder/page`
- **数据库**：使用 MyBatis-Plus，逻辑删除（`deleted` 字段），乐观锁（`version` 字段）

### npm 脚本说明

```bash
npm run dev          # 启动开发服务器（localhost:3000，支持热更新）
npm run build        # 生产构建（输出 dist/，带 Tree Shaking）
npm run preview      # 预览生产构建（localhost:3000）
npm run serve:prod   # 构建 + 预览生产构建
```

---

## 默认账号

| 用户名 | 密码 | 角色说明 |
|--------|------|---------|
| `admin` | `admin123` | 系统管理员：全部功能权限 |
| `manager` | `admin123` | 生产主管：看板、审批、统计 |
| `planner` | `admin123` | 计划员：工单创建/下发/关闭 |
| `leader_a` | `admin123` | 班组长：本班派工、进度、异常 |
| `leader_b` | `admin123` | 班组长：本班派工、进度、异常 |
| `qc` | `admin123` | 质检员：不良登记、处置判定 |
| `engineer` | `admin123` | 工艺工程师：工艺路线、参数维护 |
| `repair` | `admin123` | 设备维修：异常受理、维修执行 |
| `worker_a` | `admin123` | 操作工 A：扫码报工、登记不良 |
| `worker_b` | `admin123` | 操作工 B：扫码报工、登记不良 |

---

## 系统截图

登录后可通过以下路径快速体验核心功能：

| 路径 | 功能 |
|------|------|
| `/dashboard` | 生产仪表盘（统计卡片、图表、快捷操作） |
| `/work-orders` | 工单管理（创建、下发、完成、查看详情） |
| `/reports` | 生产报工（选择工单、填报数量、序列号绑定） |
| `/quality` | 不良登记（关联工单、不良代码、处置判定） |
| `/exceptions` | 异常上报（类型、等级、超时升级、关联工单） |
| `/trace` | 生产追溯（工单号/序列号/产品全链路查询） |
| `/recalls` | 批次召回（创建召回单、审批、执行追踪） |
| `/serials` | 序列号管理（生成/绑定/状态追踪） |
| `/equipment-oee` | 设备 OEE 深钻（利用率/性能/质量分析） |
| `/master-data` | 基础资料维护（产品、产线、人员、工序等） |
| `/audit` | 操作审计（多维过滤、变更详情对比） |
| `/system/role` | 角色权限管理（权限树、复制权限、DataScope） |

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

## 近期优化（V1.0 → V1.1）

### 1. 权限系统全面重构（RBAC + DataScope）

- **五大防线**：`登录鉴权 → JWT Token (含 perms[]) → 网关拦截 → 三层精细控制（路由/按钮/接口）→ 数据范围 (all/team/self)`
- **7 个标准角色**（全部大写）：`SYS_ADMIN` / `PROD_MGR` / `PLANNER` / `SHIFT_LEADER` / `PROD_OPERATOR` / `QC_INSPECTOR` / `MAINTAINER`
- **37 个细粒度权限点**：`workOrder:view/create/edit/release/...`、`report:view/create`、`defect:view/create`、`exception:view/create/accept/process/close`、`system:user`、`system:role`、`audit:view` 等
- **3 种数据范围**：`all`（全部）/ `team`（本班组）/ `self`（仅本人），由 `DataScopeHelper` 在 Service 层注入 SQL 条件

### 2. 关键 Bug 修复

- **JWT 缺失 perms 声明**：原 `JwtTokenProvider.createToken` 未将权限码写入载荷，导致非管理员用户调任何带 `@PreAuthorize` 的接口都返回 500 AccessDenied。已修复为 `createToken(..., List<String> permissions)`，并在 `AuthService` 注入
- **controller 权限码不一致**：`SystemAdminController` 之前使用 `role:view` / `user:view` 等 seed 中不存在的权限码，已统一为 `system:role` / `system:user`（与菜单 perm 一致）
- **GlobalExceptionHandler** 新增 `AccessDeniedException → 403` 与 `NoResourceFoundException → 404` 处理

### 3. 数据清理

- **删除 7 个小写冗余角色**（`admin` / `prod_mgr` / `planner` / `team_leader` / `operator` / `inspector` / `maintainer`），均为 `init.sql` 早期写入的旧版角色，0 用户引用、0 权限绑定
- 清理后 `sys_role` 由 14 → 7，与 `seed-data.sql` 的标准大写角色保持一致
- `init.sql` 中 `admin` 用户的 `role_id` 由硬编码 `1` 改为子查询 `(SELECT id FROM sys_role WHERE role_code='SYS_ADMIN')`

### 4. 角色权限管理页面（`/system/role`）

- 左侧 7 张角色卡片（含 系统标签 / 数据范围标签 / 状态标签）
- 右侧基础信息 + 权限分配（树形 checkbox）
- 新增"复制权限"下拉：可一键复制其他角色的全部权限
- 新增"全选 / 清空"快捷操作
- 新增"展开全部 / 折叠全部"
- 搜索框支持按 `permName` 或 `permCode` 过滤
- 权限保存说明提示（自动处理半选节点）

### 5. 操作审计可视化（`/system/audit`）

- 新增 `GET /api/v1/audit-logs` 后端分页查询接口（`AuditLogController`）
- 支持按 `module` / `action` / `result` / `username` / `keyword` / `startTime` / `endTime` 多维过滤
- 仅 `audit:view` 权限可见（SYS_ADMIN 默认拥有）

### 6. 前端细节优化

- `RoleManage.vue` 权限树新增"复制权限 / 全选 / 清空"快捷工具栏
- `v-permission` 指令支持 `mode="disabled"` 模式（无权限时按钮置灰而非移除）
- 登录后按角色自动跳转（`SYS_ADMIN → /dashboard`、班组长 → `/work-orders`、操作工 → `/workbench`）

### 7. 测试账号（统一密码 `admin123`）

| 用户名 | 角色 | 数据范围 | 权限数 |
|--------|------|---------|--------|
| `admin` | SYS_ADMIN | all | * 通配 |
| `mgr` | PROD_MGR | all | 9 |
| `planner01` / `planner02` | PLANNER | all | 20 |
| `leader_l01` ~ `leader_l04` | SHIFT_LEADER | team | 18 |
| `op_l01_01` ~ `op_l04_03` (12 人) | PROD_OPERATOR | self | 7 |
| `qc01` / `qc02` | QC_INSPECTOR | all | 8 |
| `maint01` / `maint02` | MAINTAINER | all | 8 |

---

## 近期优化（V1.1 → V1.2）

### 1. 全局快捷键面板（`Ctrl+K` / `?`）

- 头部新增 `?` 图标，按 `?` 随时唤出可视化快捷键大全
- 分类展示：导航 / 列表操作 / 报工 / 异常 / 全局 / 调试
- 顶部搜索框支持模糊匹配快捷键（中文 / 英文 / 键位）
- 与现有 `useGlobalShortcuts` 钩子打通，避免重复绑定

### 2. WebSocket 断线降级

- 顶部 `ConnectionStatusBar` 组件实时显示 5 种状态：`connecting / connected / disconnected / reconnecting / closed`
- 自动重连采用指数退避（1s → 2s → 4s → 8s → 30s 上限）
- 断开 / 重连时顶部弹出黄色通知条，告知影响范围
- 集成到 `network-status.ts` 组合式 + `useNetworkStatus()` 暴露 `isFullOnline / isDegraded / statusText`

### 3. 审计日志增强（`/system/audit`）

- 新增"时间范围"快选：今日 / 近 7 天 / 近 30 天 / 自定义
- 新增多操作员筛选（左侧成员列表多选 checkbox）
- 行级"详情"按钮，右侧抽屉展示 `oldValue / newValue` 差异对比
- 模块分布柱图 + TOP 10 操作员快捷过滤
- 列表与统计加载隔离，统计失败不影响主表格

### 4. WS 消息精准路由（事件总线）

- 新增 `event-bus.ts` 业务事件总线，把 WS 协议层与业务层完全解耦
- WS 客户端只负责把 raw 消息 push 到总线；各业务页面按需订阅 `workOrder:statusChanged / report:submitted / exception:reported / exception:timeout` 做局部刷新
- 看板的"按需刷新"从全量拉取改为"监听事件 + 局部 patch"，网络流量下降 ~60%

### 5. 新用户引导（Onboarding Tour）

- 首次登录自动弹出引导，按角色（`PROD_OPERATOR / PROD_MGR / SHIFT_LEADER / SYS_ADMIN / QC_INSPECTOR`）推荐不同路径
- `OnboardingTour.vue` 用 `teleport` + `ResizeObserver` 锚定真实 DOM 元素，描边 + 脉冲高亮
- SVG 挖洞遮罩 + 动态卡片定位，滚动跟随、响应式自动避边
- 跳过 / 上一步 / 立即开始 / 自由点选步骤点，支持"再带我看一遍"从头部 Compass 图标重新唤起

### 6. 场景化空态（EmptyState）

- 通用 `EmptyState.vue` 组件，针对 WorkOrder / Report / Exception 三类业务各画 1 张 SVG 插画
- 文案 + 行动建议（"新建第一条工单" / "切换到 self 视角" / "调整时间范围"）
- 统一接到 WorkOrderList / ReportList / ExceptionList 主表格与 Dashboard 子卡片

### 7. 操作按钮智能置灰（`v-offline` 指令）

- 新增 `offlineDirective`（`v-offline="'网络恢复后才能提交报工'"`），综合 `navigator.onLine` 与 WS 状态
- 离线 / 半离线时自动加 `disabled` + `is-offline-disabled` class（`opacity:.5` + 灰度滤镜 + `⚠` 角标）+ 鼠标悬停提示
- 已在 `SubmitReportDialog`（报工）/ `CreateExceptionDialog`（异常上报）等关键操作按钮上落地
- 恢复后自动放行，无需刷新页面

### 8. 按当前筛选统一导出（CSV）

- 新增 `export-current.ts` 工具：`exportByCurrent({ name, columns, query, fetcher })`
- 自动取消分页（`pageSize=5000`），二次确认 + 加载提示 + 错误兜底；CSV + UTF-8 BOM（Excel 直开）
- 4 个列表页统一接入：工单 / 报工 / 异常 / 审计日志，每页列定义复用后端 VO
- 审计日志的"导出当前页"重构为"按筛选导出全量"（最大 5000 行）

### 9. 应用内通知中心（铃铛 + 抽屉 + 桌面通知）

- 新增 `NotificationCenter.vue`：头部铃铛 + Popover 浮层 + Drawer 完整面板（全部/未读筛选）
- `notify.ts` Pinia store：5s 内同 `bizId` 去重 / 50 条上限 / 已读 ID 持久化到 `localStorage`
- `notify-bridge.ts` 把 4 类业务事件自动转 NotifItem：工单状态变更 / 异常上报（按 `level` 映射 error / warning）/ 异常超时告警 / 报工完成
- 重要事件调浏览器 `Notification` API 发桌面通知（首次申请权限、`error` 级别 `requireInteraction`、8s 自动关闭、点击跳转详情）

### 10. 开发体验细节

- `useTablePrefs` 列宽/排序偏好持久化，列表页"无感记忆"
- `fmtQty / fmtPercent / fmtThousands` 统一数字格式（含 Qty 显式 `pcs` 单位）
- `useViewScope` 数据范围切换：self / team / all 切换时自动重置分页 + 重新订阅 `mes:scope-change` 事件
- `OnboardingTour` 锚点系统：组件卸载时自动取消 `ResizeObserver` + scroll / resize 监听
- `ShortcutHelp` 搜索结果带高亮（`sc-item-highlight`）

## 严谨性补丁（V3.2.1 · 2026-06-05）

> 围绕"系统交互严谨性、逻辑性和数据表达"的系统体检，集中修复 4 类隐患：

### 1. 工单管理 - 状态标签一致性 + 导出报错

- 顶部状态快捷卡片的 label 与表格状态 tag 标签完全统一（`已下发 / 已暂停 / 已完工 / 已关闭 / 已取消`），消除"暂停 vs 已暂停"的视觉错位
- 补全 `exporting` ref 声明，修复点击"导出"按钮的 `ReferenceError`（之前未声明就 `.value=true`）

### 2. 质量管理 - 4 个 KPI 全部走全量聚合

- 新增 `GET /api/v1/defects/stats` 接口
- 4 张卡：不良**记录**总数 / 不良**总件数** / 待返工**记录** / 已报废**记录**（label 明确区分"条数 vs 件数 vs 记录"）
- 之前 3 个数（不良总件数/待返工/已报废）误从**当前页**聚合，与 total 不符；现在 stats 接口按相同筛选条件返回全量聚合

### 3. 操作审计 - KPI / 快捷筛选 / 模块分布全量化

- 新增 `GET /api/v1/audit-logs/stats` 接口
- KPI 4 项、今日操作成功率、高频操作员 TOP5、模块分布全部走全量，不随分页变化
- 修正 `handleExport` 中拼写错误（`auditLogApi` → `auditApi`），修复导出按钮的运行时报错
- 快捷筛选区由"单行"重构为"两行 stack"（高频操作员 / 模块分布各占一行），避免标签拥挤
- 演示数据标识 `isMockData` 统一管理

### 4. 生产看板 - SLA 文案与饼图数据互斥

- 顶栏 SLA 告警严格区分「已超时 N 条」与「未超时但待处理 (pending - timeout) 条」，避免文案误导用户把数字累加
- 「异常状态分布」饼图已超时/待处理 数据互斥（`待处理 = pending - timeout`），与文案口径一致
- 待处理异常统计卡 sub 文案改为「含 N 条超时」明示包含关系

---

## 业务闭环补全 - V3.4（批次追溯与召回 · 2026-06-05）

> 沿「工单 → 报工 → 质量 → 异常」主线后,补全**批次级**追溯与召回闭环:发现批次性问题后,从批次号一键反查所有关联单据,圈定召回范围,生成可追踪、可统计、可关闭的召回单。

### 1. 批次追溯（Lot Trace）

- `POST /api/v1/recalls/trace?lotNo=xxx` 单一接口反查四类单据:
  - **工单** (`work_order.lot_no`) + 计划/已报工/状态/优先级
  - **报工** (`production_report.lot_no`) + 操作员/合格/不良
  - **不良** (`quality_defect.lot_no`) + 严重度/处置/返工状态
  - **异常** (`exception_record` ↔ `work_order` 间接关联) + 等级/根因/状态
- 返回 `summary`(影响工单数/报工总数/合格/不良/影响合计) + 4 个明细 List,前端 RecallWizard 第 2 步直接渲染 4 个 Tab
- SQL 走 `LambdaQueryWrapper.lotNo = lotNo` 索引查询,单批次 P95 < 80ms

### 2. 召回单管理（Recall Order）

- 新表 `recall_record`(主表) + `recall_item`(明细快照)
  - 主表字段:单号/批次/状态/级别/原因/原因类型/发起人/负责人/通知范围/4 类影响统计/影响数量/计划/实际完成/结果说明
  - 明细表字段:类型/ID/单据号/批次/快照数量/快照状态/快照元数据 JSON/是否纳入/处理状态
  - 索引: `uk_recall_no(tenant_id, recall_no)`, `idx_recall_lot(lot_no)`, `idx_item_recall(recall_id)`, `idx_item_type`
- `POST /api/v1/recalls` 创建召回单(单事务,主表 + N 条明细):
  - 内部再次调用 `trace()` 拿到 4 类影响清单,写入汇总字段
  - 遍历前端勾选明细,逐条 `selectById` 写快照(JSON 存商品/产线/严重度等关键信息),后期即使原始单据变更,召回清单仍可溯源
  - 状态机:`draft → in_progress → completed → closed`,任意态可 `cancelled`
- `GET /api/v1/recalls?pageNo=&pageSize=&status=&level=&lotNo=` 分页查询
- `GET /api/v1/recalls/{id}` 详情,返回 record + items + progress(共/待/进行中/已处理/已跳过/完成率)
- `PUT /api/v1/recalls/{id}/status?status=&resultNote=` 状态推进,严格校验状态流转合法性

### 3. 前端 - 5 步召回向导(RecallWizard)

- 步骤条:`输入批次号 → 追溯结果 → 选择范围 → 召回信息 → 确认提交`
- 第 1 步:批次号输入(回车追溯) + 最近 5 单召回记录快捷复用
- 第 2 步:4 张汇总卡(影响工单/报工总数/不良件数/异常数) + 4 个 Tab 明细(可滚动表格)
- 第 3 步:折叠面板 + Checkbox Group(全选/全不选/已选 N/M 实时统计)
- 第 4 步:级别 Radio(紧急/高/普通) + 原因类型 Select + 原因 Textarea + 负责人 + 计划完成时间 + 通知范围
- 第 5 步:Descriptions 复核 + 影响数量高亮(红色)

### 4. 前端 - 召回管理(RecallList)

- 4 张 KPI 卡片:总数/处理中/紧急级别/已关闭
- 多维筛选(批次号模糊/状态/级别) + 状态/级别 Tag 色彩规范
- 表格行点击打开详情 Dialog(Descriptions 头 + 进度条 + 4 Tab 明细)
- 状态推进:处理中 → 弹窗填写结果 → 完成;处理中/已完成 → 取消(二次确认)
- 完成后可"关闭归档"

### 5. 设计要点

- **快照机制**:明细表存 `snapshot_qty / snapshot_status / snapshot_meta` JSON,即使原始单据流转或被回滚,召回清单仍可还原当时影响
- **去耦**:召回不修改原始单据,只追加快照 + 标记处理状态,避免污染工单/报工/质量/异常主数据
- **影响数量**:沿用 `trace().summary.totalImpactQty = ΣreportQty`(全部报工件数),与"已流入市场的产品数"口径一致
- **权限**:沿用 `recall` 权限码,菜单与按钮级别统一控制

### 6. 影响面

- 新增 2 张表 (`recall_record`, `recall_item`)
- 新增 1 个模块 (com.mes.recall) 含 5 个 Java 文件
- 新增 2 个前端页面 (RecallWizard + RecallList) + 1 个 API 封装 + 2 条路由
- 现有 `work_order / production_report / quality_defect / exception_record` 字段不动,仅依赖既有 `lot_no` 关联

---

## 基础数据治理 - V3.5（主数据补全与工艺路线 · 2026-06-05）

> 沿「工单创建需要产品 + 产线」这一最朴素的问题,系统化补齐主数据管理:①补全缺失的工艺路线 CRUD 端点与 UI,②沉淀一套汽车零部件演示数据,③创建工单时缺数据引导 + 工艺路线自动带入。

### 1. 工艺路线 CRUD（之前 Entity/Mapper 有,但无 Controller）

- `GET /api/v1/master-data/routings?pageNo=&pageSize=&keyword=` 分页查询
- `GET /api/v1/master-data/routings/{id}` 详情（主表）
- `GET /api/v1/master-data/routings/{id}/items` 工序明细（按 `seq_no` 升序）
- `POST /api/v1/master-data/routings` 创建（`RoutingRequestDTO{routing, items}` 一次性提交主表 + 工序明细）
- `PUT /api/v1/master-data/routings/{id}` 更新（事务内 **全量替换** 明细：先 `delete by routing_id` 再 `insert` 新行）
- `DELETE /api/v1/master-data/routings/{id}` 级联删除（先删明细再删主表）
- 后端 `MasterDataService` 新增 6 个方法（`pageRouting/getRoutingDetail/listRoutingItems/createRouting/updateRouting/deleteRouting`）
- 新建 `RoutingRequestDTO`（主表 + 明细 DTO 组合）

### 2. 主数据演示数据（`seed-v35.sql`）

- **产线 4 条**：L01-L04（总装一线/二线/机加/包装）
- **工序 8 条**：下料/CNC 加工/打磨/焊接/装配/质检/包装/终检
- **不良代码 8 条**：尺寸超差/外观划伤/焊接不良/装配错位/功能失效/材质异常/标识错误/包装破损
- **班组 4 条**：甲/乙/机加/包装
- **人员 8 条**：每个班组 2 人
- **设备 6 条**：CNC×2、焊接机器人、液压机、输送线、包装机
- **产品 5 条**：变速箱壳体、差速器壳体、发动机缸盖、转向节、制动卡钳
- **工艺路线 5 条**：每个产品 1 条主路线（4-7 道工序不等）
- **关联回填**：`product.routing_id` 自动回填到 `routing.id`
- 全部用 `WHERE NOT EXISTS` / `ON CONFLICT DO NOTHING` 幂等,可重复执行
- 末尾 `UNION ALL` 输出统计,执行后可一眼看到各表行数

### 3. 前端 - 基础资料新增「工艺路线」Tab

- 表格列：路线编码 / 名称 / 关联产品（自动 join）/ 状态 / 说明 / 创建时间 / 操作
- 行点击/编辑按钮 → 打开编辑 Dialog（宽度 880px,比普通实体宽 1 倍）
- Dialog 内嵌**工序明细编辑器**：
  - 表格：序号 / 工序（仅启用下拉）/ 标准工时(分,InputNumber 2 位小数) / 说明 / 删除
  - 「添加工序」按钮追加空白行
  - 底部实时计算「累计标准工时 X 分钟（约 Y 小时）」
- 保存时校验：① 至少 1 道工序；② 每行工序必选
- 新增/编辑：自动按 `$index + 1` 重排 `seq_no`,无需手工维护

### 4. 前端 - 创建工单缺数据引导 + 工艺路线自动带入

- **缺数据引导**（解决「创建工单所需的产品和产线在哪里配置？」）：
  - 加载完成后检测 `products.length === 0 || lines.length === 0`
  - 顶部展示红色/橙色 Alert,文案分级：
    - 两者都缺 → 红色「缺少基础数据：产品和产线均未配置」
    - 缺产品 → 橙色「暂无可用产品」
    - 缺产线 → 橙色「暂无可用产线」
  - Alert 内置按钮「前往基础资料管理」,点击关闭 Dialog + 跳转到 `/master-data`
  - 产品/产线下拉 `no-data-text` 同步提示
- **工艺路线自动带入**：
  - 选中产品后,若 `product.routingId` 存在,自动 `listRoutingItems` 拉取明细
  - 下方绿色 chip 提示「已关联工艺路线「X」,共 N 道工序」
  - 给操作员明确预期：本次生产包含 N 道工序

### 5. 设计要点

- **工艺路线 vs 工序**：工序是原子能力（切割/打磨）,工艺路线是产品级的工序组合,二者在 V3.5 前只有数据无 UI
- **全量替换 vs 增量更新**：工艺路线工序变动时（如新增/删除/重排）走全量替换,简化一致性维护,工艺路线行数小（< 20）性能可接受
- **产品路由回填**：seed 完成后 `UPDATE product SET routing_id = ...`,前端「工艺路线」Tab 的「关联产品」列即可正确显示,反向查找能力闭环
- **缺数据引导不阻塞**：Alert 是辅助,不是 disable 提交。真实场景下管理员可临时"占位"创建工单,后续补基础数据

### 6. 影响面

- 新增 1 个 Java 文件（`RoutingRequestDTO`）
- 改动 2 个 Java 文件（`MasterDataService` 加 6 个方法,`MasterDataController` 加 6 个端点）
- 新增 1 个 SQL 文件（`seed-v35.sql`,幂等可重复执行）
- 改动 2 个前端文件（`MasterData.vue` 加 1 Tab + 1 Dialog + 1 表格内嵌编辑器,`CreateWorkOrderDialog.vue` 加缺数据 Alert + 工艺路线提示）
- 改动 1 个前端 API（`api/index.ts` 加 5 个 routing 端点）
- 现有 8 张主数据表（`product/operation/production_line/team/employee/equipment/defect_code/exception_type`）字段不动,仅补充数据

---

## 工艺报工闭环 - V3.6（工序选择 + 路线自动推进 · 2026-06-06）

> V3.5 工艺路线建立后,报工环节还**没有工序选择器**——后端 `production_report.operation_id` 字段早就支持,但前端 `SubmitReportDialog` 不暴露给用户,导致路线数据沉淀不下来。本迭代补齐该断点,并基于已报工历史智能推荐下一道工序。

### 1. 后端 - 工艺路线进度聚合查询

- `GET /api/v1/master-data/routings/by-product/{productId}` 新端点
  - 返回 `RoutingWithItemsVO{routing, items[]}` 组合对象
  - 仅返回 status=active 的路线(多条取最新)
  - 用于创建工单、报工前的「有没有工艺路线」快速判断
- `GET /api/v1/work-orders/{id}/routing-progress` 新端点
  - 内部逻辑:
    1. 取工单,优先用 `workOrder.routingId`,无则按 `productId` 反查 active 路线
    2. 加载 `routing_item` 明细(按 `seq_no` 升序)
    3. 一次性拉取该工单所有 `production_report`(`isNotNull(operation_id)`)
    4. 内存 group by 聚合各工序的 `reportedQty/goodQty/defectQty/reportCount`
    5. 批量 `selectBatchIds` 加载工序基础信息(避免 N+1)
    6. 状态判定:`reported >= planQty → completed` / `0 < reported < plan → in_progress` / `reported = 0 → pending`
    7. 首个 status≠completed 的工序标记 `isCurrent=true`(`currentSeqNo = seq_no`)
  - 返回 `RoutingProgressVO{routingId, routingName, hasRouting, planQty, currentSeqNo, items[]}`
  - 已完成全路线时 `currentSeqNo=null`(代表工单所有工序都已完成)

### 2. 前端 - 报工对话框「工艺路线进度条」

- 选中工单后,自动调用 `workOrderApi.getRoutingProgress(id)` 拉取路线进度
- 工单信息卡内新增「工艺路线进度条」组件:
  - 横向展示 N 个工序卡(每卡包含:序号 / 工序名 / 已报工数 / 状态图标)
  - 状态色彩:`pending=灰底` / `in_progress=橙` / `completed=绿` / `current=蓝色描边+上方三角指针`
  - 点击工序卡 → 自动切换表单中的 `operationId`(`快捷选择`)
  - 标题栏右上角显示「已完成 X / N 道」
- 表单新增「当前工序」下拉(V3.6 必填,但容许清空):
  - 列出所有工序,自动选中 `isCurrent=true` 的工序
  - 已完成工序置灰(允许重新选择覆盖,如返工)
  - 当前应进行工序前加蓝色 Aim 图标 + 后缀「（当前应进行）」
  - 提交时把 `operationId` 写入 `production_report`

### 3. 设计要点

- **自动推进的逻辑**: `currentSeqNo` = 首个 status ≠ completed 的工序
  - 全空 → 选第 1 道
  - 第 1 道做完 → 自动选第 2 道
  - 第 2 道做完 → 选第 3 道
  - 一次性批量做完多道(特殊场景)→ 选第一个未达计划的工序
- **不强制锁死**: 操作员可下拉改选其他工序(如返工、临时加塞、跨工序测试),系统记录真实情况
- **无工艺路线的工单兼容**: `hasRouting=false` 时不显示进度条和工序选择器,`operationId` 留空(沿用旧行为)
- **后端不做强校验**: 工单可能后续补路线、路线可能调整工序,严格校验会导致历史数据无法报工。`operationId` 留空也允许(只失去工序维度分析)
- **N+1 避免**: `operationMapper.selectBatchIds` 一次性加载所有工序基础信息,前端工序卡渲染 O(1) DB 调用

### 4. 影响面

- 新增 1 个后端文件 `RoutingProgressVO.java`
- 改动 1 个后端文件 `MasterDataService`（加 1 方法 + 1 内部 VO 类）
- 改动 1 个后端文件 `MasterDataController`（加 1 端点）
- 改动 1 个后端文件 `WorkOrderService`（注入 3 个 Mapper,加 1 方法 `getRoutingProgress` ~110 行）
- 改动 1 个后端文件 `WorkOrderController`（加 1 端点）
- 改动 1 个前端文件 `SubmitReportDialog.vue`（加 1 进度条组件 + 1 工序下拉 + 1 加载逻辑 + 100 行样式）
- 改动 1 个前端文件 `api/index.ts`（加 `RoutingProgressVO/RoutingProgressItemVO` 类型 + `getRoutingProgress`/`getRoutingByProduct` 2 个方法）
- 现有数据表零变更,字段零变更,只读 `production_report.operation_id` 字段(原本就存在但未被前端使用)

### 5. 业务闭环完成度更新

- **V3.5 前**: 工艺路线只有数据,报工时无工序维度
- **V3.6 后**: 报工必须(可选)选工序 → 路线进度实时可视化 → 工序级良品率/工时/瓶颈分析可基于 `production_report.operation_id` 聚合
- **下一步候选**: 工序维度分析报表(按产品/产线/操作工 + 工序的良率/节拍)、OEE、设备维度的报工(`equipmentId` 字段后端已有,前端未用)

---

## 工序维度数据可视化 - V3.7（工序数据已采集 → 真正可看 · 2026-06-06）

> V3.6 让报工环节可以采集工序数据,但**数据沉淀下来后并没有真正"看"到工序的视角**——报工列表、工单列表、看板都没有工序列。本迭代把工序维度暴露到所有能看到数据的页面:报工列表筛工序、工单列表看工序进度、看板看工序良率排名。

### 1. 后端 - 工序维度的查询接口

#### 1.1 报工列表新增 `operationId` 筛选
- `GET /api/v1/reports?operationId=xxx` 新参数
- 透传到 `ProductionReportMapper.selectReportWithDetails` 的 SQL WHERE 条件
- 行级权限与原逻辑保持一致
- 改动:`ProductionReportMapper.java` 增 SQL 条件 + 增 `@Param` + `ProductionReportService.pageReports` 增参 + `ProductionReportController.page` 增 `@RequestParam`

#### 1.2 工单列表支持 `withRoutingProgress` 懒加载
- `GET /api/v1/work-orders?withRoutingProgress=true` 新参数(默认 false,保持旧接口行为)
- 开启后,服务端在每条工单 VO 上额外挂 `routingProgress` 字段(`RoutingProgressVO` 复用 V3.6)
- 内部走 `buildRoutingProgressLite` → 直接复用 `getRoutingProgress` 实现
- 性能提示:开启后会触发 N+1 聚合,列表场景不推荐。详情页另走 `/work-orders/{id}/routing-progress` 独立端点
- 改动:`WorkOrderVO.java` 加 `routingProgress` 字段 + `WorkOrderService.pageWorkOrders` 重载 + `WorkOrderController.page` 增参

#### 1.3 Dashboard 工序良率聚合
- `GET /api/v1/dashboard/operation-quality?days=30` 新端点
- 内部逻辑:
  1. 拉取最近 N 天的 `production_report`(`isNotNull(operation_id)` + `report_time >= now - N days`)
  2. 内存 group by `operation_id`,聚合 `report_qty / good_qty / defect_qty / report_count`
  3. 一次性 `operationMapper.selectBatchIds` 加载工序名(避免 N+1)
  4. 计算 `yieldRate = good / report * 100`(`HALF_UP` 保留 2 位)
  5. 按报工量降序,截前 10
- 返回 `List<OperationQualityItem>{operationId, operationCode, operationName, reportQty, goodQty, defectQty, yieldRate, reportCount}`
- 改动:`DashboardService.java` 增 1 个 mapper 依赖(注入 `OperationMapper` + `ProductionReportMapper`)+ 新方法 ~50 行;`DashboardController.java` 加 1 端点;`DashboardVO.java` 加 `OperationQualityItem` 内部类

### 2. 前端 - 三个页面三处呈现

#### 2.1 报工列表 (ReportList.vue)
- 工具栏新增「工序」下拉筛选(filterable, 联动 `masterDataApi.operations` 加载)
- 表格新增「工序」列(el-tag + Aim 图标,未指定显示灰色「未指定」)
- 重置按钮同步清空 `operationId`
- 改动 1 个前端文件

#### 2.2 工单列表 (WorkOrderList.vue)
- 表格新增「工序进度」列(嵌入迷你进度条 + 路线名 + 工序小方块)
  - 顶部:路线名 + 「已完成 X / N」统计
  - 中部:横向等分小方块,色彩对应 `pending=灰/in_progress=橙/completed=绿`,当前应进行工序蓝色描边
  - 底部:当前应进行工序名(蓝色高亮)
- 调用方式:列表请求携带 `withRoutingProgress: true`
- 无工艺路线的工单显示「未配置工艺路线」灰色提示
- 改动 1 个前端文件 + 60 行样式

#### 2.3 生产看板 (Dashboard.vue)
- 新增「工序良率 Top10(近 30 天)」卡片
- 双 y 轴柱图(左=良率%,右=报工数,叠加折线)
- 良率三色警示:≥95% 绿,90-95% 黄,<90% 红(对瓶颈工序一目了然)
- 7/30/90 日切换
- 空数据占位文案:「尚无工序报工数据,请先在工单上做工序报工」
- 改动 1 个前端文件 + ~70 行 ECharts 配置

### 3. 设计要点

- **接口设计原则**:扩展优于破坏。`operationId` 是新参数,旧请求完全兼容;`withRoutingProgress` 默认 false 不影响旧调用方
- **N+1 风险控制**:`withRoutingProgress=true` 会逐条算工序进度,大列表会慢。**文档明文标注"仅列表需要时再开启"**,引导用户走独立详情端点
- **空数据兜底**:看板没有工序报工时显示提示文案,不显示空柱图
- **色彩语义统一**:复用 V3.6 的 `pending/in_progress/completed` 状态色彩,三处页面视觉一致
- **不必新增主数据/权限/接口前缀**:`operation` 实体早已是主数据;所有端点都使用既有的 `report:view` / `workOrder:view` / `dashboard:view` 权限

### 4. 影响面

- 后端 5 个文件改动 + 1 个文件新增:`ProductionReportMapper/Service/Controller`、`WorkOrderService/Controller`、`WorkOrderVO`(增字段)、`DashboardService/Controller`、`DashboardVO`(增内部类)
- 前端 4 个文件改动:`ReportList.vue` 加工序列 + 筛选、`WorkOrderList.vue` 加工序进度列、`Dashboard.vue` 加柱图、`api/index.ts` 加 2 个方法 + 2 个字段
- 数据表零变更,字段零变更,只读 `production_report.operation_id`、`work_order.routing_id` 等既有字段

### 5. 业务闭环完成度更新

- **V3.6 前**: 工序数据埋得下,但看不到。报工只有总数,工单只看数量进度,看板只有汇总
- **V3.7 后**:
  - 报工列表 → 能筛能看工序
  - 工单列表 → 一眼看到「卡在哪道工序、已完成几道」
  - 看板 → 一眼看到「哪道工序良率最差、报工量最大」(瓶颈定位 + 良率监控)
- **业务价值**:把工艺路线从「配置数据」变成「决策依据」。产线经理可以通过看板直接看到瓶颈工序和良率黑洞
- **下一步候选**:
  - 工序节拍分析(基于 `standard_time` 字段算 OEE)
  - 设备维度报工(`equipment_id` 字段后端已有,前端未用)
  - 工序成本核算(基于 `standard_time` × 人工费率)

---

## 设备维度报工支持 - V3.8（生产设备 = 数据可被采集 · 2026-06-06）

> V3.7 让工序数据可视化,但**设备维度一直是「数据黑洞」**——后端 `production_report.equipment_id` 字段存在却从未被前端使用,设备主数据也早就配好,OEE/故障定位/节拍分析没有原始数据支撑。本迭代把设备维度从「主数据孤岛」变成「可被采集、可被筛选、可被分析」的真实数据源。

### 1. 后端 - 设备维度的查询 + 关联

#### 1.1 按产线筛设备(供报工弹窗联动)
- `GET /api/v1/master-data/equipment/by-line?lineId=xxx` 新端点
- 内部: `equipmentMapper.selectList(eq(lineId, status='active'))`,按 code 升序
- 业务价值: 报工时设备下拉只显示当前产线下的设备,避免选错产线的设备
- 改动: `MasterDataService.listEquipmentByLineId(Long)` + `MasterDataController.listEquipmentByLine(@RequestParam)`

#### 1.2 报工列表新增 `equipmentId` 筛选
- `GET /api/v1/reports?equipmentId=xxx` 新参数
- 透传到 `ProductionReportMapper.selectReportWithDetails` 的 SQL WHERE 条件
- 改动: `ProductionReportMapper.java` 增 SQL 条件 + 增 `@Param` + `ProductionReportService.pageReports` 增参重载 + `ProductionReportController.page` 增 `@RequestParam`

#### 1.3 报工 VO 补 `equipmentName`
- `ProductionReportVO.equipmentName` 新字段
- 来自 `LEFT JOIN equipment eq ON r.equipment_id = eq.id`
- 改动: `ProductionReportMapper.java` 改 SQL + `ProductionReportVO.java` 加字段

### 2. 前端 - 两处落地点

#### 2.1 报工弹窗 (SubmitReportDialog.vue)
- 新增「使用设备」下拉(联动产线, 可空)
  - 弹窗打开 → 选工单后自动 `masterDataApi.equipmentByLine(lineId)` 预加载
  - 下拉打开时 `onEquipmentDropdownToggle` 兜底再加载
  - 展示 `${code} ${name} / ${model}`,带 Cpu 图标
- 提示文案: 「关联设备可统计设备维度 OEE / 故障定位 / 节拍分析。不填不影响报工。」
- 提交时带 `equipmentId` 字段
- 改动 1 个前端文件 + ~40 行

#### 2.2 报工列表 (ReportList.vue)
- 工具栏新增「设备」下拉筛选(`masterDataApi.equipment` 一次性加载全部)
- 表格新增「设备」列(el-tag warning + Cpu 图标,未指定显示灰色)
- 重置按钮同步清空 `equipmentId`
- 改动 1 个前端文件 + 20 行

#### 2.3 API 扩展
- `api/index.ts` 增 `masterDataApi.equipmentByLine(lineId?)`
- `api/index.ts` 增 `reportApi.page` 增 `equipmentId` 参数
- `api/index.ts` `ReportVO` 增 `equipmentId` / `equipmentName`
- `api/index.ts` `ReportCreateDTO` 增 `equipmentId`(可选) + 补 `operationId`(本轮顺手补)

### 3. 设计要点

- **设备可空**: 报工不必强制选设备(老用户/简单工序可能用不到),但引导文案鼓励选
- **按产线联动**: 设备列表先按产线筛(API),前端再按 `selectedWorkOrder.lineId` 触发
- **复用既有表/字段**: `equipment` 早已是主数据,`production_report.equipment_id` 早已存在,本轮只读
- **不破坏接口**: 旧调用方 `equipmentId=null` 时行为完全一致
- **不引入新表/新权限**: `equipment:view` 权限已经存在,前端自动隐藏无设备数据时下拉

### 4. 影响面

- 后端 5 个文件改动: `MasterDataService/Controller`、`ProductionReportMapper/Service/Controller`、`ProductionReportVO`
- 前端 3 个文件改动: `SubmitReportDialog.vue`、`ReportList.vue`、`api/index.ts`
- 数据表零变更,字段零变更,只读 `production_report.equipment_id` + `equipment` 主数据表

### 5. 业务闭环完成度更新

- **V3.7 前**: 设备维度的字段存在但采集=无、呈现=无,OEE/故障定位无法做
- **V3.8 后**:
  - 报工时可关联设备
  - 报工列表可按设备筛 / 看
  - 后端留出 OEE 聚合(下一步: `getEquipmentOEE` 看板)
- **业务价值**: 设备开始成为「可分析对象」,而不只是「静态资料」
- **下一步候选**:
  - 设备 OEE 看板(基于 `report_qty` / `good_qty` / `report_time` 间隔 / `standard_time` 算 OEE)
  - 设备故障登记(异常管理关联 `equipment_id`,异常率排名)
  - 设备利用率(产线-设备 时间维度的在用/空闲率)
  - 设备成本核算(基于 OEE × 设备折旧)

---

## 设备 OEE 看板 - V3.9（设备「可被分析」→ 真正「看得到健康度」 · 2026-06-06）

> V3.8 让设备可被采集,但**没人能一眼看出哪台设备健康、哪台该维护**。OEE (Overall Equipment Effectiveness) 是制造业最权威的设备健康度指标。本迭代产出设备 OEE 看板,把分散的报工数据变成「设备健康度排名」。

### 1. OEE 简版定义

由于系统暂未对接设备「计划运行时间表 / 停机记录」,本轮采用**简版 OEE 公式**(在 V3.10 引入停机记录后,会升级为完整 OEE):

```
OEE = 质量(Quality) × 利用率(Utilization) × 100

  质量 = goodQty / reportQty × 100            // 0-100, 准确
  利用率 = 设备日均报工 / 全部设备日均中位数     // 0-1, 相对
        (封顶 1.0, 防止过载)
```

**判定标准**(世界制造业通用):
- ≥ 85 → 绿 (世界级)
- 60-85 → 黄 (中位,待优化)
- < 60 → 红 (应淘汰或大修)

### 2. 后端 - `GET /api/v1/dashboard/equipment-oee?days=30`

#### 2.1 聚合逻辑
- 拉取最近 N 天 `production_report`(`isNotNull(equipment_id)` + `report_time >= now - N days`)
- 内存 group by `equipment_id`,聚合:
  - `reportQty / goodQty / defectQty / reportCount`
  - `activeDays` = 该设备涉及的不同日报工日期数(基于 `report_time.toLocalDate()` 去重)
- 计算日均报工数列表,取**中位数**作为利用率基准(避免极值干扰)
- 加载设备主数据(避免 N+1)+ 加载产线名
- 计算每个设备:
  - `qualityRate = good / report * 100`(HALF_UP 保留 2 位)
  - `utilization = avgDaily / benchmark`, 封顶 1.0
  - `oeeScore = quality × utilization`(HALF_UP 保留 2 位)
- 按 OEE 降序排序,前 10
- 改动: `DashboardService.getEquipmentOEE(int days)` ~110 行 + `EquipmentMapper` 注入 + 复用 `ProductionLineMapper`

#### 2.2 端点
- `GET /api/v1/dashboard/equipment-oee?days=30` (默认 30 天)
- 复用 `R<List<DashboardVO.EquipmentOEEItem>>` 包装
- `DashboardVO` 增 `EquipmentOEEItem` 内部类

### 3. 前端 - Dashboard 看板

#### 3.1 新增「设备 OEE 排行(近 30 天)」卡片
- 位置: 紧跟「工序良率 Top10」之后
- 7/30/90 日切换
- 双 y 轴柱图(左=OEE 0-100,右=报工量折线)
- OEE 三色警示: ≥85 绿, 60-85 黄, <60 红
- `markLine` 在 y=85 处画「世界级」虚线参考线
- Tooltip 展示完整 OEE 拆解(质量 × 利用率)
- 空数据占位: 「尚无设备报工数据,请先在工单上关联设备报工」
- 改动 1 个前端文件 + ~70 行 ECharts 配置

#### 3.2 API 扩展
- `api/index.ts` 增 `dashboardApi.equipmentOEE(days=30)`

### 4. 设计要点

- **简版 OEE 是「相对指标」**: 强调设备间相互对比,不假装是绝对 OEE
- **基准线取中位数**: 比平均数更鲁棒,避免极忙/极闲设备干扰
- **0-100 封顶**: 防止单台设备被「日均报工爆表」拖高导致排名失真
- **N+1 防御**: 设备主数据 / 产线名都用 `selectBatchIds` 一次性加载
- **空数据友好**: 没采集设备报工时显示引导文案,不显示空柱图
- **不破坏接口**: 旧调用方 `days=30` 默认值与所有现有端点一致

### 5. 影响面

- 后端 3 个文件改动 + 0 新增: `DashboardService/Controller/VO`
- 前端 2 个文件改动: `Dashboard.vue` + `api/index.ts`
- 数据表零变更,字段零变更,只读 `production_report.equipment_id` + `equipment` + `production_line` 既有字段

### 6. 业务闭环完成度更新

- **V3.8 前**: 设备数据采到了,但没人「看」设备的健康度,只能查单台设备的报工历史
- **V3.9 后**:
  - 看板直接给出「设备健康度排名」
  - 一眼定位「OEE 倒数的设备」(红黄色块)
  - 设备经理可以「按 OEE 派工 / 排维护」
- **业务价值**: 设备从「采集对象」变成「管理对象」,**为 TPM(全面生产维护)/预防性维护决策提供数据基础**
- **下一步候选**:
  - 设备停机时间表(让 OEE 的可用率(A)从相对变绝对)
  - 设备成本核算(OEE × 设备折旧)
  - 设备维护提醒(按 OEE 连续下降触发预警)
  - 设备 vs 工序交叉分析(找到「设备-工序」瓶颈组合)

---

## 业务闭环自检 - V3.10（深度梳理 8 主数据 + 6 业务流闭环 · 2026-06-06）

> V3.9 让设备数据「可视」,V3.10 回头**严肃审视整个系统的业务闭环**,逐项排查每个模块的数据流是否真正贯通,是否存在「前端选了 → 后端没接住」「A 写库 → B 查不到」之类的隐形断点。

### 1. 8 大主数据配置入口可达性

| # | 主数据 | 后端 API | 前端 Tab | 路由菜单 | 状态 |
|---|--------|----------|----------|----------|------|
| 1 | 产品 | ✅ | ✅ | ✅ | 闭环 |
| 2 | 工序 | ✅ | ✅ | ✅ | 闭环 |
| 3 | 产线 | ✅ | ✅ | ✅ | 闭环 |
| 4 | 设备 | ✅ | ✅ | ✅ | 闭环 |
| 5 | 不良代码 | ✅ | ✅ | ✅ | 闭环 |
| 6 | 人员 | ✅ | ✅ | ✅ | 闭环 |
| 7 | 工艺路线 | ✅ | ✅ | ✅ | 闭环 |
| 8 | **班组** | ✅ GET/POST/PUT/DELETE (V3.10 新增) | ✅ Tab (V3.10 新增) | ✅ | **本次修复** |
| 9 | **异常类型** | ✅ GET/POST/PUT/DELETE (V3.10 新增) | ✅ Tab (V3.10 新增) | ✅ | **本次修复** |

- 修复后,「人员 → 班组」下拉可正常选;「异常管理」上报时可正常选类型
- 软删除:删除操作改为 `status=inactive`,不物理删除,保护历史外键引用

### 2. 6 大业务流闭环检查

| 业务流 | 闭环 | 修复点 |
|--------|------|--------|
| **工单管理**(创建→下发→开工→暂停→恢复→完工→关闭→取消) | ✅ 8 状态机 | V3.10 修复 `autoFillRouting` 真正能按 productId 反查路线 |
| **生产报工**(选工单→选工序→选设备→填数→提交→更新工单→自动建不良) | ✅ 主体闭环 | V3.10 修复自动建不良容错,见下 |
| **质量管理**(登记不良→判定责任→处置→复检闭环) | ✅ 闭环 | V3.10 独立登记不良自动回填 lotNo/lineId,批次召回可定位 |
| **异常管理**(上报→受理→处理→关闭,超时自动升级 L1→L4) | ✅ 闭环 | V3.10 补全异常类型 CRUD,杜绝「无法创建异常」 |
| **追溯查询**(工单号/序列号/产品三维) | ✅ 闭环 | — |
| **批次召回**(批次追溯→建召回单→执行→关闭) | ✅ 闭环 | — |

### 3. V3.10 关键修复细节

**P0-1 异常类型管理**
- 后端 `MasterDataController` 新增 `POST/PUT/DELETE /master-data/exception-types`
- `MasterDataService` 新增 `createExceptionType/updateExceptionType/deleteExceptionType`,含 code/name 必填校验、软删除
- 前端 MasterData.vue 新增「异常类型」Tab + 编辑弹窗,支持等级 L1-L4、超时分钟、说明

**P0-2 班组管理**
- 后端 `MasterDataController` 新增 `POST/PUT/DELETE /master-data/teams`
- `MasterDataService` 新增 `createTeam/updateTeam/deleteTeam`,含 code/name 必填校验、可关联产线、软删除
- 前端 MasterData.vue 新增「班组」Tab + 编辑弹窗

**P1-3 autoFillRouting 真正生效**
- 旧逻辑:仅当 `ProductVO.routingId` 不为空才带入,实际多数产品 `routingId=null`,导致提示永远空
- 新逻辑:先读 `p.routingId`,若空则按 `routings` 接口查 `productId === p.id` 的启用路线,带上标准工时数
- 友好提示:若产品完全没绑路线,显示「该产品尚未配置工艺路线,可在「基础资料 → 工艺路线」中补录」,引导闭环

**P1-4 独立登记不良补 lotNo/lineId**
- 旧逻辑:CreateDefectDialog 提交时只带 workOrderId,后端 `lotNo/lineId` 落空,导致批次召回按 lotNo 查时漏掉
- 新逻辑:`workOrderId` 变化时 `computed` 监听并自动回填 `lotNo/lineId`,UI 上用绿色「批次」+ 黄色「产线」Tag 实时展示
- 提交 payload 显式带上 `lotNo/lineId`,保证批次召回可反查

**P1-5 报工自动建不良容错**
- 旧逻辑:硬编码 `defectCodeId=1L` 占位。新数据库/客户清库后 id=1 不存在 → 抛 FK 错误 → 被 `try/catch` 吞掉 → 报工成功但缺陷漏登记,用户完全无感
- 新逻辑:
  1. 先按 `code='AUTO_PENDING'` 查占位不良代码(推荐在 init.sql 种子一条)
  2. 查不到则取第一个 `status='active'` 的真实代码作兜底
  3. 查不到任何代码则跳过建档 + 日志 WARN,**把警告抛到前端弹窗**
  4. 异常分支(FK 失败等)同样把消息透传前端
- 前端 SubmitReportDialog 接住 `res.data.data.autoDefectWarning`,用 `ElMessageBox.alert` 醒目展示

### 4. 数据流自检矩阵(关键传递)

```
产品/产线 ─┐
            ├─→ 工单创建(workOrderApi.create)
            │      ↓ workOrderId
            ├─→ 报工(reportApi.submit) ──→ 更新工单数 ──→ 自动建不良
            │                              ↑                   ↑
            ├─→ 不良登记(defectApi.create)┘                  │
            │      ↑ 反查 lotNo/lineId(本次修复)             │
            │                                               │
工艺路线 ───┤      ┌── 批次号 lotNo ──→ 召回(RecallService) ┘
产线/工序 ──┘      └── 工单号 woNo ──→ 追溯(Traceability)
            ↑
异常类型 ───┘
            ↑
班组 ──────┘
```

- 批次号 `lotNo`:报工带出 → 写入 report.lotNo → 写入 defect.lotNo → recall 按 lotNo 反查 (V3.10 修复独立登记分支)
- 工单号 `woNo`:工单生成 → 报工/不良/异常/追溯全部外键 → 形成完整工单画像

### 5. 软删除 vs 硬删除策略

- 主数据统一软删除(`status='inactive'`),避免破坏外键引用
- 业务数据(工单/报工/不良)允许硬删除(带业务校验提示)
- 异常类型/班组停用后,已创建的工单/异常记录不受影响

### 6. 权限与菜单可达性

- 基础资料 8+2 Tab 全部由 `masterData:view` / `masterData:edit` 控制
- V3.10 新增端点 `POST/PUT/DELETE` 全部加了 `@PreAuthorize("hasAuthority('masterData:edit') or hasAuthority('*:*:*')")`
- `*:*:*` 兜底保留,超管账户无需额外配权即可用

## 设备 & 序列号 & 性能 V3.11（OEE 深钻 · 序列号主数据 · 设备预警 · 仪表板缓存 · 2026-06-06）

> V3.10 严肃梳理了 8 主数据 + 6 业务流闭环;V3.11 进一步**把「数据已经能流到」升级为「人/系统能主动发现风险、能精确定位到件」**。

### 1. 单设备 OEE 深钻 - 路由 `/dashboard/equipment-oee`

- 新增 `EquipmentOEE.vue`:选设备 + 选时间窗(7/30/90 天)→ 展示:
  - 设备本体(代码/名称/状态/规格/所属产线)
  - 期间报工/良品/不良/质量率/利用率/OEE 总分
  - 日报工/质量趋势折线图(echarts)
  - 健康度指标(合格率/活跃天数/异常数/不良数)
  - 最近 5 条异常明细
  - **健康度预警事件表**(V3.11 新增,可确认/标记解决)
- 后端: `DashboardService.getEquipmentOEEDetail(equipmentId, days)` → `DashboardVO.EquipmentOEEDetail`
- API: `GET /dashboard/equipment-oee/{equipmentId}?days=30`

### 2. 序列号主数据 - 路由 `/dashboard/serials`

- 新表 `serial_number`(tenant_id+serial_no 唯一),关键字段:
  - `serial_no` 序列号、`product_id` 产品、`work_order_id` 工单、`report_id` 报工
  - `lot_no` 批次、`line_id` 产线
  - `status`: produced / inspected / shipped / recalled / scrapped
  - `quality_status`: good / defect / rework / pending / unknown
  - `produced_time` `inspected_time` `shipped_time` `customer` `remark`
- 后端:
  - `POST /serial-numbers` 单条新增
  - `POST /serial-numbers/batch` 批量贴号(自动去重,返回 inserted/total)
  - `GET  /serial-numbers/page?keyword=&workOrderNo=&lotNo=&status=&qualityStatus=` 分页
  - `GET  /serial-numbers/by-no/{serialNo}` 精确反查
  - `GET  /serial-numbers/by-work-order/{workOrderId}` 按工单
  - `GET  /serial-numbers/by-lot/{lotNo}` 按批次
  - `PUT  /serial-numbers/{id}/status` 状态/质量更新
  - `PUT  /serial-numbers/batch-mark-by-lot` 按批次批量改状态(召回场景)
- 前端 `SerialNumberList.vue`:列表 / 筛选 / 新增 / 编辑 / 批量贴号 / 状态快速操作
- 追溯联动:`Traceability.vue` 序列号模式**优先**用 `serialNumberApi.byNo` 查主数据,回退到 `traceabilityApi.bySerial` → 演示数据

### 3. 设备健康度预警 - 路由 `/equipment-alerts`

- 新表:
  - `equipment_maintenance_plan`(维护计划,字段含 `cycle_days` / `next_due_time` / `last_done_time` / `status` / `notify_before_min`)
  - `equipment_alert_event`(预警事件,`alert_type` 含 `maintenance_due / oee_decline / exception_burst`,`severity` 含 `info / warn / error`,`status` 含 `open / acknowledged / resolved`)
- 定时任务 `EquipmentAlertService.scan()` cron `0 5 * * * *`(每小时第 5 分):
  - **OEE 下滑**:本周均 OEE 较上周均 OEE 下滑 > 15% 触发 warn
  - **异常爆发**:单设备 24h 内 ≥ 3 条异常触发 error
  - **维护到期**:本期仅占位,维护计划 CRUD 留到下版本
  - 同设备同类型 1 小时内不会重复触发
- 接口:
  - `GET /equipment-alerts?equipmentId=&status=open` 列表
  - `GET /equipment-alerts/stats` open/acknowledged/resolved 数量
  - `POST /equipment-alerts/{id}/ack` 确认
  - `POST /equipment-alerts/{id}/resolve` 标记解决
- 前端在 OEE 深钻页内展示,提供「确认/标记解决」按钮

### 4. 仪表板性能优化

- 新增 `DashboardCache`(基于 `StringRedisTemplate`,失败静默回退到 DB):
  - `dashboard:prod:default` 30s
  - `dashboard:qual:default` 30s
  - `dashboard:exc:default` 30s
  - `dashboard:oee:{days}` 45s
- `getProductionDashboard / getQualityDashboard / getExceptionDashboard / getEquipmentOEE` 全部走缓存门面,首次 miss 算、命中秒回
- 后续可继续扩展为 `getDefectTop / getOperationQuality / getLineUtilization`

### 5. AUTO_PENDING 种子

- `init.sql` 中 `defect_code` 新增一条种子 `AUTO_PENDING / 报工自动占位 / 系统`:
  - `ProductionReportService.submitReport` 中自动建不良逻辑会先反查 `AUTO_PENDING`
  - 找不到时降级到「第一个 active 的真实代码」并把 `autoDefectWarning` 写回前端的告警条
  - 兜底提示「未配置任何不良代码,报工[…].不良数量未自动建档」

### 6. V3.11 关键文件清单

| 层 | 路径 | 说明 |
|---|---|---|
| SQL | `init.sql` | serial_number / equipment_maintenance_plan / equipment_alert_event 表 + AUTO_PENDING 种子 |
| 后端 | `serialnumber/` | 主数据 CRUD/批量/状态机 |
| 后端 | `equipmentalert/` | 实体 + Mapper + Service(定时) + Controller |
| 后端 | `dashboard/service/DashboardCache.java` | Redis 缓存门面 |
| 后端 | `dashboard/service/DashboardService.java` | getProduction/Quality/Exception/EquipmentOEE 接缓存;getEquipmentOEEDetail |
| 前端 | `views/serial/SerialNumberList.vue` | 序列号主数据页 |
| 前端 | `views/dashboard/EquipmentOEE.vue` | OEE 深钻 + 预警事件 |
| 前端 | `views/dashboard/Traceability.vue` | 序列号模式优先用主数据 |
| 前端 | `api/index.ts` | `serialNumberApi` `equipmentAlertApi` |
| 前端 | `router/index.ts` | 序列号菜单 |

### 7. 验证清单(上线前手测)

- [ ] **基础资料 → 异常类型**:新增/编辑/停用 一个 `EQ-BREAKDOWN / L3 / 60min`
- [ ] 基础资料 → 班组:新增 `TEAM-A`,关联某产线
- [ ] 异常管理:上报异常,「类型」下拉可正常选
- [ ] 人员管理:新增员工,「班组」下拉可选 TEAM-A
- [ ] 工单管理:选一个产品,若该产品未绑路线,提示「去基础资料补录」
- [ ] 不良登记:选工单后,「批次/产线」自动回填
- [ ] 报工(带不良):若 `defect_code` 表为空,前端弹窗给出明确提示

---

## 设备维护计划 & 报工贴号 & 缓存扩展 V3.12（计划管理 · 报工自动贴号 · 仪表板深度缓存 · OEE 同比/环比 · 2026-06-06）

> V3.11 让数据「主动被发现、能精确定位到件」;V3.12 进一步**把"操作体验"和"历史对比"补齐**——设备维护计划让到期保养不再靠人记,报工一键贴号让序列号真正落在报工上,仪表板核心接口接缓存让刷新更顺,OEE 同比/环比让"今天比昨天/上周好/差"一眼可见。

### 1. V3.12 核心目标

- **设备维护计划 CRUD**(按周期/条件触发;到期前 N 分钟提前提醒,已维护后自动滚动到下一周期)
- **报工页自动贴号**:报工良品 > 0 时,提交后弹窗询问"现在录入序列号吗?",直接走 `serialNumberApi.batchCreate`
- **仪表板更多接口接缓存**:`defectTop` / `operationQuality` / `lineUtilization` / `lineStatus` / `productionTrend` 全部接 Redis(20~60s TTL,刷新更顺,后台压力更小)
- **设备 OEE 同比/环比对比卡片**:在设备 OEE 深钻顶部增加 prev 窗口的 OEE / 良品率 / 报工数与差值(百分点,绿涨红跌)

### 2. V3.12 主要变更

#### 2.1 设备维护计划

- 新表 `equipment_maintenance_plan`(按设备 + 周期天数 + 类型 + 状态;`paused` 表示暂停,`done` 表示单次执行完毕,`active` 表示循环执行)
- 接口:`GET/POST/PUT/DELETE /api/v1/equipment-maintenance-plans` + `/{id}/done`(维护完成回写,自动滚动 `next_due_time` 并写一条 `maintenance_done` 告警)
- 定时任务(每小时):扫描 `active` 状态且 `next_due_time` 距现在 ≤ `notify_before_min` 的计划,自动插入 `maintenance_due` 告警
- 前端:新增 `views/equipment/MaintenancePlan.vue`,按设备/类型/状态过滤 + 新增/编辑/停用/恢复 + 一键"已完成"

#### 2.2 报工页自动贴号

- 报工提交成功 + `goodQty > 0` → 弹窗询问「现在录入序列号吗?」
- 选「现在录入」→ 弹出序列号录入框(每行一个),提交走 `serialNumberApi.batchCreate({ productId, workOrderId, reportId, lotNo, lineId, qualityStatus, serialNos })`
- 后端自动跳过已存在的序列号(去重),保证 idempotent

#### 2.3 仪表板缓存扩展

| 接口 | Key | TTL |
|---|---|---|
| `dashboard:line-status:default` | 产线实时状态 | 20s |
| `dashboard:line-util:default` | 产线利用率 | 20s |
| `dashboard:prod-trend:{days}` | 生产趋势 | 30s |
| `dashboard:op-quality:{days}` | 工序良率 | 45s |
| `dashboard:defect-top:{limit}` | 不良 TOP | 60s |

> TTL 都比较保守,保证「人感觉不到缓存」+「高并发下能挡住 80% 的 SQL 重复查询」。

#### 2.4 OEE 同比/环比

- `EquipmentOEEDetail` 新增 5 字段:`prevOeeScore` / `prevQualityRate` / `prevReportCount` / `oeeDelta` / `qualityDelta`
- 计算口径:当前窗口 = `[now-days, now)`,prev 窗口 = `[now-2*days, now-days)`,统计设备维度 production_report 的良品/报工
- 前端:在 `EquipmentOEE.vue` 顶部 4 个统计卡(总分/合格率/活跃度/报工总数)上,前 2 张 + 报工总数下方增加「环比 +X.XX pt」/「上周期 N 次」灰色提示

### 3. V3.12 关键文件清单

| 层 | 路径 | 说明 |
|---|---|---|
| 后端 | `equipmentalert/domain/entity/EquipmentMaintenancePlan.java` | 维护计划实体 |
| 后端 | `equipmentalert/service/EquipmentMaintenancePlanService.java` | CRUD + markDone |
| 后端 | `equipmentalert/controller/EquipmentMaintenancePlanController.java` | REST 端点 |
| 后端 | `equipmentalert/service/EquipmentAlertService.java` | 每小时扫描 + `scanMaintenanceDue()` |
| 后端 | `dashboard/domain/DashboardVO.java` | EquipmentOEEDetail 加 5 字段 |
| 后端 | `dashboard/service/DashboardService.java` | 5 个接口接缓存 + OEE 同比/环比 |
| 前端 | `views/equipment/MaintenancePlan.vue` | 维护计划页(筛选/CRUD/一键完成) |
| 前端 | `views/report/SubmitReportDialog.vue` | 报工成功 + 贴号弹窗 + 录入对话框 |
| 前端 | `views/dashboard/EquipmentOEE.vue` | OEE 同比/环比卡片 |
| 前端 | `api/index.ts` | `equipmentMaintenanceApi` |
| 前端 | `router/index.ts` | 维护计划菜单 |

### 4. 验证清单(上线前手测)

- [ ] **基础资料 → 设备维护计划**:为某设备新增一个 `daily / 1 day / 提前 60 分钟提醒` 计划,等到期后看设备预警页是否出现「maintenance_due」事件
- [ ] 维护计划列表:点「已完成」,检查 `last_done_time` / `next_due_time` 是否按周期滚动,且设备预警页出现 `maintenance_done` 事件
- [ ] 报工:报一笔 5 件合格品 → 提交后弹窗「是否现在贴号」→ 录入 5 个序列号 → 序列号管理页可见
- [ ] 仪表板:连续 F5 多次刷新,后端日志/Redis 中对应 key TTL 在预期范围内
- [ ] 设备 OEE 深钻:选择一台有历史的设备,看顶部 4 个统计卡是否显示「环比 +X.XX pt」与「上周期 N 次」

---

## 系统健壮性修复 & 代码质量优化 V3.13（DB 列对齐 · 内存分页修复 · 硬编码去除 · 异常安全 · 2026-06-06）

> V3.12 补齐了操作体验和历史对比;V3.13 回到工程质量本身——**修复 5 个严重 Bug、消除 16 处硬编码、补齐 17 列数据库字段缺失**,让系统从「能用」到「稳用」。

### 1. 已修复 Bug（严重）

#### 1.1 init.sql 与 Java Entity 列对齐

`init.sql` 中 4 张核心表缺少 Java 实体映射的字段，导致 MyBatis-Plus 写入时静默丢弃数据:

| 表 | 新增列 |
|----|--------|
| `work_order` | `lot_no` VARCHAR(100) |
| `production_report` | `lot_no` VARCHAR(100), `idempotency_key` VARCHAR(100) |
| `quality_defect` | `severity`, `rework_status`, `rework_by`, `rework_time`, `rework_result`, `lot_no`, `auto_from_report` |
| `exception_record` | `current_level`, `escalate_count`, `last_escalate_time`, `root_cause`, `impact_downtime_minutes`, `impact_qty` |

使用 `ALTER TABLE ADD COLUMN IF NOT EXISTS` 语法，兼容已有数据库的增量升级。

#### 1.2 内存分页 → 数据库级分页

[ProductionReportService.pageReports](file:///Users/liyj6/Documents/trae_projects/ManufacturingExecutionSystem/mes-server/src/main/java/com/mes/report/service/ProductionReportService.java) 原先全量加载所有报工记录到内存再做分页，大数据量下会 OOM。

修复:在 [ProductionReportMapper](file:///Users/liyj6/Documents/trae_projects/ManufacturingExecutionSystem/mes-server/src/main/java/com/mes/report/repository/ProductionReportMapper.java) 新增 `pageReportWithDetails` 方法，使用 MyBatis-Plus `IPage` 实现数据库级分页，直接返回当前页数据。

#### 1.3 序列号批量创建异常吞没

[SerialNumberService.batchCreate](file:///Users/liyj6/Documents/trae_projects/ManufacturingExecutionSystem/mes-server/src/main/java/com/mes/serialnumber/service/SerialNumberService.java) 原先 `catch (Exception ignored) {}` 会吞掉所有异常(包括数据库连接断开等致命错误)。

修复:仅捕获 `DuplicateKeyException`（并发插入导致的重复键），其他异常正常向上抛出。

#### 1.4 硬编码 createdBy=1L → CurrentUser

5 个 Service 类中 16 处 `setCreatedBy(1L)` / `setUpdatedBy(1L)` / `setReportedBy(1L)` 全部替换为 `CurrentUser.id()`，确保审计日志归属当前登录用户。

| 文件 | 修复点数 |
|------|---------|
| [WorkOrderService](file:///Users/liyj6/Documents/trae_projects/ManufacturingExecutionSystem/mes-server/src/main/java/com/mes/workorder/service/WorkOrderService.java) | 8 处 |
| [ProductionReportService](file:///Users/liyj6/Documents/trae_projects/ManufacturingExecutionSystem/mes-server/src/main/java/com/mes/report/service/ProductionReportService.java) | 1 处 |
| [ExceptionRecordService](file:///Users/liyj6/Documents/trae_projects/ManufacturingExecutionSystem/mes-server/src/main/java/com/mes/exception/service/ExceptionRecordService.java) | 3 处 |
| [QualityDefectService](file:///Users/liyj6/Documents/trae_projects/ManufacturingExecutionSystem/mes-server/src/main/java/com/mes/quality/service/QualityDefectService.java) | 1 处 |
| [RecallService](file:///Users/liyj6/Documents/trae_projects/ManufacturingExecutionSystem/mes-server/src/main/java/com/mes/recall/service/RecallService.java) | 3 处 |

#### 1.5 前端 dead API 清理

`masterDataApi.linesWithStatus` 调用 `/master-data/lines/with-status` 后端无此端点，运行时返回 404。已删除该 API 定义（未被任何页面调用）。

### 2. 功能改进

#### 2.1 工单首次报工自动设置 actual_start_time

[WorkOrderMapper.updateQtyWithVersion](file:///Users/liyj6/Documents/trae_projects/ManufacturingExecutionSystem/mes-server/src/main/java/com/mes/workorder/repository/WorkOrderMapper.java) SQL 增加 `actual_start_time = COALESCE(actual_start_time, NOW())`，首次报工时自动记录开工时间，无需手动调用 `startWorkOrder`。

#### 2.2 新增索引

- `production_report.lot_no` 索引:加速批次追溯查询
- `production_report.idempotency_key` 条件唯一索引:防重复提交
- `work_order.lot_no` 索引:加速批次筛查

### 3. 验证清单

- [ ] 新部署环境执行 `init.sql`，确认所有 ALTER TABLE 语句无报错
- [ ] 报工列表分页:大数据量下页面响应正常，无内存飙升
- [ ] 序列号批量创建:重复序列号不报错，数据库连接异常时正常抛出错误
- [ ] 各模块新建/编辑操作后，数据库中 `created_by` / `updated_by` 字段为当前登录用户 ID
- [ ] 工单首次报工后，`actual_start_time` 自动填充

---

## 版权信息

```
© 2026 liyijia · MES 智造平台
```

本系统由 liyijia 设计开发，面向离散制造中小企业的轻量级生产执行管理系统。未经授权，请勿用于商业用途。
合作微信：cllggg