-- ============================================================
-- 文言斩 初始系统数据（v1.0）
-- 包含：测试用户、班级、班级成员、界面偏好、学习单元
-- 密码哈希算法：BCrypt（cost=10），与 PasswordUtils.java 一致
-- 测试账号：
--   管理员  admin    / admin123
--   教师    teacher  / teacher123
--   学生    student  / student123
-- 执行顺序：schema.sql → data.sql → seed_*.sql
-- ============================================================

SET NAMES utf8mb4;

-- ------------------------------------------------------------
-- 一、测试用户（密码使用 BCrypt 加密）
-- ------------------------------------------------------------
INSERT INTO users (id, role, student_name, student_number, password_hash, created_at, updated_at, request_id) VALUES
  (1, 3, '系统管理员', 'admin001',    '$2a$10$Uv/ME2dzwjki2QNxSn8gyOcmN/itGHkWJbKe9hWupiZngy4iyNDzm', NOW(3), NOW(3), 'init-user-1'),
  (2, 2, '王老师',     'teacher001',  '$2a$10$3WOucFcCcDIr4NeqQR0miehgydxPQamHMLBCteRubBzSFu4svbvWq', NOW(3), NOW(3), 'init-user-2'),
  (3, 1, '张三',       'S2026001',    '$2a$10$d.qEo7vj42aOvzrAEHw/ve0Yt35/K84bPmm6bjcD/fUUq4byK9C12', NOW(3), NOW(3), 'init-user-3');

-- ------------------------------------------------------------
-- 二、班级
-- ------------------------------------------------------------
INSERT INTO classes (id, name, teacher_id, class_code, code_status, code_expires_at, created_at, updated_at) VALUES
  (1, '高三（1）班', 2, 'WYZ2026', 1, '2027-06-30 23:59:59', NOW(3), NOW(3));

-- ------------------------------------------------------------
-- 三、班级成员（学生入班）
-- ------------------------------------------------------------
INSERT INTO class_members (id, user_id, class_id, student_number, joined_at, created_at, updated_at) VALUES
  (1, 3, 1, 'S2026001', NOW(3), NOW(3), NOW(3));

-- ------------------------------------------------------------
-- 四、界面偏好（为每个用户初始化默认偏好）
-- ------------------------------------------------------------
INSERT INTO user_preferences (id, user_id, font_size, theme, night_mode, follow_system, updated_at) VALUES
  (1, 1, 2, 'light', 0, 1, NOW(3)),
  (2, 2, 2, 'light', 0, 1, NOW(3)),
  (3, 3, 2, 'light', 0, 1, NOW(3));

-- ------------------------------------------------------------
-- 五、学习单元（示例）
-- ------------------------------------------------------------
INSERT INTO units (id, name, sequence, status, content_version, created_at, updated_at) VALUES
  (1, '必修上册·劝学',     1, 1, 1, NOW(3), NOW(3)),
  (2, '必修上册·师说',     2, 1, 1, NOW(3), NOW(3)),
  (3, '必修上册·赤壁赋',   3, 1, 1, NOW(3), NOW(3)),
  (4, '必修下册·鸿门宴',   4, 1, 1, NOW(3), NOW(3)),
  (5, '必修下册·烛之武退秦师', 5, 1, 1, NOW(3), NOW(3));
