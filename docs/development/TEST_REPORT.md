# CampusCourt 测试记录

更新日期：2026-12-04。只记录实际执行结果。

| 阶段 | 命令或检查 | 结果 |
| --- | --- | --- |
| A | `cd src/backend && mvn -o -q -DskipTests compile` | 通过，退出码 0。 |
| A | 需求、代码和 `database/schema.sql` 静态核对 | 已确认 schema 为 13 表；场地占用唯一约束存在。 |
| B | 初次 `mvn -q test` | 原有空 `contextLoads` 因未配置数据源失败，已替换为隔离的认证单元测试。 |
| B | `cd src/backend && mvn -o -q test` | 通过；认证测试 7 项。 |
| C | `cd src/backend && mvn -o -q test` | 通过；日期时段服务测试 2 项。 |
| D | `cd src/backend && mvn -o -q test` | 通过；预约/取消服务测试 5 项。 |
| E | `cd src/backend && mvn -o -q test` | 通过；特殊申请服务测试 4 项；合计测试 18 项。 |
| F | `cd src/backend && mvn -o -q test` | 通过；故障/维修服务测试 4 项。 |
| G | `cd src/backend && mvn -o -q test` | 通过；通知 2 项、开放管理 2 项、账号管理 2 项、管理员取消预约 1 项；累计 29 项。 |
| H | `cd src/frontend && npm run build` | 通过；包含业务页面。构建提示单个 JS 包超过 500 kB，后续可按路由拆包。 |
| H | `cd src/backend && mvn -o -q -DskipTests package` | 通过。 |
| I | `mysql -h 127.0.0.1 -P 3306 ...` 只读探测 | 本机 MySQL 返回 1045：无密码无法登录；未读写业务库。 |
| I | `cd src/backend && mvn -o -q test` | 通过；新增认证 HTTP/DTO 校验 3 项和 Sa-Token 数据库角色提供器 1 项，当前测试源码共 33 项。 |
| I | `git diff --check` | 通过，无补丁空白错误。 |
| J | 用临时 `pypdf` 读取教师原始 PDF 全 5 页 | 成功；核对报告命名、视频、托管与诚信条款。未改原文件。 |
| J | README 启动命令与 `schema.sql`、`seed.sql`、`application.properties`、`vite.config.js` 静态核对；`git diff --check` | 命令与配置一致，补丁空白检查通过。未实际执行数据库初始化或启动前后端。 |
| H–J | `cd src/frontend && npm run build`；`node --check scripts/create-demo-accounts.mjs`；`cd src/backend && mvn -q test`；`git diff --check` | 全部退出码 0。前端构建仍提示单个 JS 包超过 500 kB。演示数据 SQL 和账号脚本未连接数据库执行。 |
| H–J | 本机只读探测后端场地与时段接口、前端 5173/5174 代理和 MySQL CLI | 后端 `/api/courts` 返回 200、4 片场地；`/api/courts/1/slots?date=2026-12-04` 返回 200、空数组；5173 属于其他项目，其场地接口返回 404；CampusCourt 前端 5174 代理返回 200、4 片场地。MySQL CLI 无密码连接返回 1045，未修改数据库。 |
| J | 测试账号哈希校验；当前服务管理员登录；MySQL 本地 root 只读连接 | Spring Security `BCryptPasswordEncoder.matches` 对 `admin123` 和 `inspector123` 的脚本哈希均返回 true；当前服务 `admin/admin123` 登录返回 401；root 无密码连接返回 1045。未向数据库写入测试账号。 |
| J | 用户提供的 IDE 执行日志 | 原脚本因连接未选默认数据库，3 条依赖 `sys_user` 的语句报 `3D000/1046 No database selected`。已在脚本首行操作处补充 `USE campuscourt`；尚未收到重跑结果。 |
| E | `cd src/backend && mvn -q -Dtest=ApplicationServiceImplTest test`；`cd src/backend && mvn -q test`；`cd src/frontend && npm run build` | 均通过，退出码 0。新增测试核对申请书字段持久化、联系信息与理由校验；前端构建仍提示单包超过 500 kB。数据库迁移和真实接口尚未执行。 |
| E | 用户提供的 2026-12-03 后端异常栈与迁移脚本静态核对 | `GET /applications/mine` 因当前表缺少 `applicant_name` 报 SQL 1054，确认数据库尚未升级；脚本字段与实体一致，并补充 6 列核验查询。当前无 MySQL CLI 凭据，尚未执行迁移或验证接口恢复。 |
| E–H | `cd src/backend && mvn -q -Dtest=ApplicationServiceImplTest test`、`mvn -q test`、`mvn -q -DskipTests package`；`cd src/frontend && npm run build`；`git diff --check` | 均通过。新增 2 项回归测试，确认个人/待审列表走兼容旧库的 Mapper；页面改为分别处理两类加载结果。运行中 8080 未重启，真实接口恢复尚未验证。 |
| E | `cd src/backend && mvn -q -Dtest=ApplicationServiceImplTest test`、`mvn -q test`、`mvn -q -DskipTests package` | 均通过。新增缺少 6 个申请书列时返回 503、写入前终止的测试。未取得当前后端的数据库登录凭据或本次 500 异常栈，无法验证迁移及真实申请提交。 |
| E–H | 用户提供的 2026-12-03 日志；`lsof -nP -iTCP:8080 -sTCP:LISTEN` | 日志分别为旧令牌失效和申请字段缺失 503；8080 仍由日志中的 Java 进程占用，尚未加载本次代码。未读取或修改现有业务数据。 |
| E–H | `cd src/backend && mvn -q test`、`mvn -q -DskipTests package`；`cd src/frontend && npm run build`；`git diff --check` | 全部通过；后端 41 项测试成功。自动迁移测试覆盖旧表全部缺列、部分缺列、已完整三种 SQL 计划；前端构建仍有单包超过 500 kB 提示。因缺少当前 JDBC 凭据，未验证真实 MySQL 迁移、登录及书面申请提交。 |
| E | `cd src/backend && mvn -q -Dtest=WrittenApplicationSchemaMigratorTest,ApplicationServiceImplTest test` | 补充启动数据库名日志后，相关 12 项测试通过。 |
| E–H | `cd src/backend && mvn -q test`、`mvn -q -DskipTests package`；`cd src/frontend && npm run build`；`git diff --check` | 均通过，退出码 0；当前后端测试 46 项，其中申请服务 14 项。新增测试覆盖本人取消并释放占用、越权拒绝、重复取消、编辑替换时段、审核快照冲突。未连接真实 MySQL，不能据此宣称数据库迁移或并发联调通过。 |
| D–H | `cd src/backend && mvn -q test`、`mvn -q -DskipTests package`；`cd src/frontend && npm run build`；`git diff --check` | 均通过；当前后端 48 项测试，其中预约服务 7 项。新增测试确认详情按当前用户查询、其他用户记录返回 404。详情 SQL 与真实 MySQL 页面尚未联调。 |
| D–H | `cd src/backend && mvn -q test`、`mvn -q -DskipTests package`；`cd src/frontend && npm run build`；`git diff --check` | 均通过；详情接口新增书面申请字段映射，页面展示人数及原申请信息。无真实 MySQL 凭据，未执行线上/本机数据库查询与页面联调。 |
| F–H | `cd src/backend && mvn -q -Dtest=FaultServiceImplTest,FaultReviewSchemaMigratorTest test`；`mvn -q test`；`mvn -q -DskipTests package`；`cd src/frontend && npm run build`；`git diff --check` | 均通过；当前后端 54 项测试，其中故障服务 8 项、审核字段迁移计划 2 项。覆盖检查员自报、已有临时关闭不重复关闭、管理员不确认及多报告保留关闭状态。未连接实际 MySQL，不能确认迁移和并发锁行为。 |
| F–H | `cd src/backend && mvn -q -Dtest=FaultServiceImplTest,BookingServiceImplTest,ApplicationServiceImplTest test`；`mvn -q test`；`mvn -q -DskipTests package`；`cd src/frontend && npm run build`；`git diff --check` | 均通过。已改为核查不全局关闭、确认维修只写指定时间限制、完成只释放本次限制；预约与特殊申请依时段可用性及 `[start,end)` 重叠判断。无真实 MySQL 凭据，未实测跨日期/边界 SQL 和历史场地状态。 |
| F–H | `cd src/backend && mvn -q -Dtest=FaultServiceImplTest test`；`mvn -q test`；`mvn -q -DskipTests package`；`cd src/frontend && npm run build`；`git diff --check` | 均通过；当前后端 57 项测试。新增测试覆盖维修延期只查询新增区间、取消新受影响预约、使待审申请失效、旧截止冲突、已完成及缩短时间拒绝。未在实际 MySQL 验证两表更新的事务回滚与并发。 |
| B–C | `cd src/backend && mvn -o -q -DskipTests package` | 通过。 |
| 基线前端 | `cd src/frontend && npm run build` | 通过；当前仍为 Vite 初始页面，不能视为业务联调。 |

待验证：独立 MySQL 测试环境中的接口、事务、并发及前后端联调。以上单元测试不能证明实际 MySQL 行锁或 SQL 映射正确性。

说明：`mvn -o clean test` 因离线 Maven 缓存缺少 clean 插件未运行；之前删除的旧 `BackendApplicationTests` 报告文件仍残留在 `target/surefire-reports`。当前测试源码包含 57 个 `@Test`，不包含该旧报告。
