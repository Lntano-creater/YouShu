-- ==========================================================
-- 测试初始数据
-- ==========================================================

-- 系统预设分类
INSERT INTO `category` (`user_id`, `name`, `icon`, `color`, `sort_order`, `is_system`) VALUES
    (NULL, '餐饮', '🍜', '#E74C3C', 1, TRUE),
    (NULL, '交通', '🚌', '#3498DB', 2, TRUE),
    (NULL, '购物', '🛒', '#E91E63', 3, TRUE),
    (NULL, '娱乐', '🎮', '#9B59B6', 4, TRUE),
    (NULL, '学习', '📚', '#2ECC71', 5, TRUE),
    (NULL, '其他', '📦', '#95A5A6', 6, TRUE);

-- 管理员（密码：youshu123）
-- bcrypt hash for "youshu123"
INSERT INTO `user` (`username`, `password_hash`, `role`) VALUES
    ('admin', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ADMIN');

-- 普通测试用户（密码：test123）
-- bcrypt hash for "test123"
INSERT INTO `user` (`username`, `password_hash`, `role`) VALUES
    ('testuser', '$2a$10$rOzY0NqGxqHLMyR.ZlKnYeLSAzAw4GAIwRiPqF2AmM.CoQlLrxR6a', 'USER');

-- 未使用的邀请码
INSERT INTO `invite_link` (`code`, `created_by`, `is_used`) VALUES
    ('TESTCODE1234', 1, FALSE);

-- 已使用的邀请码
INSERT INTO `invite_link` (`code`, `created_by`, `is_used`, `used_by`) VALUES
    ('USEDCODE5678', 1, TRUE, 2);

-- 已过期的邀请码
INSERT INTO `invite_link` (`code`, `created_by`, `is_used`, `expires_at`) VALUES
    ('EXPIREDCODE9', 1, FALSE, '2020-01-01 00:00:00');
