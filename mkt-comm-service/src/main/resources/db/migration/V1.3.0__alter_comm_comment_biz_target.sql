-- ------------------------------------------------------------
-- MKT-COMM-DSN-CR-007 §19.2 通用互动子域与活动互动
-- 1) comm_comment 引入互动目标身份 biz_type + biz_id（权威字段），存量回填 POST / post_id
-- 2) post_id 降为可空并标记废弃（保留一版，供旧版本 jar 回滚读取；下个 CR 再 DROP 列与旧索引）
-- 3) 新增按业务对象取评论的复合索引（idx_comment_biz_root / idx_comment_biz_status_time）
-- 4) 新增通用互动目标统计表 comm_interaction_stat（POST 计数仍在 comm_post_stat，口径不变）
-- 说明：本脚本为纯追加 + 幂等回填，不改写 V1.0.0 / V1.1.0 / V1.2.0 历史脚本。
-- ------------------------------------------------------------

ALTER TABLE `comm_comment`
    MODIFY COLUMN `post_id` VARCHAR(64) NULL DEFAULT NULL
        COMMENT '【废弃·保留一版】帖子业务标识；POST 评论=所属帖子，其它 bizType 为 NULL；权威字段为 biz_type+biz_id',
    ADD COLUMN `biz_type` VARCHAR(16) NOT NULL DEFAULT 'POST'
        COMMENT '互动目标类型：POST 帖子 / ACTIVITY 活动' AFTER `comment_id`,
    ADD COLUMN `biz_id` VARCHAR(64) NOT NULL DEFAULT ''
        COMMENT '互动目标业务标识（与 biz_type 共同构成唯一目标身份）' AFTER `biz_type`;

-- 存量回填：biz_type 由 DEFAULT 'POST' 直接补齐；biz_id 仅回填空值（可重入，不覆盖已回填数据）
UPDATE `comm_comment` SET `biz_id` = `post_id` WHERE `biz_id` = '' AND `post_id` IS NOT NULL;

ALTER TABLE `comm_comment`
    ADD KEY `idx_comment_biz_root` (`biz_type`, `biz_id`, `root_id`, `status`, `create_time`),
    ADD KEY `idx_comment_biz_status_time` (`biz_type`, `status`, `create_time`);

CREATE TABLE IF NOT EXISTS `comm_interaction_stat` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `biz_type` VARCHAR(16) NOT NULL COMMENT '互动目标类型：ACTIVITY 等（POST 计数仍在 comm_post_stat）',
    `biz_id` VARCHAR(64) NOT NULL COMMENT '互动目标业务标识',
    `like_count` BIGINT NOT NULL DEFAULT 0 COMMENT '有效点赞数',
    `comment_count` BIGINT NOT NULL DEFAULT 0 COMMENT '可见评论数（仅计 VISIBLE）',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建者',
    `create_time` DATETIME(3) NOT NULL COMMENT '创建时间（UTC）',
    `modify_by` VARCHAR(64) DEFAULT NULL COMMENT '修改者',
    `modify_time` DATETIME(3) NOT NULL COMMENT '修改时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_interaction_stat_target` (`biz_type`, `biz_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区通用互动目标统计表';
