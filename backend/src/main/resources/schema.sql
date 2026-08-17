-- ============================================================
-- 文言斩 后端数据库结构（v1.0）
-- 依据：《文言斩开发需求文档（正式版）.docx》第六部分
-- 设计决策（2026-08-11 确认）：
--   1) words 增加 word_type：1-实词 2-虚词（实词口径 150 个）
--   2) word_meanings 增加 meaning_tag：通假/古今异义/词类活用/一词多义/偏义复词
--   3) questions 与 practice_questions 合并为统一 questions 表，
--      question_type 含 translation(翻译)/punctuation(断句)，
--      支持多标准答案(| 分隔)、answer_regex 模糊匹配、断句 answer_key
-- 数据库：MySQL 8.0+ / InnoDB / utf8mb4
-- 约定：时间统一 UTC；关键事件含 created_at/updated_at/request_id；
--       高频事件表（learning_events）按月分区归档。
-- 执行顺序：schema.sql → data.sql → seed_*.sql
-- ============================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ------------------------------------------------------------
-- 清理旧表（按依赖逆序）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS job_runs;
DROP TABLE IF EXISTS export_jobs;
DROP TABLE IF EXISTS audit_logs;
DROP TABLE IF EXISTS report_shares;
DROP TABLE IF EXISTS report_snapshots;
DROP TABLE IF EXISTS user_preferences;
DROP TABLE IF EXISTS user_learning_plans;
DROP TABLE IF EXISTS recitation_attempts;
DROP TABLE IF EXISTS practice_attempts;
DROP TABLE IF EXISTS practice_sessions;
DROP TABLE IF EXISTS question_options;
DROP TABLE IF EXISTS questions;
DROP TABLE IF EXISTS knowledge_points;
DROP TABLE IF EXISTS question_banks;
DROP TABLE IF EXISTS wrong_questions;
DROP TABLE IF EXISTS review_tasks;
DROP TABLE IF EXISTS learning_events;
DROP TABLE IF EXISTS user_word_progress;
DROP TABLE IF EXISTS tts_assets;
DROP TABLE IF EXISTS article_cloze_rules;
DROP TABLE IF EXISTS article_sentences;
DROP TABLE IF EXISTS article_sections;
DROP TABLE IF EXISTS articles;
DROP TABLE IF EXISTS word_meanings;
DROP TABLE IF EXISTS words;
DROP TABLE IF EXISTS units;
DROP TABLE IF EXISTS content_versions;
DROP TABLE IF EXISTS auth_sessions;
DROP TABLE IF EXISTS class_members;
DROP TABLE IF EXISTS classes;
DROP TABLE IF EXISTS users;

-- ------------------------------------------------------------
-- 一、身份与班级
-- ------------------------------------------------------------

CREATE TABLE users (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  role              TINYINT         NOT NULL DEFAULT 1 COMMENT '1-学生 2-教师 3-管理员',
  student_name      VARCHAR(50)     NOT NULL,
  student_number    VARCHAR(20)     NOT NULL,
  password_hash     VARCHAR(255)    NOT NULL COMMENT '仅存哈希',
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  request_id        VARCHAR(64)     NOT NULL COMMENT '幂等键',
  PRIMARY KEY (id),
  KEY idx_users_student (student_number) COMMENT '学号在班内唯一，见 class_members 联合唯一',
  KEY idx_users_role (role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户';

CREATE TABLE classes (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  name              VARCHAR(100)    NOT NULL,
  teacher_id        BIGINT UNSIGNED NOT NULL,
  class_code        VARCHAR(32)     NOT NULL COMMENT '班级码',
  code_status       TINYINT         NOT NULL DEFAULT 1 COMMENT '1-有效 2-过期 3-停用',
  code_expires_at   DATETIME(3)     NULL,
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_classes_code (class_code),
  KEY idx_classes_teacher (teacher_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='班级';

CREATE TABLE class_members (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id           BIGINT UNSIGNED NOT NULL,
  class_id          BIGINT UNSIGNED NOT NULL,
  student_number    VARCHAR(20)     NOT NULL COMMENT '入班时学号快照（班内联合唯一）',
  joined_at         DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  left_at           DATETIME(3)     NULL COMMENT '非空表示已退出，保留历史',
  active_flag       TINYINT         GENERATED ALWAYS AS (IF(left_at IS NULL, 1, NULL)) STORED,
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_members_active (class_id, user_id, active_flag) COMMENT '同一用户在同一班级仅一个在籍记录',
  UNIQUE KEY uk_members_student (class_id, student_number, active_flag) COMMENT '班内学号唯一',
  KEY idx_members_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='班级成员（支持历史追溯）';

CREATE TABLE auth_sessions (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id           BIGINT UNSIGNED NOT NULL,
  access_token_hash VARCHAR(64)     NOT NULL,
  refresh_token_hash VARCHAR(64)    NOT NULL,
  expires_at        DATETIME(3)     NOT NULL,
  revoked_at        DATETIME(3)     NULL,
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  request_id        VARCHAR(64)     NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_auth_access (access_token_hash),
  KEY idx_auth_user (user_id),
  KEY idx_auth_expires (expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='登录会话';

-- ------------------------------------------------------------
-- 二、词汇与内容（含内容版本）
-- ------------------------------------------------------------

CREATE TABLE content_versions (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  content_type      VARCHAR(32)     NOT NULL COMMENT 'word/article/question/...',
  content_id        BIGINT UNSIGNED NOT NULL,
  version           INT UNSIGNED    NOT NULL DEFAULT 1,
  status            TINYINT         NOT NULL DEFAULT 0 COMMENT '0-草稿 1-已发布 2-已下线',
  change_log        VARCHAR(500)    NULL,
  created_by        BIGINT UNSIGNED NULL,
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_content_version (content_type, content_id, version),
  KEY idx_content_status (content_type, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='内容版本（词条/篇目/题目/解析/挖空规则）';

CREATE TABLE units (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  name              VARCHAR(100)    NOT NULL,
  sequence          INT UNSIGNED    NOT NULL DEFAULT 0,
  status            TINYINT         NOT NULL DEFAULT 1 COMMENT '1-已发布',
  content_version   INT UNSIGNED    NOT NULL DEFAULT 1,
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_units_seq (sequence)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学习单元';

CREATE TABLE words (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  word              VARCHAR(50)     NOT NULL,
  pinyin            VARCHAR(64)     NULL COMMENT '读音（多音字如 被[bèi/pī]）',
  word_type         TINYINT         NOT NULL DEFAULT 1 COMMENT '1-实词 2-虚词',
  part_of_speech    VARCHAR(50)     NULL COMMENT '词性：名/动/形/介/连/助…',
  unit_id           BIGINT UNSIGNED NULL,
  status            TINYINT         NOT NULL DEFAULT 0 COMMENT '0-草稿 1-已发布 2-已下线',
  content_version   INT UNSIGNED    NOT NULL DEFAULT 1,
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  request_id        VARCHAR(64)     NOT NULL,
  PRIMARY KEY (id),
  KEY idx_words_word_type (word, word_type, status),
  KEY idx_words_unit (unit_id),
  KEY idx_words_pos (part_of_speech)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文言词条（实词/虚词）';

CREATE TABLE word_meanings (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  word_id           BIGINT UNSIGNED NOT NULL,
  meaning_seq       INT UNSIGNED    NOT NULL DEFAULT 0 COMMENT '义项顺序',
  meaning           VARCHAR(255)    NOT NULL COMMENT '义项释义',
  example           VARCHAR(500)    NULL COMMENT '例句原文',
  translation       VARCHAR(500)    NULL COMMENT '例句译文',
  source            VARCHAR(200)    NULL COMMENT '出处（篇目/作者）',
  meaning_tag       VARCHAR(128)    NULL COMMENT '特殊现象标签，逗号分隔：通假,古今异义,词类活用,一词多义,偏义复词',
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_word_meaning (word_id, meaning_seq),
  KEY idx_meaning_tag (meaning_tag)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='词条义项';

-- ------------------------------------------------------------
-- 三、篇章背诵
-- ------------------------------------------------------------

CREATE TABLE articles (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  title             VARCHAR(200)    NOT NULL,
  author            VARCHAR(100)    NULL,
  dynasty           VARCHAR(50)     NULL,
  source            VARCHAR(200)    NULL,
  content_version   INT UNSIGNED    NOT NULL DEFAULT 1,
  status            TINYINT         NOT NULL DEFAULT 0 COMMENT '0-草稿 1-已发布 2-已下线',
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  request_id        VARCHAR(64)     NOT NULL,
  PRIMARY KEY (id),
  KEY idx_articles_status (status, content_version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='篇目（仅 published 对学生可见）';

CREATE TABLE article_sections (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  article_id        BIGINT UNSIGNED NOT NULL,
  sequence          INT UNSIGNED    NOT NULL DEFAULT 0,
  title             VARCHAR(200)    NULL,
  original_text     TEXT            NULL,
  translation       TEXT            NULL,
  status            TINYINT         NOT NULL DEFAULT 1,
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_article_section (article_id, sequence)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='篇目段落';

CREATE TABLE article_sentences (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  article_id        BIGINT UNSIGNED NOT NULL,
  section_id        BIGINT UNSIGNED NOT NULL,
  sequence          INT UNSIGNED    NOT NULL DEFAULT 0,
  original_text     VARCHAR(1000)   NOT NULL,
  translation       VARCHAR(1000)   NULL,
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_article_sentence (article_id, section_id, sequence)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='篇目句子（原文-译文按句映射）';

CREATE TABLE article_cloze_rules (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  article_id        BIGINT UNSIGNED NOT NULL,
  sentence_id       BIGINT UNSIGNED NOT NULL,
  cloze_type        TINYINT         NOT NULL COMMENT '1-关键字 2-词组 3-整句',
  position          VARCHAR(64)     NULL COMMENT '挖空位置描述',
  answer            VARCHAR(500)    NOT NULL,
  hint              VARCHAR(200)    NULL,
  content_version   INT UNSIGNED    NOT NULL DEFAULT 1,
  status            TINYINT         NOT NULL DEFAULT 1 COMMENT '1-已发布',
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_cloze_sentence (article_id, sentence_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='挖空规则（判定复用 BR-04 标准化）';

CREATE TABLE tts_assets (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  article_id        BIGINT UNSIGNED NOT NULL,
  scope             TINYINT         NOT NULL COMMENT '1-全文 2-段落 3-句子',
  ref_id            BIGINT UNSIGNED NULL COMMENT '段落/句子 id',
  audio_url         VARCHAR(500)    NOT NULL COMMENT '对象存储限时地址',
  duration_ms       INT UNSIGNED    NULL,
  voice             VARCHAR(50)     NULL,
  content_hash      VARCHAR(64)     NULL,
  status            TINYINT         NOT NULL DEFAULT 1,
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_tts_article (article_id, scope, ref_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='TTS 音频资源';

-- ------------------------------------------------------------
-- 四、学习与复习
-- ------------------------------------------------------------

CREATE TABLE user_word_progress (
  id                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id             BIGINT UNSIGNED NOT NULL,
  word_id             BIGINT UNSIGNED NOT NULL,
  mastery             TINYINT         NOT NULL DEFAULT 20 COMMENT '掌握度 0-100，首次学习默认 20',
  is_weak             TINYINT         NOT NULL DEFAULT 0 COMMENT '1-薄弱（错误回答时置 1）',
  learn_count         INT UNSIGNED    NOT NULL DEFAULT 0,
  last_learned_at     DATETIME(3)     NULL,
  next_review_at      DATETIME(3)     NULL COMMENT '首次复习默认 1 天后',
  review_interval_days INT UNSIGNED   NULL COMMENT '建议 1/2/4/7/15/30，可配置',
  status              TINYINT         NOT NULL DEFAULT 1 COMMENT '1-进行中 2-已掌握',
  created_at          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_word_progress (user_id, word_id),
  KEY idx_progress_due (user_id, next_review_at),
  KEY idx_progress_weak (user_id, is_weak)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='个人词条进度（状态，实时查询用）';

CREATE TABLE learning_events (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id           BIGINT UNSIGNED NOT NULL,
  event_type        VARCHAR(32)     NOT NULL COMMENT 'learn/answer/recite/review/...',
  object_type       VARCHAR(32)     NOT NULL,
  object_id         BIGINT UNSIGNED NOT NULL,
  payload           JSON            NULL,
  request_id        VARCHAR(64)     NOT NULL,
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id, created_at),
  UNIQUE KEY uk_event_request (request_id, created_at) COMMENT '分区表唯一键须包含分区列',
  KEY idx_events_user (user_id, created_at),
  KEY idx_events_object (object_type, object_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学习事件（报表/审计用；按月 RANGE 分区归档）'
PARTITION BY RANGE COLUMNS (created_at) (
  PARTITION p2026_08 VALUES LESS THAN ('2026-09-01'),
  PARTITION p2026_09 VALUES LESS THAN ('2026-10-01'),
  PARTITION pfuture VALUES LESS THAN (MAXVALUE)
);

CREATE TABLE review_tasks (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id           BIGINT UNSIGNED NOT NULL,
  object_type       VARCHAR(32)     NOT NULL COMMENT 'word/article/question/knowledge_point',
  object_id         BIGINT UNSIGNED NOT NULL,
  due_at            DATETIME(3)     NOT NULL,
  priority          TINYINT         NOT NULL DEFAULT 0 COMMENT '综合到期/逾期/错误权重/低掌握度',
  status            TINYINT         NOT NULL DEFAULT 0 COMMENT '0-pending 1-completed 2-expired 3-cancelled',
  source            VARCHAR(32)     NULL COMMENT 'task_gen/manual',
  completed_at      DATETIME(3)     NULL,
  pending_flag      TINYINT         GENERATED ALWAYS AS (IF(status = 0, 1, NULL)) STORED,
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_task_pending (user_id, object_type, object_id, pending_flag) COMMENT '同一对象仅一个待办任务',
  KEY idx_task_due (user_id, status, due_at, priority)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='复习任务（待办去重）';

CREATE TABLE wrong_questions (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id           BIGINT UNSIGNED NOT NULL,
  question_id       BIGINT UNSIGNED NOT NULL,
  wrong_count       INT UNSIGNED    NOT NULL DEFAULT 1,
  is_consolidated   TINYINT         NOT NULL DEFAULT 0 COMMENT '1-已巩固（历史记录不删除）',
  last_wrong_at     DATETIME(3)     NULL,
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_wrong_q (user_id, question_id),
  KEY idx_wrong_consolidated (user_id, is_consolidated)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='错题本';

-- ------------------------------------------------------------
-- 五、训练与题库（questions / practice_questions 已合并）
-- ------------------------------------------------------------

CREATE TABLE question_banks (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  name              VARCHAR(100)    NOT NULL,
  bank_type         TINYINT         NOT NULL DEFAULT 2 COMMENT '1-单元闯关题组 2-独立刷题库 3-专项题库 4-错题重练',
  unit_id           BIGINT UNSIGNED NULL COMMENT 'bank_type=1 时关联单元',
  status            TINYINT         NOT NULL DEFAULT 0 COMMENT '0-草稿 1-已发布 2-已下线',
  content_version   INT UNSIGNED    NOT NULL DEFAULT 1,
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_banks_type (bank_type, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='题库/题组';

CREATE TABLE knowledge_points (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  name              VARCHAR(100)    NOT NULL,
  parent_id         BIGINT UNSIGNED NULL,
  sequence          INT UNSIGNED    NOT NULL DEFAULT 0,
  status            TINYINT         NOT NULL DEFAULT 1,
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_kp_parent (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识点';

CREATE TABLE questions (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  bank_id           BIGINT UNSIGNED NULL,
  unit_id           BIGINT UNSIGNED NULL COMMENT '单元闯关归属',
  article_id        BIGINT UNSIGNED NULL COMMENT '关联篇目',
  knowledge_point_id BIGINT UNSIGNED NULL,
  question_type     VARCHAR(32)     NOT NULL COMMENT 'single_choice/multi_choice/fill_blank/translation/punctuation/meaning_discrimination/context_judgment/content_comprehension/cultural_knowledge',
  answer_type       TINYINT         NOT NULL DEFAULT 1 COMMENT '1-客观题 2-主观题（翻译/断句）',
  stem              TEXT            NOT NULL COMMENT '题干',
  answer            TEXT            NULL COMMENT '标准答案；主观题多个标准答案用 | 分隔',
  answer_regex      VARCHAR(500)    NULL COMMENT '主观题模糊匹配正则（如 认为|以为）',
  answer_key        VARCHAR(128)    NULL COMMENT '断句题断点位置序列（如 3,7,12）',
  analysis          TEXT            NULL COMMENT '解析',
  difficulty        TINYINT         NOT NULL DEFAULT 3 COMMENT '1-5',
  status            TINYINT         NOT NULL DEFAULT 0 COMMENT '0-草稿 1-已发布 2-已下线',
  content_version   INT UNSIGNED    NOT NULL DEFAULT 1,
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  request_id        VARCHAR(64)     NOT NULL,
  PRIMARY KEY (id),
  KEY idx_q_filter (bank_id, question_type, knowledge_point_id, status),
  KEY idx_q_article (article_id),
  KEY idx_q_unit (unit_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='统一题库（单元闯关+独立刷题+专项）';

CREATE TABLE question_options (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  question_id       BIGINT UNSIGNED NOT NULL,
  sequence          TINYINT UNSIGNED NOT NULL DEFAULT 0,
  option_text       VARCHAR(500)    NOT NULL,
  is_correct        TINYINT         NOT NULL DEFAULT 0,
  content_version   INT UNSIGNED    NOT NULL DEFAULT 1,
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_option (question_id, sequence)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='题目选项';

CREATE TABLE practice_sessions (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id           BIGINT UNSIGNED NOT NULL,
  bank_id           BIGINT UNSIGNED NULL,
  mode              TINYINT         NOT NULL DEFAULT 1 COMMENT '1-顺序 2-随机 3-专项 4-错题重练',
  config            JSON            NULL COMMENT '抽题条件/题目顺序快照',
  status            TINYINT         NOT NULL DEFAULT 0 COMMENT '0-进行中 1-已交卷',
  started_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  submitted_at      DATETIME(3)     NULL,
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_sessions_user (user_id, status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='练习会话';

CREATE TABLE practice_attempts (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  session_id        BIGINT UNSIGNED NOT NULL,
  session_item_id   BIGINT UNSIGNED NOT NULL COMMENT '会话内题目序号',
  question_id       BIGINT UNSIGNED NOT NULL,
  user_answer       TEXT            NULL COMMENT '保留原始输入',
  is_correct        TINYINT         NOT NULL DEFAULT 0,
  duration_ms       INT UNSIGNED    NULL,
  feedback_at       DATETIME(3)     NULL,
  request_id        VARCHAR(64)     NOT NULL COMMENT '幂等，防重复计数',
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_attempt_idem (session_id, session_item_id, request_id),
  KEY idx_attempts_session (session_id),
  KEY idx_attempts_q (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='练习作答（保留快照）';

CREATE TABLE recitation_attempts (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  session_id        BIGINT UNSIGNED NOT NULL,
  sentence_id       BIGINT UNSIGNED NOT NULL,
  answer            TEXT            NOT NULL COMMENT '保留原始输入',
  is_correct        TINYINT         NOT NULL DEFAULT 0,
  hint_count        INT UNSIGNED    NOT NULL DEFAULT 0,
  duration_ms       INT UNSIGNED    NULL,
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_recit_session (session_id, sentence_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='背诵挖空作答';

-- ------------------------------------------------------------
-- 六、个人中心与报告
-- ------------------------------------------------------------

CREATE TABLE user_learning_plans (
  id                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id             BIGINT UNSIGNED NOT NULL,
  daily_minutes       INT UNSIGNED    NULL,
  daily_question_count INT UNSIGNED   NULL,
  recitation_goal     VARCHAR(200)    NULL,
  period_start        DATE            NULL,
  period_end          DATE            NULL,
  reminder_time       TIME            NULL,
  enabled             TINYINT         NOT NULL DEFAULT 1,
  is_active           TINYINT         NOT NULL DEFAULT 0 COMMENT '同一用户仅一个生效',
  created_at          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_plan_active (user_id, is_active),
  KEY idx_plan_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学习计划';

CREATE TABLE user_preferences (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id           BIGINT UNSIGNED NOT NULL,
  font_size         TINYINT         NOT NULL DEFAULT 2,
  theme             VARCHAR(20)     NOT NULL DEFAULT 'light',
  night_mode        TINYINT         NOT NULL DEFAULT 0,
  follow_system     TINYINT         NOT NULL DEFAULT 1,
  updated_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_pref_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='界面偏好';

CREATE TABLE report_snapshots (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id           BIGINT UNSIGNED NOT NULL,
  report_type       VARCHAR(32)     NOT NULL COMMENT 'day/week/month/custom',
  date_range        VARCHAR(64)     NOT NULL,
  stats             JSON            NOT NULL COMMENT '生成时统计快照',
  calc_version      VARCHAR(32)     NOT NULL COMMENT '统计口径版本',
  generated_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_report_user (user_id, generated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='报告快照（可追溯）';

CREATE TABLE report_shares (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  report_id         BIGINT UNSIGNED NOT NULL,
  token_hash        VARCHAR(64)     NOT NULL COMMENT '只存哈希',
  privacy_level     TINYINT         NOT NULL DEFAULT 1 COMMENT '1-默认脱敏 2-自定义',
  expires_at        DATETIME(3)     NULL,
  revoked_at        DATETIME(3)     NULL,
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_share_token (token_hash),
  KEY idx_share_expires (expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='报告分享（限时/可撤销）';

-- ------------------------------------------------------------
-- 七、审计与运维
-- ------------------------------------------------------------

CREATE TABLE audit_logs (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id           BIGINT UNSIGNED NULL,
  action            VARCHAR(64)     NOT NULL,
  object_type       VARCHAR(32)     NOT NULL,
  object_id         BIGINT UNSIGNED NULL,
  detail            JSON            NULL,
  request_id        VARCHAR(64)     NOT NULL,
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_audit_user (user_id, created_at),
  KEY idx_audit_action (action, object_type, object_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='安全审计';

CREATE TABLE export_jobs (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id           BIGINT UNSIGNED NOT NULL,
  class_id          BIGINT UNSIGNED NULL,
  scope             JSON            NULL,
  status            TINYINT         NOT NULL DEFAULT 0 COMMENT '0-排队 1-完成 2-失败',
  file_url          VARCHAR(500)    NULL,
  expires_at        DATETIME(3)     NULL,
  created_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_export_user (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='导出任务';

CREATE TABLE job_runs (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  job_type          VARCHAR(64)     NOT NULL COMMENT 'review_gen/stats_agg/tts_gen/export_cleanup/code_check',
  started_at        DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  finished_at       DATETIME(3)     NULL,
  status            TINYINT         NOT NULL DEFAULT 0 COMMENT '0-运行中 1-成功 2-失败',
  result            JSON            NULL,
  error             TEXT            NULL,
  request_id        VARCHAR(64)     NOT NULL,
  PRIMARY KEY (id),
  KEY idx_job_type (job_type, started_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='定时任务执行记录（幂等重试）';

SET FOREIGN_KEY_CHECKS = 1;
