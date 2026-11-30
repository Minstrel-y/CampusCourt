# 架构与业务模型

```mermaid
flowchart LR
  V[Vue 3 页面] --> A[Axios /api]
  A --> C[Controller：DTO 校验、Result]
  C --> S[Service：权限、事务、状态机]
  S --> M[Mapper：条件更新、行锁]
  M --> DB[(MySQL 8：13 表)]
```

```mermaid
flowchart TD
  G[游客] --> Q[查询场地与开放时段]
  U[USER] --> B[普通预约与取消]
  U --> SP[特殊申请]
  U --> F[故障申报]
  I[INSPECTOR] --> X[现场核查与临时关闭]
  A[ADMIN] --> R[特殊申请审核]
  A --> M[正式维修与确认完成]
  A --> O[场地、开放规则、账号管理]
```

```mermaid
sequenceDiagram
  actor 用户
  participant Service as BookingService
  participant DB as MySQL
  用户->>Service: 普通预约(场地、日期、时段)
  Service->>DB: 锁定用户行、场地行
  Service->>DB: 校验每日上限、开放规则和限制
  Service->>DB: 写 booking + 唯一 court_slot_occupancy
  DB-->>Service: 成功或冲突
  Service-->>用户: 确认预约或 409
```

```mermaid
sequenceDiagram
  actor 管理员
  participant Service as FaultService
  participant DB as MySQL
  管理员->>Service: 确认维修 [start,end)
  Service->>DB: 锁场地，写维修记录和时段限制
  Service->>DB: 仅查 start_of_booking < end 且 end_of_booking > start
  Service->>DB: 取消重叠预约、释放占用、使受影响申请失效
  Service->>DB: 写站内通知，提交事务
  DB-->>Service: 原子完成
```

13 表清单及外键以 `database/schema.sql` 为准。场地整体状态与时段占用分离；`court_slot_occupancy` 对 `(court_id, booking_date, slot_id)` 有唯一约束。开放判断同时检查场地状态、每周规则、时段限制和占用状态。维修重叠使用左闭右开区间。
