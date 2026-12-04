USE campuscourt;

INSERT INTO court (court_name, location, status, description)
SELECT '1号羽毛球场', '体育馆一楼', 'NORMAL', '标准室内羽毛球场'
WHERE NOT EXISTS (SELECT 1 FROM court WHERE court_name = '1号羽毛球场');
INSERT INTO court (court_name, location, status, description)
SELECT '2号羽毛球场', '体育馆一楼', 'NORMAL', '标准室内羽毛球场'
WHERE NOT EXISTS (SELECT 1 FROM court WHERE court_name = '2号羽毛球场');
INSERT INTO court (court_name, location, status, description)
SELECT '3号羽毛球场', '体育馆二楼', 'NORMAL', '标准室内羽毛球场'
WHERE NOT EXISTS (SELECT 1 FROM court WHERE court_name = '3号羽毛球场');
INSERT INTO court (court_name, location, status, description)
SELECT '4号羽毛球场', '体育馆二楼', 'TEMP_CLOSED', '设施检查中，暂停预约'
WHERE NOT EXISTS (SELECT 1 FROM court WHERE court_name = '4号羽毛球场');
INSERT INTO court (court_name, location, status, description)
SELECT '5号羽毛球场', '体育馆二楼', 'NORMAL', '标准室内羽毛球场'
WHERE NOT EXISTS (SELECT 1 FROM court WHERE court_name = '5号羽毛球场');
INSERT INTO court (court_name, location, status, description)
SELECT '6号羽毛球场', '体育馆三楼', 'NORMAL', '标准室内羽毛球场'
WHERE NOT EXISTS (SELECT 1 FROM court WHERE court_name = '6号羽毛球场');
INSERT INTO court (court_name, location, status, description)
SELECT '7号羽毛球场', '体育馆三楼', 'NORMAL', '标准室内羽毛球场'
WHERE NOT EXISTS (SELECT 1 FROM court WHERE court_name = '7号羽毛球场');
INSERT INTO court (court_name, location, status, description)
SELECT '8号羽毛球场', '体育馆三楼', 'NORMAL', '训练用室内羽毛球场'
WHERE NOT EXISTS (SELECT 1 FROM court WHERE court_name = '8号羽毛球场');
INSERT INTO court (court_name, location, status, description)
SELECT '9号羽毛球场', '体育馆四楼', 'NORMAL', '标准室内羽毛球场'
WHERE NOT EXISTS (SELECT 1 FROM court WHERE court_name = '9号羽毛球场');
INSERT INTO court (court_name, location, status, description)
SELECT '10号羽毛球场', '体育馆四楼', 'NORMAL', '训练用室内羽毛球场'
WHERE NOT EXISTS (SELECT 1 FROM court WHERE court_name = '10号羽毛球场');

INSERT IGNORE INTO slot (start_time, end_time) VALUES
  ('08:00:00', '10:00:00'), ('10:00:00', '12:00:00'),
  ('12:00:00', '14:00:00'), ('14:00:00', '16:00:00'), ('16:00:00', '18:00:00'),
  ('18:00:00', '20:00:00');

INSERT INTO court_opening_rule (court_id, weekday, start_time, end_time, status)
SELECT c.court_id, d.weekday, '08:00:00', '20:00:00', 'ACTIVE'
FROM court c
CROSS JOIN (
  SELECT 1 AS weekday UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
  UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7
) d
WHERE c.court_name IN ('1号羽毛球场', '2号羽毛球场', '3号羽毛球场', '4号羽毛球场',
                       '5号羽毛球场', '6号羽毛球场', '7号羽毛球场', '8号羽毛球场',
                       '9号羽毛球场', '10号羽毛球场')
  AND NOT EXISTS (
    SELECT 1 FROM court_opening_rule r
    WHERE r.court_id = c.court_id AND r.weekday = d.weekday
      AND r.start_time = '08:00:00' AND r.end_time = '20:00:00'
  );
