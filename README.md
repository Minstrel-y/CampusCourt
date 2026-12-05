# CampusCourt 校园羽毛球馆预约与资源管理系统

CampusCourt 是校园羽毛球馆预约与资源管理课程项目。游客可以查看场地和可预约时段；注册用户可以预约、取消预约、提交特殊申请和故障报告；检查员负责故障核查；管理员负责申请审核、维修确认、场地和账号管理。系统还提供站内通知。

后端使用 Java 17、Spring Boot 4.2.0、Maven、MyBatis-Plus 3.5.18、MySQL 8 和 Sa-Token 1.46.0；前端使用 Vue 3、Vite、JavaScript、Axios、Vue Router、Pinia 和 Element Plus。

## 目录

- `src/backend`：REST API，Controller → Service → Mapper 分层。
- `src/frontend`：Vue 页面，调用真实后端 API。
- `database/schema.sql`：13 表结构；`database/seed.sql`：可重复执行的示例场地、标准时段和开放规则。
- `database/dev_test_accounts.sql`：仅供独立开发库使用的固定测试账号数据。
- `scripts/create-demo-accounts.mjs`：在独立开发库中通过 API 准备演示用户和检查员账号。
- `docs/requirements`：需求与用例规约；`docs/development`：实施与测试记录。
- `docs/api`、`docs/architecture`、`docs/delivery`：接口、设计及交付材料。

## 本地启动

以下命令在项目根目录 `CampusCourt` 开始执行。需要先安装 Java 17、Maven、MySQL 8、Node.js 22 和 npm。分别打开两个终端运行后端与前端。

### 1. 准备数据库

先确认 MySQL 已启动，并使用**独立开发数据库**。`schema.sql` 会创建 `campuscourt` 数据库及 13 张表；`seed.sql` 会添加 10 片示例场地、6 个两小时时段和每周开放规则。脚本只补充缺失的示例记录，不清空已有数据。仅在确认目标数据库后执行，避免影响已有业务数据。

```bash
mysql -u root -p < database/schema.sql
mysql -u root -p < database/seed.sql
```

如果使用其他 MySQL 账号，将 `root` 替换为有建库、建表权限的账号。命令会提示输入密码。

已有 `campuscourt` 库不会因重新运行 `schema.sql` 自动增加新字段。新版后端启动时会使用**自身 JDBC 连接的数据库**检查 `special_application`，只补齐缺少的 6 个可空申请书字段和人数约束；已存在的字段不会重复添加，现有申请记录不会被删除。该 JDBC 账号需要拥有该表的 `ALTER` 权限。后端不会自动建库或创建 13 张业务表。

如需手动迁移，可在确认目标数据库后执行以下脚本；如果已经添加了部分字段，应直接重启新版后端补齐，避免重复执行整段 SQL：

```bash
mysql -h 127.0.0.1 -u 你的MySQL账号 -p campuscourt < database/migrations/20261203_special_application_form.sql
```

新申请必须填写申请人姓名、联系电话、活动名称、参与人数和至少 10 字的申请理由，所属单位可选。管理员在“特殊申请”列表和申请书详情中查看这些材料及申请时段。若仍看到旧的“数据库尚未升级”提示，说明 8080 上仍在运行旧版后端；停止旧进程并重新运行 `mvn spring-boot:run`。重启后若启动失败，检查日志中的 JDBC 数据库和 `ALTER` 权限。后端重启会使内存中的登录令牌失效，刷新前端页面后重新登录。

用户可在“我的预约 → 特殊申请”编辑或取消本人**待审核且未超时**的申请。编辑支持修改申请书和增删时段；取消释放整条申请的占用。已通过的特殊申请会生成正式预约，需要在上方预约列表按预约取消规则处理。新版后端启动时也会把 `special_application` 的状态约束扩展为支持 `CANCELLED`；手工迁移脚本位于 `database/migrations/20261203_application_cancellation.sql`。

### 2. 启动后端

在第一个终端运行，按实际数据库账号修改环境变量：

```bash
cd src/backend
export CAMPUSCOURT_DB_URL='jdbc:mysql://127.0.0.1:3306/campuscourt?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai'
export CAMPUSCOURT_DB_USER='你的MySQL账号'
export CAMPUSCOURT_DB_PASSWORD='你的MySQL密码'
mvn spring-boot:run
```

后端默认监听 `http://localhost:8080`。应用不会自动执行建表脚本，因此需要先完成数据库准备。首次启动若数据库中没有管理员，可在执行 `mvn spring-boot:run` **之前**额外设置 `CAMPUSCOURT_BOOTSTRAP_ADMIN_USERNAME` 和至少 12 位的 `CAMPUSCOURT_BOOTSTRAP_ADMIN_PASSWORD`；创建成功后移除这两个环境变量。公开注册始终创建 USER。

### 3. 启动前端

在项目根目录打开第二个终端运行：

```bash
cd src/frontend
npm ci
npm run dev
```

浏览器打开 **CampusCourt 前端终端实际输出的地址**。如果 5173 已被其他项目占用，Vite 可能使用 5174 等端口；不要直接猜测端口。开发服务器会把 `/api` 请求转发到 `http://localhost:8080`。独立部署时可通过 `VITE_API_BASE_URL` 指定 API 前缀，并配置相应的代理或跨域访问。按 `Ctrl+C` 停止对应服务。

### 演示账号与权限

应用启动**不会自动创建固定密码的测试账号**。公开注册只能得到 USER；当前数据库角色只有 USER、INSPECTOR 和 ADMIN，没有单独的“维修员”角色。INSPECTOR 是场地检查员，负责故障核查并提交管理员审核；维修时间范围、确认和完成由 ADMIN 操作。

INSPECTOR 登录后可在“故障处理”填写自己的故障报告，随后填写现场核查结论并发送管理员审核。管理员可指定时间确认正式维修，或填写处理意见不确认维修。维修限制只覆盖指定时间内重叠的预约时段；其他日期、时段仍可预约。维修未按期完成时，管理员可在“维修记录”延长截止时间并填写原因，系统同步扩大限制范围，处理新增受影响的预约和特殊申请。后端启动时会在实际连接库中补齐 `fault_report` 的 3 个可空审核字段；也可按需手工执行 `database/migrations/20261204_fault_review.sql`，已存在部分字段时应使用自动补齐，避免重复添加。

如课程演示明确需要固定账号 `admin/admin123` 与 `inspector/inspector123`，可在**确认目标是独立开发数据库**后，从项目根目录执行：

```bash
mysql -h 127.0.0.1 -u 你的MySQL账号 -p campuscourt < database/dev_test_accounts.sql
```

该脚本保存 BCrypt 密码哈希，只插入不存在的用户名，不修改同名现有账号。两组短密码仅适合本地测试，不能用于真实部署。正常的首个管理员初始化流程仍要求至少 12 位密码；这份脚本不会降低该校验。
在 IDE 的 SQL 控制台直接运行时，脚本会先执行 `USE campuscourt`；请先确认当前连接的 `campuscourt` 是独立开发库。

在独立开发库中，可以按下面的步骤准备账号：

1. 首次启动后端前，设置 `CAMPUSCOURT_BOOTSTRAP_ADMIN_USERNAME` 和 `CAMPUSCOURT_BOOTSTRAP_ADMIN_PASSWORD`，由后端创建首个 ADMIN。已有管理员时不会再次创建。
2. 用普通注册页面创建 USER；需要检查员时，由 ADMIN 登录后在“账号管理”中把一个 USER 改为 INSPECTOR。普通注册页面不能指定高权限角色。
3. 如需一次准备 `demo_user` 和 `demo_inspector`，在后端启动且管理员可登录后，从项目根目录运行以下命令。密码由你设置，不写入仓库；脚本通过注册接口创建账号，再调用管理员接口授予 INSPECTOR。重复执行时会先用给定密码登录已有演示账号。

```bash
export CAMPUSCOURT_DEMO_ADMIN_USERNAME='首次启动时设置的管理员用户名'
export CAMPUSCOURT_DEMO_ADMIN_PASSWORD='对应的管理员密码'
export CAMPUSCOURT_DEMO_USER_PASSWORD='自设的至少8位密码'
export CAMPUSCOURT_DEMO_INSPECTOR_PASSWORD='自设的至少8位密码'
node scripts/create-demo-accounts.mjs
```

完成后用 `demo_user`、`demo_inspector` 和首次启动时设置的管理员账号分别登录。若前端仍没有场地，先检查后端是否可访问 `http://localhost:8080/api/courts`，再检查当前浏览器打开的是否是 CampusCourt 前端地址。若场地有数据但时段为空，请在当前后端连接的**独立开发数据库**中导入 `seed.sql`。

## 验证

```bash
cd src/backend && mvn test && mvn -DskipTests package
cd ../frontend && npm run build
```

测试结果与限制见 [TEST_REPORT.md](docs/development/TEST_REPORT.md)。目前单元测试已运行；本机 MySQL 无可用账号，数据库并发测试和真实接口联调尚未完成，不能据此宣称最终验收通过。独立测试库准备好后，按 `docs/delivery/ACCEPTANCE.md` 执行。课程报告模板、真实团队证据、头歌托管和演示视频仍须团队完成；AI 参与范围应如实披露。

## 业务说明

普通预约滚动未来 7 天，每人每天最多一个标准 2 小时时段；取消须在开始至少 30 分钟前。特殊申请可包含多个时段，单事务锁定并在 2 小时内待审核。占用以 `court_slot_occupancy` 唯一键为准。检查员核查后等待管理员指定维修时间；系统仅限制或取消与维修时间区间 `[start, end)` 重叠的时段和有效预约。维修完成须管理员确认，提前完成会解除该次时间限制。

紧急故障“检查员直接取消既有预约”的权限与范围仍为用例规约待确认事项；当前实现通知管理员优先处理，不由检查员直接取消预约。
