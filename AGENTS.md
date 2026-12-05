# CampusCourt 开发规则

- 沿用现有目录和版本：后端 Java 17、Spring Boot 4.2.0、Maven、MyBatis-Plus 3.5.18、MySQL 8、Sa-Token 1.46.0、Validation、Lombok；前端 Vue 3、Vite、JavaScript、Axios、Vue Router、Pinia、Element Plus。
- 数据库以 `database/schema.sql` 为准，共 13 表：`sys_user`、`court`、`slot`、`court_opening_rule`、`booking`、`court_slot_occupancy`、`special_application`、`special_application_item`、`notification`、`fault_report`、`inspection_record`、`maintenance_record`、`court_slot_restriction`。占用以 `court_slot_occupancy` 为权威。
- 访问身份为游客（未登录）、USER、INSPECTOR、ADMIN；游客不是数据库角色。服务端必须校验身份、角色和数据归属。
- 需求冲突时依次依据：仓库最新需求与用例规约、最终 ER 图及实际数据库约束、早期手册。特别遵守 `docs/requirements/require.md` 与 `docs/requirements/01-requires.md` 的最新业务规则；旧版六表和角色方案不可覆盖当前设计。
- 不得重建项目、删除或覆盖现有业务数据、执行破坏性数据库迁移、修改已有 Git 历史；不得覆盖用户未提交修改或擅自推送远程。
- 后端保持 Controller → Service → Mapper → MySQL 分层，请求使用 DTO 校验、响应使用 VO 和统一 Result；禁止泄露密码哈希或信任前端传入的身份。
- 预约、取消、特殊申请审核、故障与维修写操作必须明确事务边界；并发安全以数据库约束、条件更新或行锁保证，重复操作须有明确状态处理。维修重叠按左闭右开区间判断。
- 最新业务规则：维修仅限制管理员指定时间内与维修区间重叠的时段；其他时段和日期仍可预约。检查员核查不触发全场全天关闭。
- 维修未完成时，管理员仅可延长进行中维修的结束时间；延期要在同一事务内同步限制区间，并处理新增重叠的预约和待审核申请。
- 修改业务代码后必须编译并运行相关测试；测试数据须隔离，不得影响现有业务数据。报告只记录真实结果和未解决阻塞。
- 遵守教师原始文件的学术诚信要求：AI 辅助范围如实披露，核心业务逻辑须团队自主设计与实现，团队贡献和证据不得代填或虚构。
- 每完成一个阶段，更新 `docs/development/IMPLEMENTATION_PLAN.md` 和 `docs/development/TEST_REPORT.md`，说明完成内容、验证结果与下一步。
