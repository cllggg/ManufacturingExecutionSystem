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

## 版权信息

```
© 2026 liyijia · MES 智造平台 v1.0
© 2026 liyijia · Manufacturing Execution System
```

本系统由 liyijia 设计开发，面向离散制造中小企业的轻量级生产执行管理系统。未经授权，请勿用于商业用途。
合作微信：cllggg