-- 仅在需要手工升级现有库时使用；新版后端启动时会按缺失字段自动补齐。
-- 执行前确认当前连接为目标 CampusCourt 数据库。本脚本仅新增可空字段。
USE campuscourt;

ALTER TABLE fault_report
  ADD COLUMN admin_reason VARCHAR(255) NULL COMMENT '管理员处理意见',
  ADD COLUMN reviewed_by BIGINT NULL COMMENT '审核管理员',
  ADD COLUMN reviewed_at DATETIME NULL COMMENT '管理员审核时间';
