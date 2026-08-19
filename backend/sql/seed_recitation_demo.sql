-- ============================================================
-- 背诵功能种子数据（阶段 5 验收 / 全队复用）
-- 文章 id=2（title='1'）下造 1 段 3 句 + 对应挖空规则
-- ============================================================
SET NAMES utf8mb4;

INSERT INTO article_sections (article_id, sequence, title, original_text, translation, status, created_at)
VALUES (2, 1, '劝学', '学不可以已。', '学习不可以停止。', 1, NOW());

INSERT INTO article_sentences (article_id, section_id, sequence, original_text, translation, created_at) VALUES
(2, (SELECT id FROM article_sections WHERE article_id=2 AND sequence=1), 1, '学不可以已。', '学习不可以停止。', NOW()),
(2, (SELECT id FROM article_sections WHERE article_id=2 AND sequence=1), 2, '青，取之于蓝，而青于蓝。', '靛青是从蓝草中提取的，却比蓝草颜色更深。', NOW()),
(2, (SELECT id FROM article_sections WHERE article_id=2 AND sequence=1), 3, '冰，水为之，而寒于水。', '冰是由水凝成的，却比水更寒冷。', NOW());

INSERT INTO article_cloze_rules (article_id, sentence_id, cloze_type, position, answer, hint, content_version, status, created_at, updated_at)
SELECT 2, s.id, 2, NULL, s.translation, '原文要点', 1, 1, NOW(), NOW()
FROM article_sentences s WHERE s.article_id = 2;