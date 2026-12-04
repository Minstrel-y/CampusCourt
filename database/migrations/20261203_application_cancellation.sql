-- 仅在需要手工迁移、且当前约束尚不接受 CANCELLED 时执行一次。
-- 新版后端启动时也会在其实际连接的数据库中自动补齐此约束。
USE campuscourt;

ALTER TABLE special_application
  DROP CHECK chk_application_status,
  ADD CONSTRAINT chk_application_status
    CHECK (status IN ('PENDING','APPROVED','REJECTED','EXPIRED','INVALIDATED','CANCELLED'));
