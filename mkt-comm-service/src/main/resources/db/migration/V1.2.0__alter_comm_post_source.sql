-- ============================================================
-- MKT-COMM 帖子内容来源与运营发帖审计（MKT-COMM-DSN-CR-006 §18.4 / US-037）
-- Flyway 版本：V1.2.0
-- 说明：
--   1) comm_post 新增 source 列：USER 用户发布 / OPERATOR 运营发布；
--   2) 存量数据默认 USER（DEFAULT 直接回填，无需数据迁移脚本）；
--   3) 新增 idx_post_source_status_time(source, status, create_time)：内容管理列表按来源 + 状态 + 时间筛选；
--   4) 不新增表、不改其它列；审计沿用 create_by/modify_by/review_user/review_time；
--   5) 时间列统一 DATETIME(3)，按 UTC 墙钟存储。
-- ============================================================

SET NAMES utf8mb4;

ALTER TABLE `comm_post`
    ADD COLUMN `source` VARCHAR(16) NOT NULL DEFAULT 'USER'
        COMMENT '内容来源：USER 用户发布 / OPERATOR 运营发布' AFTER `status`,
    ADD KEY `idx_post_source_status_time` (`source`, `status`, `create_time`);
