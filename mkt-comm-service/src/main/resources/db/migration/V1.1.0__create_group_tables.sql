# ============================================================
# MKT-COMM 社区群组子域建表（MKT-COMM-DSN-CR-002 §13.2 / US-027～US-034）
# Flyway 版本：V1.1.0
# 说明：
#   1) 新增 3 张表：comm_group（群组）、comm_group_member（群成员）、comm_group_join_request（加入申请）；
#   2) 扩展 comm_post：group_id（挂群组，空串为全局帖子）、group_pinned（群内置顶）；
#   3) 关系表用唯一约束保证幂等：uk_group_member(group_id,user_id)、uk_group_join_request(group_id,user_id)；
#   4) 成员上限校验在事务内以原子 CAS（member_count < member_limit）保证，不依赖应用层读后写；
#   5) 时间列统一 DATETIME(3)，按 UTC 墙钟存储，禁止 NOW() 写入（服务端 UTC 时钟）；
#   6) 列表查询全部走 SQL 物理分页，索引按「过滤列 + 排序列」组织。
# ============================================================

SET NAMES utf8mb4;

-- ------------------------------------------------------------
-- 群组（车友群绑定车系车型；成员数为冗余计数）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `comm_group` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `group_id` VARCHAR(64) NOT NULL COMMENT '群组业务标识',
    `name` VARCHAR(64) NOT NULL COMMENT '群组名称',
    `group_type` VARCHAR(16) NOT NULL COMMENT '类型：CAR_FRIEND 车友群 / INTEREST 兴趣圈',
    `vehicle_series_id` VARCHAR(64) DEFAULT NULL COMMENT '绑定车系（EDD-MDM 只读引用）；兴趣圈为空',
    `description` VARCHAR(255) DEFAULT NULL COMMENT '群组简介',
    `avatar` VARCHAR(512) DEFAULT NULL COMMENT '封面/头像地址',
    `join_mode` VARCHAR(16) NOT NULL DEFAULT 'FREE' COMMENT '加入方式：FREE/REVIEW/INVITE/PRIVATE',
    `member_limit` INT NOT NULL DEFAULT 500 COMMENT '成员上限（缺省全局 500，支持单群覆盖）',
    `member_count` INT NOT NULL DEFAULT 0 COMMENT '当前成员数（冗余计数）',
    `owner_id` VARCHAR(64) NOT NULL COMMENT '群主用户标识',
    `status` VARCHAR(16) NOT NULL DEFAULT 'NORMAL' COMMENT '状态：NORMAL 正常 / BANNED 已封禁 / DISBANDED 已解散',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建者（本期为运营）',
    `create_time` DATETIME(3) NOT NULL COMMENT '创建时间（UTC）',
    `modify_by` VARCHAR(64) DEFAULT NULL COMMENT '修改者',
    `modify_time` DATETIME(3) NOT NULL COMMENT '修改时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_group_id` (`group_id`),
    KEY `idx_group_type_status` (`group_type`, `status`, `create_time`),
    KEY `idx_group_owner` (`owner_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区群组表';

-- ------------------------------------------------------------
-- 群成员（唯一约束 group_id + user_id 保证幂等；muted_until 到期自动失效）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `comm_group_member` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `member_id` VARCHAR(64) NOT NULL COMMENT '成员业务标识',
    `group_id` VARCHAR(64) NOT NULL COMMENT '群组业务标识',
    `user_id` VARCHAR(64) NOT NULL COMMENT '用户标识',
    `role` VARCHAR(16) NOT NULL DEFAULT 'MEMBER' COMMENT '角色：OWNER 群主 / ADMIN 管理员 / MEMBER 成员',
    `status` VARCHAR(16) NOT NULL DEFAULT 'NORMAL' COMMENT '状态：NORMAL 正常 / QUIT 已退出 / REMOVED 被移除',
    `muted_until` DATETIME(3) DEFAULT NULL COMMENT '群禁言截止时间（UTC）；NULL 表示未禁言',
    `joined_at` DATETIME(3) NOT NULL COMMENT '入群时间（UTC）',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建者',
    `create_time` DATETIME(3) NOT NULL COMMENT '创建时间（UTC）',
    `modify_by` VARCHAR(64) DEFAULT NULL COMMENT '修改者',
    `modify_time` DATETIME(3) NOT NULL COMMENT '修改时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_group_member` (`group_id`, `user_id`),
    UNIQUE KEY `uk_group_member_id` (`member_id`),
    KEY `idx_group_member_group_status` (`group_id`, `status`, `role`, `joined_at`),
    KEY `idx_group_member_user` (`user_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区群成员表';

-- ------------------------------------------------------------
-- 群组加入申请（唯一约束 group_id + user_id 保证幂等；重新申请复用同一行）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `comm_group_join_request` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `request_id` VARCHAR(64) NOT NULL COMMENT '申请业务标识',
    `group_id` VARCHAR(64) NOT NULL COMMENT '群组业务标识',
    `user_id` VARCHAR(64) NOT NULL COMMENT '申请人',
    `status` VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING 待审核 / APPROVED 通过 / REJECTED 拒绝',
    `apply_reason` VARCHAR(255) DEFAULT NULL COMMENT '申请理由',
    `handler` VARCHAR(64) DEFAULT NULL COMMENT '处理人',
    `handle_time` DATETIME(3) DEFAULT NULL COMMENT '处理时间（UTC）',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建者',
    `create_time` DATETIME(3) NOT NULL COMMENT '创建时间（UTC）',
    `modify_by` VARCHAR(64) DEFAULT NULL COMMENT '修改者',
    `modify_time` DATETIME(3) NOT NULL COMMENT '修改时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_group_join_request` (`group_id`, `user_id`),
    UNIQUE KEY `uk_group_join_request_id` (`request_id`),
    KEY `idx_group_request_group_status` (`group_id`, `status`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区群组加入申请表';

-- ------------------------------------------------------------
-- 扩展帖子：挂群组 + 群内置顶
-- ------------------------------------------------------------
ALTER TABLE `comm_post`
    ADD COLUMN `group_id` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '所属群组标识；空串为全局帖子' AFTER `repost_of_post_id`,
    ADD COLUMN `group_pinned` TINYINT NOT NULL DEFAULT 0 COMMENT '群内置顶：1 置顶 / 0 普通' AFTER `group_id`,
    ADD KEY `idx_post_group_status_time` (`group_id`, `status`, `group_pinned`, `create_time`);
