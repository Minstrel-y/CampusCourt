CREATE DATABASE IF NOT EXISTS campuscourt
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE campuscourt;

CREATE TABLE IF NOT EXISTS sys_user (
  user_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  user_name VARCHAR(50) NOT NULL COMMENT '登录用户名',
  password_hash VARCHAR(255) NOT NULL COMMENT '密码哈希（禁止明文）',
  phone VARCHAR(20) NULL COMMENT '联系电话',
  role VARCHAR(20) NOT NULL DEFAULT 'USER' COMMENT 'USER/INSPECTOR/ADMIN',
  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/DISABLED',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id),
  CONSTRAINT uk_sys_user_name UNIQUE (user_name),
  CONSTRAINT chk_sys_user_role CHECK (role IN ('USER','INSPECTOR','ADMIN')),
  CONSTRAINT chk_sys_user_status CHECK (status IN ('ACTIVE','DISABLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户';

CREATE TABLE IF NOT EXISTS court (
  court_id BIGINT NOT NULL AUTO_INCREMENT,
  court_name VARCHAR(20) NOT NULL,
  location VARCHAR(20) NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'NORMAL' COMMENT 'NORMAL/TEMP_CLOSED/MAINTENANCE/DISABLED',
  description VARCHAR(255) NULL,
  PRIMARY KEY (court_id),
  CONSTRAINT chk_court_status CHECK (status IN ('NORMAL','TEMP_CLOSED','MAINTENANCE','DISABLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='羽毛球场地';

CREATE TABLE IF NOT EXISTS slot (
  slot_id BIGINT NOT NULL AUTO_INCREMENT,
  start_time TIME NOT NULL,
  end_time TIME NOT NULL,
  PRIMARY KEY (slot_id),
  CONSTRAINT uk_slot_window UNIQUE (start_time, end_time),
  CONSTRAINT chk_slot_window CHECK (start_time < end_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='标准预约时段';

CREATE TABLE IF NOT EXISTS court_opening_rule (
  rule_id BIGINT NOT NULL AUTO_INCREMENT,
  court_id BIGINT NOT NULL,
  weekday TINYINT NOT NULL COMMENT '1=周一，7=周日',
  start_time TIME NOT NULL,
  end_time TIME NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/INACTIVE',
  PRIMARY KEY (rule_id),
  KEY idx_opening_court_weekday (court_id, weekday),
  CONSTRAINT fk_opening_court FOREIGN KEY (court_id) REFERENCES court(court_id),
  CONSTRAINT chk_opening_weekday CHECK (weekday BETWEEN 1 AND 7),
  CONSTRAINT chk_opening_window CHECK (start_time < end_time),
  CONSTRAINT chk_opening_status CHECK (status IN ('ACTIVE','INACTIVE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='每周开放规则';

CREATE TABLE IF NOT EXISTS special_application (
  application_id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  applicant_name VARCHAR(50) NULL COMMENT '申请人姓名（旧数据允许为空）',
  contact_phone VARCHAR(20) NULL COMMENT '申请联系电话（旧数据允许为空）',
  organization VARCHAR(100) NULL COMMENT '所属单位',
  activity_name VARCHAR(100) NULL COMMENT '活动名称',
  participant_count INT NULL COMMENT '参与人数',
  application_reason VARCHAR(1000) NULL COMMENT '书面申请理由',
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED/EXPIRED/INVALIDATED/CANCELLED',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  expires_at DATETIME NOT NULL,
  reviewed_by BIGINT NULL COMMENT '审核管理员',
  reviewed_at DATETIME NULL,
  reject_reason VARCHAR(255) NULL,
  PRIMARY KEY (application_id),
  KEY idx_application_user_time (user_id, created_at),
  KEY idx_application_status_expire (status, expires_at),
  KEY idx_application_reviewer (reviewed_by),
  CONSTRAINT fk_application_user FOREIGN KEY (user_id) REFERENCES sys_user(user_id),
  CONSTRAINT fk_application_reviewer FOREIGN KEY (reviewed_by) REFERENCES sys_user(user_id),
  CONSTRAINT chk_application_status CHECK (status IN ('PENDING','APPROVED','REJECTED','EXPIRED','INVALIDATED','CANCELLED')),
  CONSTRAINT chk_application_participant_count CHECK (participant_count IS NULL OR participant_count BETWEEN 1 AND 100),
  CONSTRAINT chk_application_expiry CHECK (expires_at > created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='特殊预约申请';

CREATE TABLE IF NOT EXISTS special_application_item (
  item_id BIGINT NOT NULL AUTO_INCREMENT,
  application_id BIGINT NOT NULL,
  court_id BIGINT NOT NULL,
  booking_date DATE NOT NULL,
  slot_id BIGINT NOT NULL,
  PRIMARY KEY (item_id),
  CONSTRAINT uk_application_item UNIQUE (application_id, court_id, booking_date, slot_id),
  KEY idx_application_item_court_date (court_id, booking_date, slot_id),
  KEY idx_application_item_slot (slot_id),
  CONSTRAINT fk_application_item_application FOREIGN KEY (application_id) REFERENCES special_application(application_id),
  CONSTRAINT fk_application_item_court FOREIGN KEY (court_id) REFERENCES court(court_id),
  CONSTRAINT fk_application_item_slot FOREIGN KEY (slot_id) REFERENCES slot(slot_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='特殊申请时段明细';

CREATE TABLE IF NOT EXISTS booking (
  booking_id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  court_id BIGINT NOT NULL,
  booking_date DATE NOT NULL,
  slot_id BIGINT NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'CONFIRMED' COMMENT 'CONFIRMED/CANCELLED/COMPLETED',
  booking_type VARCHAR(20) NOT NULL DEFAULT 'NORMAL' COMMENT 'NORMAL/SPECIAL',
  application_id BIGINT NULL COMMENT '特殊申请来源，普通预约为空',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  cancelled_at DATETIME NULL,
  PRIMARY KEY (booking_id),
  KEY idx_booking_user_date (user_id, booking_date),
  KEY idx_booking_court_date_slot (court_id, booking_date, slot_id),
  KEY idx_booking_application (application_id),
  KEY idx_booking_slot (slot_id),
  CONSTRAINT fk_booking_user FOREIGN KEY (user_id) REFERENCES sys_user(user_id),
  CONSTRAINT fk_booking_court FOREIGN KEY (court_id) REFERENCES court(court_id),
  CONSTRAINT fk_booking_slot FOREIGN KEY (slot_id) REFERENCES slot(slot_id),
  CONSTRAINT fk_booking_application FOREIGN KEY (application_id) REFERENCES special_application(application_id),
  CONSTRAINT chk_booking_status CHECK (status IN ('CONFIRMED','CANCELLED','COMPLETED')),
  CONSTRAINT chk_booking_type CHECK (booking_type IN ('NORMAL','SPECIAL')),
  CONSTRAINT chk_booking_application_type CHECK (
    (booking_type = 'NORMAL' AND application_id IS NULL)
    OR (booking_type = 'SPECIAL' AND application_id IS NOT NULL)
  )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预约订单及历史';

CREATE TABLE IF NOT EXISTS court_slot_occupancy (
  occupancy_id BIGINT NOT NULL AUTO_INCREMENT,
  court_id BIGINT NOT NULL,
  booking_date DATE NOT NULL,
  slot_id BIGINT NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
  application_id BIGINT NULL,
  booking_id BIGINT NULL,
  PRIMARY KEY (occupancy_id),
  CONSTRAINT uk_occupancy_court_date_slot UNIQUE (court_id, booking_date, slot_id),
  KEY idx_occupancy_slot (slot_id),
  KEY idx_occupancy_application (application_id),
  KEY idx_occupancy_booking (booking_id),
  CONSTRAINT fk_occupancy_court FOREIGN KEY (court_id) REFERENCES court(court_id),
  CONSTRAINT fk_occupancy_slot FOREIGN KEY (slot_id) REFERENCES slot(slot_id),
  CONSTRAINT fk_occupancy_application FOREIGN KEY (application_id) REFERENCES special_application(application_id),
  CONSTRAINT fk_occupancy_booking FOREIGN KEY (booking_id) REFERENCES booking(booking_id),
  CONSTRAINT chk_occupancy_status CHECK (status IN ('AVAILABLE','LOCKED','BOOKED')),
  CONSTRAINT chk_occupancy_links CHECK (
    (status = 'AVAILABLE' AND application_id IS NULL AND booking_id IS NULL)
    OR (status = 'LOCKED' AND application_id IS NOT NULL AND booking_id IS NULL)
    OR (status = 'BOOKED' AND booking_id IS NOT NULL)
  )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='场地时段占用';

CREATE TABLE IF NOT EXISTS notification (
  notification_id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  title VARCHAR(20) NOT NULL,
  content TEXT NOT NULL,
  is_read BOOLEAN NOT NULL DEFAULT FALSE,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (notification_id),
  KEY idx_notification_user_time (user_id, created_at),
  CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES sys_user(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站内通知';

CREATE TABLE IF NOT EXISTS fault_report (
  report_id BIGINT NOT NULL AUTO_INCREMENT,
  reporter_id BIGINT NOT NULL,
  court_id BIGINT NOT NULL,
  fault_type VARCHAR(30) NOT NULL,
  description TEXT NOT NULL,
  status VARCHAR(30) NOT NULL DEFAULT 'PENDING_INSPECTION',
  admin_reason VARCHAR(255) NULL COMMENT '管理员不确认维修时的处理意见',
  reviewed_by BIGINT NULL COMMENT '审核管理员',
  reviewed_at DATETIME NULL COMMENT '管理员审核时间',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (report_id),
  KEY idx_fault_court_status (court_id, status),
  KEY idx_fault_reporter (reporter_id),
  CONSTRAINT fk_fault_reporter FOREIGN KEY (reporter_id) REFERENCES sys_user(user_id),
  CONSTRAINT fk_fault_court FOREIGN KEY (court_id) REFERENCES court(court_id),
  CONSTRAINT chk_fault_status CHECK (status IN ('PENDING_INSPECTION','PENDING_ADMIN','CLOSED','MAINTENANCE','RESOLVED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='场地故障申报';

CREATE TABLE IF NOT EXISTS inspection_record (
  inspection_id BIGINT NOT NULL AUTO_INCREMENT,
  report_id BIGINT NOT NULL,
  inspector_id BIGINT NOT NULL,
  result VARCHAR(30) NOT NULL COMMENT 'NO_FAULT/GENERAL_FAULT/EMERGENCY_FAULT',
  severity VARCHAR(20) NOT NULL COMMENT 'NONE/GENERAL/EMERGENCY',
  description TEXT NULL,
  inspected_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (inspection_id),
  KEY idx_inspection_report (report_id),
  KEY idx_inspection_inspector (inspector_id),
  CONSTRAINT fk_inspection_report FOREIGN KEY (report_id) REFERENCES fault_report(report_id),
  CONSTRAINT fk_inspection_inspector FOREIGN KEY (inspector_id) REFERENCES sys_user(user_id),
  CONSTRAINT chk_inspection_result CHECK (result IN ('NO_FAULT','GENERAL_FAULT','EMERGENCY_FAULT')),
  CONSTRAINT chk_inspection_severity CHECK (severity IN ('NONE','GENERAL','EMERGENCY'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='故障现场核查';

CREATE TABLE IF NOT EXISTS maintenance_record (
  maintenance_id BIGINT NOT NULL AUTO_INCREMENT,
  inspection_id BIGINT NOT NULL,
  court_id BIGINT NOT NULL,
  admin_id BIGINT NOT NULL,
  description TEXT NULL,
  start_time DATETIME NOT NULL,
  end_time DATETIME NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
  completed_at DATETIME NULL,
  PRIMARY KEY (maintenance_id),
  KEY idx_maintenance_court_window (court_id, start_time, end_time),
  KEY idx_maintenance_inspection (inspection_id),
  KEY idx_maintenance_admin (admin_id),
  CONSTRAINT fk_maintenance_inspection FOREIGN KEY (inspection_id) REFERENCES inspection_record(inspection_id),
  CONSTRAINT fk_maintenance_court FOREIGN KEY (court_id) REFERENCES court(court_id),
  CONSTRAINT fk_maintenance_admin FOREIGN KEY (admin_id) REFERENCES sys_user(user_id),
  CONSTRAINT chk_maintenance_window CHECK (start_time < end_time),
  CONSTRAINT chk_maintenance_status CHECK (status IN ('SCHEDULED','IN_PROGRESS','COMPLETED','CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='维修安排和完成记录';

CREATE TABLE IF NOT EXISTS court_slot_restriction (
  restriction_id BIGINT NOT NULL AUTO_INCREMENT,
  court_id BIGINT NOT NULL,
  maintenance_id BIGINT NULL,
  start_at DATETIME NOT NULL,
  end_at DATETIME NOT NULL,
  reason VARCHAR(255) NOT NULL,
  restriction_type VARCHAR(20) NOT NULL COMMENT 'MAINTENANCE/MANUAL/SPECIAL_DATE',
  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/RELEASED',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (restriction_id),
  KEY idx_restriction_court_range (court_id, status, start_at, end_at),
  KEY idx_restriction_maintenance (maintenance_id),
  CONSTRAINT fk_restriction_court FOREIGN KEY (court_id) REFERENCES court(court_id),
  CONSTRAINT fk_restriction_maintenance FOREIGN KEY (maintenance_id) REFERENCES maintenance_record(maintenance_id),
  CONSTRAINT chk_restriction_window CHECK (start_at < end_at),
  CONSTRAINT chk_restriction_type CHECK (restriction_type IN ('MAINTENANCE','MANUAL','SPECIAL_DATE')),
  CONSTRAINT chk_restriction_status CHECK (status IN ('ACTIVE','RELEASED')),
  CONSTRAINT chk_restriction_maintenance_link CHECK (
    (restriction_type = 'MAINTENANCE' AND maintenance_id IS NOT NULL)
    OR (restriction_type <> 'MAINTENANCE' AND maintenance_id IS NULL)
  )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='特定时段预约限制';
