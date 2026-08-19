-- ============================================================
-- 练习与背诵引擎 · 增量变更脚本（v2）
-- 依据：《练习与背诵引擎-后端实施计划》阶段 1
-- 执行顺序：schema.sql 之后（一次性增量迁移，不改基线 schema.sql）
-- ============================================================

SET NAMES utf8mb4;

-- 1) 题目快照表（会话内题目稳定，支持断点续答与独立判定）
CREATE TABLE IF NOT EXISTS practice_session_items (
  id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  session_id      BIGINT UNSIGNED NOT NULL,
  sequence        INT             NOT NULL COMMENT '会话内题目序号',
  question_id     BIGINT UNSIGNED NOT NULL,
  stem            TEXT            NULL,
  options_json    JSON            NULL COMMENT '[{key,text,is_correct}]',
  answer          VARCHAR(1000)   NULL,
  answer_regex    VARCHAR(500)    NULL,
  answer_key      VARCHAR(128)    NULL,
  analysis        TEXT            NULL,
  question_type   VARCHAR(32)     NULL,
  answer_type     TINYINT         NULL,
  difficulty      TINYINT         NULL,
  content_version INT             NOT NULL DEFAULT 1,
  created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_item_seq (session_id, sequence),
  KEY idx_item_q (session_id, question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='题目快照（会话内题目稳定）';

-- 2) 练习会话补列（mode 已有，不改类型）
ALTER TABLE practice_sessions
  ADD COLUMN article_id BIGINT UNSIGNED NULL COMMENT '背诵篇目(mode=6 时)',
  ADD COLUMN score      DECIMAL(5,2)   NULL COMMENT '结算得分(正确率*100)';

-- 3) 背诵作答补列
ALTER TABLE recitation_attempts
  ADD COLUMN request_id VARCHAR(64) NULL COMMENT '幂等键',
  ADD COLUMN rule_id    BIGINT UNSIGNED NULL COMMENT '命中挖空规则';

-- 4) 错题本补列
ALTER TABLE wrong_questions
  ADD COLUMN correct_count INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '巩固期连续答对次数';

-- 5) 挖空规则补列（修复 schema 与实体不一致）
ALTER TABLE article_cloze_rules
  ADD COLUMN updated_at DATETIME NULL;

-- 6) 单元通过状态表
CREATE TABLE IF NOT EXISTS unit_progress (
  id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id         BIGINT UNSIGNED NOT NULL,
  unit_id         BIGINT UNSIGNED NOT NULL,
  last_session_id BIGINT UNSIGNED NULL,
  best_score      DECIMAL(5,2)    NULL,
  passed          TINYINT         NOT NULL DEFAULT 0,
  passed_at       DATETIME        NULL,
  updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_unit_user (user_id, unit_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='单元闯关通过状态';