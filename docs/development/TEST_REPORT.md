# CampusCourt 测试记录

更新日期：2026-11-30。只记录实际执行结果。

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
| B–C | `cd src/backend && mvn -o -q -DskipTests package` | 通过。 |
| 基线前端 | `cd src/frontend && npm run build` | 通过；当前仍为 Vite 初始页面，不能视为业务联调。 |

待验证：独立 MySQL 测试环境中的接口、事务、并发及前后端联调。以上单元测试不能证明实际 MySQL 行锁或 SQL 映射正确性。

说明：`mvn -o clean test` 因离线 Maven 缓存缺少 clean 插件未运行；之前删除的旧 `BackendApplicationTests` 报告文件仍残留在 `target/surefire-reports`。33 项按当前测试源码对应报告统计，不包含该旧报告。
