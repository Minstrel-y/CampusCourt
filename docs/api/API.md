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
| USER | POST `/bookings/{id}/cancel` | 取消本人且符合时间边界的预约。 |
| USER | POST `/applications`；GET `/applications/mine` | 特殊申请 `{items:[{courtId,bookingDate,slotId},...]}`；个人申请。 |
| USER/ADMIN | GET `/applications/{id}/items` | 本人或管理员查看申请时段。 |
| ADMIN | GET `/applications/pending`；POST `/applications/{id}/review` | 待审列表；审核 `{approved,reason?}`。拒绝需原因。 |
| 已登录 | GET `/notifications/mine`；POST `/notifications/{id}/read` | 本人消息与已读。 |
| 已登录 | POST `/faults` | 故障申报 `{courtId,faultType,description}`。 |
| INSPECTOR/ADMIN | GET `/faults`；GET `/faults/{id}/inspections` | 申报与核查记录。 |
| INSPECTOR | POST `/faults/{id}/inspect` | 核查 `{result,description?}`，result 为 NO_FAULT/GENERAL_FAULT/EMERGENCY_FAULT。 |
| ADMIN | POST `/faults/maintenance`；POST `/faults/maintenance/{id}/complete` | 维修确认 `{inspectionId,startTime,endTime,description?}`；确认完成恢复开放。 |
| INSPECTOR/ADMIN | GET `/faults/maintenance` | 维修记录。 |
| ADMIN | GET `/admin/bookings`；POST `/admin/bookings/{id}/cancel` | 全部预约记录；管理员取消有效预约并通知用户。 |
| ADMIN | POST `/admin/courts`；PUT `/admin/courts/{id}` | 新建和修改场地 `{courtName,location,description?}`。 |
| ADMIN | GET/POST `/admin/courts/{id}/rules`；POST `/admin/courts/rules/{id}/deactivate` | 开放规则 `{weekday,startTime,endTime}`；停用。 |
| ADMIN | GET/POST `/admin/courts/{id}/restrictions`；POST `/admin/courts/restrictions/{id}/release` | 时间限制 `{startAt,endAt,reason,restrictionType}`，类型 MANUAL/SPECIAL_DATE；解除。 |
| ADMIN | GET `/admin/users`；POST `/admin/users/{id}/role`；POST `/admin/users/{id}/status` | 用户列表；修改普通用户/检查员身份 `{role}`；启停非管理员账号 `{status}`。 |

服务端从登录态获取用户 ID 和数据库角色，不接受请求体内的身份作为权限依据。关键写入使用事务；重复审核、重复取消和冲突占用返回 409。数据库实测待独立环境。
