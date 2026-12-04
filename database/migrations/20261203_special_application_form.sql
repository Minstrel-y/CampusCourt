-- 仅为已有库补充书面申请字段；不删除或改写现有申请、预约和占用记录。
-- 执行前确认目标为 CampusCourt 的独立开发库；本脚本只需执行一次。
USE campuscourt;

ALTER TABLE special_application
  ADD COLUMN applicant_name VARCHAR(50) NULL COMMENT '申请人姓名（旧数据允许为空）' AFTER user_id,
  ADD COLUMN contact_phone VARCHAR(20) NULL COMMENT '申请联系电话（旧数据允许为空）' AFTER applicant_name,
  ADD COLUMN organization VARCHAR(100) NULL COMMENT '所属单位' AFTER contact_phone,
  ADD COLUMN activity_name VARCHAR(100) NULL COMMENT '活动名称' AFTER organization,
  ADD COLUMN participant_count INT NULL COMMENT '参与人数' AFTER activity_name,
  ADD COLUMN application_reason VARCHAR(1000) NULL COMMENT '书面申请理由' AFTER participant_count,
  ADD CONSTRAINT chk_application_participant_count
    CHECK (participant_count IS NULL OR participant_count BETWEEN 1 AND 100);

-- 应返回 6 行，确认新版后端需要的申请书字段均已存在。
SELECT COLUMN_NAME FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME = 'special_application'
  AND COLUMN_NAME IN ('applicant_name', 'contact_phone', 'organization',
                      'activity_name', 'participant_count', 'application_reason')
ORDER BY ORDINAL_POSITION;
