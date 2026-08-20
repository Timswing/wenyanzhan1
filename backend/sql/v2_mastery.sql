-- v2_mastery.sql
-- 掌握度算法持久化字段补齐
-- 增量迁移脚本（schema.sql 保持 v1.0 基线不变）
-- 执行方式：mysql -uroot -p1234 wenyanzhan < v2_mastery.sql

ALTER TABLE user_word_progress
  ADD COLUMN error_count INT NOT NULL DEFAULT 0 COMMENT '累计答错次数' AFTER learn_count,
  ADD COLUMN streak      INT NOT NULL DEFAULT 0 COMMENT '连续答对次数'   AFTER error_count;

ALTER TABLE review_tasks
  ADD COLUMN request_id VARCHAR(64) NULL COMMENT '答题幂等键' AFTER completed_at,
  ADD KEY idx_review_request (user_id, request_id);
