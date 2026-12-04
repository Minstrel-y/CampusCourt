-- 仅用于已确认的独立开发数据库。下方会选择 campuscourt；不要导入生产或已有业务库。
-- 不覆盖同名账号。若 admin 或 inspector 已存在，先核对其角色和密码，再决定如何处理。
-- 明文测试凭据：admin/admin123、inspector/inspector123。数据库仅保存 BCrypt 哈希。

USE campuscourt;

START TRANSACTION;

INSERT INTO sys_user (user_name, password_hash, role, status)
SELECT 'admin', '$2y$10$H3NYiZSt0BvggPyQ3tYv9uUmlg63AagjeHJYiIHVguwR71PiU3XCe', 'ADMIN', 'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM sys_user WHERE user_name = 'admin');

INSERT INTO sys_user (user_name, password_hash, role, status)
SELECT 'inspector', '$2y$10$vvVbELSspvrtjxSy7crmxOrL.TjP8cmT5XU/YyetyGIYQZJpdz9je', 'INSPECTOR', 'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM sys_user WHERE user_name = 'inspector');

COMMIT;

SELECT user_name, role, status FROM sys_user
WHERE user_name IN ('admin', 'inspector') ORDER BY user_name;
