-- 添加用户资料扩展字段
-- 性别、生日、个人简介

ALTER TABLE users 
    ADD COLUMN gender VARCHAR(10) DEFAULT 'UNKNOWN' COMMENT 'MALE: 男, FEMALE: 女, UNKNOWN: 保密' AFTER avatar_url,
    ADD COLUMN birthday VARCHAR(20) DEFAULT NULL COMMENT '生日' AFTER gender,
    ADD COLUMN bio VARCHAR(200) DEFAULT NULL COMMENT '个人简介' AFTER birthday;

-- 更新现有用户的默认值
UPDATE users SET gender = 'UNKNOWN' WHERE gender IS NULL;
