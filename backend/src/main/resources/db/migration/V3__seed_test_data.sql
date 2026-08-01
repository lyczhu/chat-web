-- 初始化测试数据
-- 测试用户（密码均为 BCrypt 加密后的 "password123"）

INSERT INTO users (username, password, nickname, phone, email, avatar_url, gender, birthday, bio, status, created_at, updated_at) VALUES
('admin', '$2a$10$BMDVo5LCjQjqQSeo9VOr8e4cIxVmxgTO0zqtuEsfoa462u52Uw7ne', '管理员', '13800138000', 'admin@chatweb.com', '/avatars/admin.png', 'UNKNOWN', NULL, NULL, 1, NOW(), NOW()),
('alice', '$2a$10$BMDVo5LCjQjqQSeo9VOr8e4cIxVmxgTO0zqtuEsfoa462u52Uw7ne', '爱丽丝', '13800138001', 'alice@chatweb.com', '/avatars/alice.png', 'FEMALE', NULL, NULL, 1, NOW(), NOW()),
('bob', '$2a$10$BMDVo5LCjQjqQSeo9VOr8e4cIxVmxgTO0zqtuEsfoa462u52Uw7ne', '鲍勃', '13800138002', 'bob@chatweb.com', '/avatars/bob.png', 'MALE', NULL, NULL, 1, NOW(), NOW()),
('charlie', '$2a$10$BMDVo5LCjQjqQSeo9VOr8e4cIxVmxgTO0zqtuEsfoa462u52Uw7ne', '查理', '13800138003', 'charlie@chatweb.com', '/avatars/charlie.png', 'MALE', NULL, NULL, 1, NOW(), NOW());

-- 测试联系人关系
INSERT INTO contacts (user_id, contact_user_id, alias, status, unread_count, created_at, updated_at) VALUES
(1, 2, '爱丽丝', 1, 0, NOW(), NOW()),
(1, 3, '鲍勃', 1, 3, NOW(), NOW()),
(2, 1, '管理员', 1, 0, NOW(), NOW()),
(2, 3, '鲍勃', 1, 1, NOW(), NOW()),
(3, 1, '管理员', 1, 0, NOW(), NOW()),
(3, 2, '爱丽丝', 1, 0, NOW(), NOW());

-- 测试消息
INSERT INTO messages (sender_id, receiver_id, content, message_type, status, created_at) VALUES
(1, 2, '你好，爱丽丝！', 'text', 'read', DATE_SUB(NOW(), INTERVAL 2 HOUR)),
(2, 1, '你好，管理员！', 'text', 'read', DATE_SUB(NOW(), INTERVAL 1 HOUR)),
(1, 2, '最近怎么样？', 'text', 'read', DATE_SUB(NOW(), INTERVAL 50 MINUTE)),
(2, 1, '还不错，项目进展顺利。', 'text', 'read', DATE_SUB(NOW(), INTERVAL 45 MINUTE)),
(1, 3, '鲍勃，会议时间定了吗？', 'text', 'delivered', DATE_SUB(NOW(), INTERVAL 30 MINUTE)),
(2, 3, '晚上一起吃饭？', 'text', 'delivered', DATE_SUB(NOW(), INTERVAL 20 MINUTE)),
(3, 1, '还没有，还在协调。', 'text', 'sent', DATE_SUB(NOW(), INTERVAL 15 MINUTE)),
(3, 2, '好的，几点？', 'text', 'sent', DATE_SUB(NOW(), INTERVAL 10 MINUTE));

-- 更新联系人的最后消息信息
UPDATE contacts c
JOIN (
    SELECT
        CASE WHEN sender_id < receiver_id THEN sender_id ELSE receiver_id END AS user1,
        CASE WHEN sender_id < receiver_id THEN receiver_id ELSE sender_id END AS user2,
        MAX(created_at) AS last_time,
        SUBSTRING(MAX(CONCAT(LPAD(UNIX_TIMESTAMP(created_at), 20, '0'), content)), 21) AS last_content
    FROM messages
    GROUP BY
        CASE WHEN sender_id < receiver_id THEN sender_id ELSE receiver_id END,
        CASE WHEN sender_id < receiver_id THEN receiver_id ELSE sender_id END
) m ON (c.user_id = m.user1 AND c.contact_user_id = m.user2) OR (c.user_id = m.user2 AND c.contact_user_id = m.user1)
SET c.last_message_time = m.last_time, c.last_message_content = m.last_content
WHERE c.status = 1;
