# CampusCourt 校园羽毛球馆预约与资源管理系统

课程项目，提供游客、普通用户、场地检查员、管理员四种访问身份。后端采用 Java 17 / Spring Boot 4.2.0 / MyBatis-Plus / MySQL 8 / Sa-Token；前端采用 Vue 3 / Vite / Element Plus。

## 目录

- `src/backend`：REST API，Controller → Service → Mapper 分层。
- `src/frontend`：Vue 页面，调用真实后端 API。
- `database/schema.sql`：13 表结构；`database/seed.sql`：可重复执行的示例场地、标准时段和开放规则。
- `docs/requirements`：需求与用例规约；`docs/development`：实施与测试记录。
- `docs/api`、`docs/architecture`、`docs/delivery`：接口、设计及交付材料。

## 本地运行

先准备**独立开发数据库**，核对 SQL 目标后运行 `database/schema.sql` 和 `database/seed.sql`。脚本使用 `CREATE ... IF NOT EXISTS`，不会删表；仍应避免在已有业务库重复导入示例数据。不要对现有业务数据执行重建或清空操作。

后端需要 Java 17、Maven、MySQL 8。在 `src/backend` 运行：

```bash
export CAMPUSCOURT_DB_URL='jdbc:mysql://127.0.0.1:3306/campuscourt?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai'
export CAMPUSCOURT_DB_USER='你的数据库账号'
export CAMPUSCOURT_DB_PASSWORD='你的数据库密码'
mvn spring-boot:run
```

首次部署若数据库中没有管理员，可**仅在首次启动时**额外设置 `CAMPUSCOURT_BOOTSTRAP_ADMIN_USERNAME` 和至少 12 位的 `CAMPUSCOURT_BOOTSTRAP_ADMIN_PASSWORD`。系统只在不存在管理员时新增一条 BCrypt 哈希账号，不输出密码；创建后移除这两个环境变量。公开注册始终创建 USER，管理员可在“账号管理”中授予 INSPECTOR 身份。

前端需要 Node.js 22。在 `src/frontend` 运行 `npm ci`、`npm run dev`，访问 Vite 输出的本地地址。开发服务器将 `/api` 转发至 `localhost:8080`；如需独立部署，设置 `VITE_API_BASE_URL` 指向可访问的后端 API 前缀并配置同源反向代理。

## 验证

```bash
cd src/backend && mvn test && mvn -DskipTests package
cd ../frontend && npm run build
```

测试结果与限制见 [TEST_REPORT.md](docs/development/TEST_REPORT.md)。目前单元测试已运行；本机 MySQL 无可用账号，数据库并发测试和真实接口联调尚未完成，不能据此宣称最终验收通过。独立测试库准备好后，按 `docs/delivery/ACCEPTANCE.md` 执行。课程报告模板、真实团队证据、头歌托管和演示视频仍须团队完成；AI 参与范围应如实披露。

## 业务说明

普通预约滚动未来 7 天，每人每天最多一个标准 2 小时时段；取消须在开始至少 30 分钟前。特殊申请可包含多个时段，单事务锁定并在 2 小时内待审核。占用以 `court_slot_occupancy` 唯一键为准。检查员临时关闭阻止新增预约；正式维修由管理员确认，系统仅取消与维修时间区间 `[start, end)` 重叠的有效预约。维修完成须管理员确认，预计结束时间本身不会恢复场地。

紧急故障“检查员直接取消既有预约”的权限与范围仍为用例规约待确认事项；当前实现仅临时关闭并通知管理员。
