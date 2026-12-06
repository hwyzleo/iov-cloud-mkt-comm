# ============================================================
# MKT-COMM 社区子域建表（MKT-COMM-DSN-CR-001 §2 / §3）
# Flyway 版本：V1.0.0
# 说明：
#   1) 共 15 张表：设计 §3 的 14 张 + US-012 隐私设置必需的 comm_user_privacy；
#   2) 关系表（点赞/关注/收藏/拉黑/帖子-话题/举报）用唯一约束保证幂等；
#   3) 时间列统一 DATETIME(3)，按 UTC 墙钟存储，禁止 NOW() 写入（服务端 UTC 时钟）；
#   4) 列表查询全部走 SQL 物理分页，索引按「过滤列 + 排序列」组织；
#   5) 帖子状态机：DRAFT → PENDING_REVIEW → PUBLISHED / REJECTED / DELETED / OFFLINE；
#      OFFLINE 采用 pre_offline_status 记录下架前状态，恢复时回到原状态（US-022）；
#   6) 转发 US-008：comm_post.repost_of_post_id 指向被引用原帖，空串表示原创。
# ============================================================

SET NAMES utf8mb4;

-- ------------------------------------------------------------
-- 帖子（纯文本正文 + 图片附件分离；统计计数冗余在 comm_post_stat）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `comm_post` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `post_id` VARCHAR(64) NOT NULL COMMENT '帖子业务标识',
    `user_id` VARCHAR(64) NOT NULL COMMENT '作者（复用现有用户体系 userId）',
    `content` VARCHAR(2000) NOT NULL DEFAULT '' COMMENT '正文纯文本（≤500 字，含 #话题# 与 @提及）',
    `repost_of_post_id` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '转发原帖标识；空串为原创',
    `status` VARCHAR(16) NOT NULL COMMENT '状态：DRAFT/PENDING_REVIEW/PUBLISHED/REJECTED/DELETED/OFFLINE',
    `pre_offline_status` VARCHAR(16) DEFAULT NULL COMMENT '下架前状态（仅 OFFLINE 有值，用于恢复）',
    `sensitive_hit` TINYINT NOT NULL DEFAULT 0 COMMENT '敏感词命中标记（1=命中转人工）',
    `review_user` VARCHAR(64) DEFAULT NULL COMMENT '审核人',
    `review_time` DATETIME(3) DEFAULT NULL COMMENT '审核时间（UTC）',
    `reject_reason` VARCHAR(255) DEFAULT NULL COMMENT '审核拒绝原因',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建者',
    `create_time` DATETIME(3) NOT NULL COMMENT '创建时间（UTC）',
    `modify_by` VARCHAR(64) DEFAULT NULL COMMENT '修改者',
    `modify_time` DATETIME(3) NOT NULL COMMENT '修改时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_post_id` (`post_id`),
    KEY `idx_post_status_time` (`status`, `create_time`),
    KEY `idx_post_user_status_time` (`user_id`, `status`, `create_time`),
    KEY `idx_post_repost` (`repost_of_post_id`),
    KEY `idx_post_review_time` (`review_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区帖子表';

-- ------------------------------------------------------------
-- 帖子图片（详情页展示全部；信息流仅展示前 N 张）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `comm_post_image` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `post_id` VARCHAR(64) NOT NULL COMMENT '帖子业务标识',
    `url` VARCHAR(512) NOT NULL COMMENT '图片访问地址（EDD-OSS accessUrl）',
    `sort_no` INT NOT NULL DEFAULT 0 COMMENT '显式排序，从 0 开始',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建者',
    `create_time` DATETIME(3) NOT NULL COMMENT '创建时间（UTC）',
    `modify_by` VARCHAR(64) DEFAULT NULL COMMENT '修改者',
    `modify_time` DATETIME(3) NOT NULL COMMENT '修改时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_post_image_sort` (`post_id`, `sort_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区帖子图片表';

-- ------------------------------------------------------------
-- 话题（运营创建/编辑/置顶/封禁；post_count 为已发布帖子数冗余）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `comm_topic` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `topic_id` VARCHAR(64) NOT NULL COMMENT '话题业务标识',
    `name` VARCHAR(64) NOT NULL COMMENT '话题名称（唯一，不含 # 号）',
    `description` VARCHAR(255) DEFAULT NULL COMMENT '话题简介',
    `icon` VARCHAR(512) DEFAULT NULL COMMENT '话题图标地址',
    `post_count` INT NOT NULL DEFAULT 0 COMMENT '已发布帖子数（冗余计数）',
    `is_top` TINYINT NOT NULL DEFAULT 0 COMMENT '是否置顶：1 置顶 / 0 普通',
    `status` VARCHAR(16) NOT NULL DEFAULT 'NORMAL' COMMENT '状态：NORMAL 正常 / BANNED 封禁',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建者',
    `create_time` DATETIME(3) NOT NULL COMMENT '创建时间（UTC）',
    `modify_by` VARCHAR(64) DEFAULT NULL COMMENT '修改者',
    `modify_time` DATETIME(3) NOT NULL COMMENT '修改时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_topic_id` (`topic_id`),
    UNIQUE KEY `uk_topic_name` (`name`),
    KEY `idx_topic_top_status` (`is_top`, `status`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区话题表';

-- ------------------------------------------------------------
-- 帖子-话题关联（同帖同话题唯一）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `comm_post_topic` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `post_id` VARCHAR(64) NOT NULL COMMENT '帖子业务标识',
    `topic_id` VARCHAR(64) NOT NULL COMMENT '话题业务标识',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建者',
    `create_time` DATETIME(3) NOT NULL COMMENT '创建时间（UTC）',
    `modify_by` VARCHAR(64) DEFAULT NULL COMMENT '修改者',
    `modify_time` DATETIME(3) NOT NULL COMMENT '修改时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_post_topic` (`post_id`, `topic_id`),
    KEY `idx_post_topic_topic` (`topic_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区帖子话题关联表';

-- ------------------------------------------------------------
-- 评论（楼中楼：root_id 指向一级评论，parent_id 指向直接父评论）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `comm_comment` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `comment_id` VARCHAR(64) NOT NULL COMMENT '评论业务标识',
    `post_id` VARCHAR(64) NOT NULL COMMENT '帖子业务标识',
    `user_id` VARCHAR(64) NOT NULL COMMENT '评论人',
    `content` VARCHAR(2000) NOT NULL COMMENT '评论正文（≤500 字）',
    `root_id` VARCHAR(64) NOT NULL DEFAULT '0' COMMENT '根评论标识；一级评论为 0',
    `parent_id` VARCHAR(64) NOT NULL DEFAULT '0' COMMENT '直接父评论标识；一级评论为 0',
    `reply_to_user_id` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '被回复人（楼中楼展示用）',
    `like_count` BIGINT NOT NULL DEFAULT 0 COMMENT '点赞数（冗余计数）',
    `status` VARCHAR(16) NOT NULL COMMENT '状态：PENDING 待审 / VISIBLE 展示 / HIDDEN 隐藏 / DELETED 已删除',
    `sensitive_hit` TINYINT NOT NULL DEFAULT 0 COMMENT '敏感词命中标记（1=命中转人工）',
    `pre_offline_status` VARCHAR(16) DEFAULT NULL COMMENT '下架前状态（用于恢复）',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建者',
    `create_time` DATETIME(3) NOT NULL COMMENT '创建时间（UTC）',
    `modify_by` VARCHAR(64) DEFAULT NULL COMMENT '修改者',
    `modify_time` DATETIME(3) NOT NULL COMMENT '修改时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_comment_id` (`comment_id`),
    KEY `idx_comment_post_root` (`post_id`, `root_id`, `status`, `create_time`),
    KEY `idx_comment_status_time` (`status`, `create_time`),
    KEY `idx_comment_user_status` (`user_id`, `status`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区评论表';

-- ------------------------------------------------------------
-- 点赞（帖子 / 评论共用；唯一约束保证幂等）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `comm_like` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `like_id` VARCHAR(64) NOT NULL COMMENT '点赞业务标识',
    `user_id` VARCHAR(64) NOT NULL COMMENT '点赞人',
    `target_type` VARCHAR(16) NOT NULL COMMENT '目标类型：POST / COMMENT',
    `target_id` VARCHAR(64) NOT NULL COMMENT '目标业务标识',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建者',
    `create_time` DATETIME(3) NOT NULL COMMENT '创建时间（UTC）',
    `modify_by` VARCHAR(64) DEFAULT NULL COMMENT '修改者',
    `modify_time` DATETIME(3) NOT NULL COMMENT '修改时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_like_user_target` (`user_id`, `target_type`, `target_id`),
    KEY `idx_like_target` (`target_type`, `target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区点赞表';

-- ------------------------------------------------------------
-- 关注（单向；唯一约束保证幂等）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `comm_follow` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `follow_id` VARCHAR(64) NOT NULL COMMENT '关注业务标识',
    `follower_id` VARCHAR(64) NOT NULL COMMENT '关注人',
    `followee_id` VARCHAR(64) NOT NULL COMMENT '被关注人',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建者',
    `create_time` DATETIME(3) NOT NULL COMMENT '创建时间（UTC）',
    `modify_by` VARCHAR(64) DEFAULT NULL COMMENT '修改者',
    `modify_time` DATETIME(3) NOT NULL COMMENT '修改时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_follow_relation` (`follower_id`, `followee_id`),
    KEY `idx_follow_followee` (`followee_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区关注表';

-- ------------------------------------------------------------
-- 收藏（同用户同帖子唯一）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `comm_favorite` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `favorite_id` VARCHAR(64) NOT NULL COMMENT '收藏业务标识',
    `user_id` VARCHAR(64) NOT NULL COMMENT '收藏人',
    `post_id` VARCHAR(64) NOT NULL COMMENT '帖子业务标识',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建者',
    `create_time` DATETIME(3) NOT NULL COMMENT '创建时间（UTC）',
    `modify_by` VARCHAR(64) DEFAULT NULL COMMENT '修改者',
    `modify_time` DATETIME(3) NOT NULL COMMENT '修改时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_favorite_user_post` (`user_id`, `post_id`),
    KEY `idx_favorite_user_time` (`user_id`, `create_time`),
    KEY `idx_favorite_post` (`post_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区收藏表';

-- ------------------------------------------------------------
-- 拉黑（黑名单；双向不可见与不可互动在 SQL 层过滤）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `comm_block` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `block_id` VARCHAR(64) NOT NULL COMMENT '拉黑业务标识',
    `user_id` VARCHAR(64) NOT NULL COMMENT '拉黑发起人',
    `blocked_user_id` VARCHAR(64) NOT NULL COMMENT '被拉黑人',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建者',
    `create_time` DATETIME(3) NOT NULL COMMENT '创建时间（UTC）',
    `modify_by` VARCHAR(64) DEFAULT NULL COMMENT '修改者',
    `modify_time` DATETIME(3) NOT NULL COMMENT '修改时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_block_relation` (`user_id`, `blocked_user_id`),
    KEY `idx_block_blocked` (`blocked_user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区拉黑表';

-- ------------------------------------------------------------
-- 站内通知（互动事件落库；支持已读/未读）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `comm_notification` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `notification_id` VARCHAR(64) NOT NULL COMMENT '通知业务标识',
    `user_id` VARCHAR(64) NOT NULL COMMENT '接收人',
    `type` VARCHAR(32) NOT NULL COMMENT '类型：COMMENT/REPLY/LIKE/FOLLOW/MENTION/POST_REVIEW/REPORT_RESULT',
    `biz_id` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '业务对象标识（帖子/评论/举报）',
    `actor_id` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '触发人（系统通知为空）',
    `content` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '通知文案（不含被删正文）',
    `is_read` TINYINT NOT NULL DEFAULT 0 COMMENT '是否已读：1 已读 / 0 未读',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建者',
    `create_time` DATETIME(3) NOT NULL COMMENT '创建时间（UTC）',
    `modify_by` VARCHAR(64) DEFAULT NULL COMMENT '修改者',
    `modify_time` DATETIME(3) NOT NULL COMMENT '修改时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_notification_id` (`notification_id`),
    KEY `idx_notification_user_read` (`user_id`, `is_read`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区站内通知表';

-- ------------------------------------------------------------
-- 举报（同用户同目标唯一，避免重复刷举报）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `comm_report` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `report_id` VARCHAR(64) NOT NULL COMMENT '举报业务标识',
    `user_id` VARCHAR(64) NOT NULL COMMENT '举报人',
    `target_type` VARCHAR(16) NOT NULL COMMENT '目标类型：POST / COMMENT',
    `target_id` VARCHAR(64) NOT NULL COMMENT '目标业务标识',
    `reason` VARCHAR(255) NOT NULL COMMENT '举报原因',
    `status` VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING 待处理 / HANDLED 已处理',
    `handle_result` VARCHAR(16) DEFAULT NULL COMMENT '处理结果：OFFLINE 下架内容 / IGNORE 忽略',
    `handle_remark` VARCHAR(255) DEFAULT NULL COMMENT '处理备注',
    `handler` VARCHAR(64) DEFAULT NULL COMMENT '处理人',
    `handle_time` DATETIME(3) DEFAULT NULL COMMENT '处理时间（UTC）',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建者',
    `create_time` DATETIME(3) NOT NULL COMMENT '创建时间（UTC）',
    `modify_by` VARCHAR(64) DEFAULT NULL COMMENT '修改者',
    `modify_time` DATETIME(3) NOT NULL COMMENT '修改时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_report_id` (`report_id`),
    UNIQUE KEY `uk_report_user_target` (`user_id`, `target_type`, `target_id`),
    KEY `idx_report_status_time` (`status`, `create_time`),
    KEY `idx_report_target` (`target_type`, `target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区举报表';

-- ------------------------------------------------------------
-- 帖子统计（浏览量/点赞/评论/收藏/转发冗余计数）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `comm_post_stat` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `post_id` VARCHAR(64) NOT NULL COMMENT '帖子业务标识',
    `view_count` BIGINT NOT NULL DEFAULT 0 COMMENT '浏览量',
    `like_count` BIGINT NOT NULL DEFAULT 0 COMMENT '点赞数',
    `comment_count` BIGINT NOT NULL DEFAULT 0 COMMENT '评论数',
    `favorite_count` BIGINT NOT NULL DEFAULT 0 COMMENT '收藏数',
    `share_count` BIGINT NOT NULL DEFAULT 0 COMMENT '转发数',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建者',
    `create_time` DATETIME(3) NOT NULL COMMENT '创建时间（UTC）',
    `modify_by` VARCHAR(64) DEFAULT NULL COMMENT '修改者',
    `modify_time` DATETIME(3) NOT NULL COMMENT '修改时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_post_stat_post` (`post_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区帖子统计表';

-- ------------------------------------------------------------
-- 敏感词库（分类 + 等级：命中即拦截 / 命中转人工）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `comm_sensitive_word` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `word` VARCHAR(64) NOT NULL COMMENT '敏感词（唯一）',
    `category` VARCHAR(32) NOT NULL DEFAULT 'DEFAULT' COMMENT '分类',
    `level` VARCHAR(16) NOT NULL COMMENT '等级：BLOCK 命中即拦截 / MANUAL 命中转人工',
    `status` VARCHAR(16) NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED 生效 / DISABLED 停用',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建者',
    `create_time` DATETIME(3) NOT NULL COMMENT '创建时间（UTC）',
    `modify_by` VARCHAR(64) DEFAULT NULL COMMENT '修改者',
    `modify_time` DATETIME(3) NOT NULL COMMENT '修改时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sensitive_word` (`word`),
    KEY `idx_sensitive_status_level` (`status`, `level`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区敏感词库表';

-- ------------------------------------------------------------
-- 用户禁言/封禁（到期自动失效：查询按 end_time 判定）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `comm_user_ban` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `ban_id` VARCHAR(64) NOT NULL COMMENT '处置业务标识',
    `user_id` VARCHAR(64) NOT NULL COMMENT '被处置用户',
    `ban_type` VARCHAR(16) NOT NULL COMMENT '类型：MUTE 禁言（禁发帖/评论）/ BAN 封禁（禁全功能）',
    `reason` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '处置原因',
    `start_time` DATETIME(3) NOT NULL COMMENT '生效时间（UTC）',
    `end_time` DATETIME(3) DEFAULT NULL COMMENT '失效时间（UTC）；NULL 表示长期',
    `status` VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE 生效 / RELEASED 已解除',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建者',
    `create_time` DATETIME(3) NOT NULL COMMENT '创建时间（UTC）',
    `modify_by` VARCHAR(64) DEFAULT NULL COMMENT '修改者',
    `modify_time` DATETIME(3) NOT NULL COMMENT '修改时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_ban_id` (`ban_id`),
    KEY `idx_ban_user_status` (`user_id`, `status`, `end_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区用户禁言封禁表';

-- ------------------------------------------------------------
-- 用户隐私设置（US-012：主页可见性 + 收藏可见性）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `comm_user_privacy` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id` VARCHAR(64) NOT NULL COMMENT '用户标识',
    `profile_visibility` VARCHAR(16) NOT NULL DEFAULT 'PUBLIC' COMMENT '主页可见性：PUBLIC 公开 / FOLLOWER 仅关注者 / PRIVATE 仅自己',
    `favorite_visibility` VARCHAR(16) NOT NULL DEFAULT 'PUBLIC' COMMENT '收藏可见性：PUBLIC 公开 / PRIVATE 仅自己',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建者',
    `create_time` DATETIME(3) NOT NULL COMMENT '创建时间（UTC）',
    `modify_by` VARCHAR(64) DEFAULT NULL COMMENT '修改者',
    `modify_time` DATETIME(3) NOT NULL COMMENT '修改时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_privacy_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区用户隐私设置表';
