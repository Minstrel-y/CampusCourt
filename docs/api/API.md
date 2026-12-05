# CampusCourt API（当前实现）

默认前缀 `/api`。成功响应：`{"code":200,"message":"success","data":...}`；失败响应使用 400/401/403/404/409/500 HTTP 状态与相同结构。登录返回 `token`，后续请求携带 `satoken: <token>` 请求头。时间采用 `YYYY-MM-DD`、`HH:mm:ss`、`YYYY-MM-DDTHH:mm:ss`。

| 身份 | 方法与路径 | 作用 |
| --- | --- | --- |
| 游客 | POST `/auth/register` | 注册，`{userName,password,phone?}`；仅 USER。 |
| 游客 | POST `/auth/login` | 登录，`{userName,password}`；返回 token 与用户信息。 |
| 已登录 | POST `/auth/logout`；GET `/auth/me` | 登出；当前用户。 |
| 游客 | GET `/courts`；GET `/courts/{id}` | 场地列表与详情；列表可选 `status`。 |
| 游客 | GET `/courts/{id}/slots?date=YYYY-MM-DD` | 今天起未来七天时段状态：AVAILABLE/LOCKED/BOOKED/NOT_OPEN/RESTRICTED/COURT_CLOSED/PAST。 |
| USER | POST `/bookings`；GET `/bookings/mine` | 普通预约 `{courtId,bookingDate,slotId}`；个人记录。 |
| USER | GET `/bookings/{id}` | 仅本人可查看预约详情：场地名称与位置、日期、起止时间、预约类型与状态、创建/取消时间；特殊预约还返回申请号、申请人、联系电话、所属单位、活动名称、参与人数、申请理由及申请提交时间。旧申请的书面字段可能为空。其他用户的预约返回 404。 |
| USER | POST `/bookings/{id}/cancel` | 取消本人且符合时间边界的预约。 |
| USER | POST `/applications`；GET `/applications/mine` | 书面特殊申请 `{applicantName,contactPhone,organization?,activityName,participantCount,applicationReason,items:[{courtId,bookingDate,slotId},...]}`；个人申请。联系电话为 11 位手机号，参与人数 1–100，申请理由 10–1000 字。 |
| USER | PUT `/applications/{id}`；POST `/applications/{id}/cancel` | 本人可在待审核且未超时期间编辑申请书及全部申请时段，或取消整条申请；编辑请求体与提交相同。编辑时增删时段与占用锁在同一事务处理；取消释放全部占用。已审核、已失效或已取消的申请返回 409。 |
| USER/ADMIN | GET `/applications/{id}/items` | 本人或管理员查看申请时段。 |
| ADMIN | GET `/applications/pending`；POST `/applications/{id}/review` | 待审列表含申请人、联系方式、单位、活动、人数及理由；审核 `{approved,reason?}`。拒绝需原因。 |
| 已登录 | GET `/notifications/mine`；POST `/notifications/{id}/read` | 本人消息与已读。 |
| USER/INSPECTOR/ADMIN | POST `/faults` | 故障申报 `{courtId,faultType,description}`；INSPECTOR 可提交自己的报告。保存为待核查并通知检查员，提交本身不关闭场地。 |
| INSPECTOR/ADMIN | GET `/faults`；GET `/faults/{id}/inspections` | 申报与核查记录。 |
| INSPECTOR | POST `/faults/{id}/inspect` | 现场核查 `{result,description}`，result 为 NO_FAULT/GENERAL_FAULT/EMERGENCY_FAULT。确认故障后通知管理员；不全场全天关闭，也不取消已有预约。 |
| ADMIN | POST `/faults/maintenance`；POST `/faults/{id}/reject-maintenance`；POST `/faults/maintenance/{id}/complete` | 确认维修 `{inspectionId,startTime,endTime,description?}`，只限制与 `[startTime,endTime)` 重叠的时段并处理受影响预约；不确认维修 `{reason}` 保存审核意见；完成维修解除该次限制。 |
| ADMIN | PUT `/faults/maintenance/{id}/end-time` | 进行中维修延长截止时间 `{expectedEndTime,newEndTime,reason}`。新截止必须晚于当前截止且在未来；原截止已变化返回 409。单事务更新维修记录、时间限制，并处理新增区间 `[旧截止,新截止)` 重叠的预约与待审核申请。 |
| INSPECTOR/ADMIN | GET `/faults/maintenance` | 维修记录。 |
| ADMIN | GET `/admin/bookings`；POST `/admin/bookings/{id}/cancel` | 全部预约记录；管理员取消有效预约并通知用户。 |
| ADMIN | POST `/admin/courts`；PUT `/admin/courts/{id}` | 新建和修改场地 `{courtName,location,description?}`。 |
| ADMIN | GET/POST `/admin/courts/{id}/rules`；POST `/admin/courts/rules/{id}/deactivate` | 开放规则 `{weekday,startTime,endTime}`；停用。 |
| ADMIN | GET/POST `/admin/courts/{id}/restrictions`；POST `/admin/courts/restrictions/{id}/release` | 时间限制 `{startAt,endAt,reason,restrictionType}`，类型 MANUAL/SPECIAL_DATE；解除。 |
| ADMIN | GET `/admin/users`；POST `/admin/users/{id}/role`；POST `/admin/users/{id}/status` | 用户列表；修改普通用户/检查员身份 `{role}`；启停非管理员账号 `{status}`。 |

服务端从登录态获取用户 ID 和数据库角色，不接受请求体内的身份作为权限依据。关键写入使用事务；重复审核、重复取消和冲突占用返回 409。数据库实测待独立环境。
