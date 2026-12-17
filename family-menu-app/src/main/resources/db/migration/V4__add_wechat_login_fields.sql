-- =====================================================
-- 家宴 Family Menu
-- V4：微信小程序登录支持
-- =====================================================

-- 1. 微信用户没有后台登录账号与密码，允许为空；后台创建的用户仍填写账号与密码
ALTER TABLE `sys_user`
    MODIFY COLUMN `username` VARCHAR(50) DEFAULT NULL COMMENT '登录账号（后台创建的用户使用，微信用户为空）',
    MODIFY COLUMN `password` VARCHAR(255) DEFAULT NULL COMMENT '密码哈希（BCrypt，微信用户为空）';

-- 2. 增加微信身份标识（小程序 openid 与开放平台 unionid）
ALTER TABLE `sys_user`
    ADD COLUMN `openid` VARCHAR(64) DEFAULT NULL COMMENT '微信小程序 openid' AFTER `role`,
    ADD COLUMN `unionid` VARCHAR(64) DEFAULT NULL COMMENT '微信开放平台 unionid' AFTER `openid`,
    ADD UNIQUE KEY `uk_openid` (`openid`),
    ADD UNIQUE KEY `uk_unionid` (`unionid`);
