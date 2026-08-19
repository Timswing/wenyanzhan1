package com.wenyan.wenyanzhan.service.impl;

import com.wenyan.wenyanzhan.common.ApiResultCode;
import com.wenyan.wenyanzhan.common.BusinessException;
import com.wenyan.wenyanzhan.dto.response.RecitationSessionDTO;
import com.wenyan.wenyanzhan.entity.ArticleClozeRules;
import com.wenyan.wenyanzhan.entity.ArticleSentences;
import com.wenyan.wenyanzhan.entity.PracticeSessions;
import com.wenyan.wenyanzhan.entity.RecitationAttempts;
import com.wenyan.wenyanzhan.mapper.ArticleClozeRulesMapper;
import com.wenyan.wenyanzhan.mapper.RecitationAttemptsMapper;
import com.wenyan.wenyanzhan.service.ArticleSentencesService;
import com.wenyan.wenyanzhan.service.PracticeSessionsService;
import com.wenyan.wenyanzhan.service.RecitationService;
import com.wenyan.wenyanzhan.utils.TextNormalizer;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RecitationServiceImpl implements RecitationService {

    private static final String BLANK = "____";

    private final ArticleSentencesService articleSentencesService;
    private final ArticleClozeRulesMapper articleClozeRulesMapper;
    private final PracticeSessionsService practiceSessionsService;
    private final RecitationAttemptsMapper recitationAttemptsMapper;

    @Override
    @Transactional
    public RecitationSessionDTO createSession(Long articleId, Long userId) {
        List<ArticleSentences> sentences = articleSentencesService.selectByArticleId(articleId);
        if (sentences == null || sentences.isEmpty()) {
            throw new BusinessException(ApiResultCode.NOT_FOUND.getCode(), "该篇目暂无句子");
        }
        Map<Long, ArticleClozeRules> ruleBySentence = indexRulesBySentence(articleId);

        PracticeSessions s = new PracticeSessions();
        s.setUserId(userId);
        s.setMode(6);
        s.setArticleId(articleId);
        s.setStatus(0);
        s.setStartedAt(LocalDateTime.now());
        s.setCreatedAt(LocalDateTime.now());
        practiceSessionsService.save(s);

        RecitationSessionDTO dto = new RecitationSessionDTO();
        dto.setSessionId(s.getId());
        dto.setArticleId(articleId);
        List<RecitationSessionDTO.SentenceItem> items = new ArrayList<>();
        for (ArticleSentences sent : sentences) {
            RecitationSessionDTO.SentenceItem item = new RecitationSessionDTO.SentenceItem();
            item.setSentenceId(sent.getId());
            item.setSequence(sent.getSequence());
            item.setOriginalText(sent.getOriginalText());
            item.setTranslation(sent.getTranslation());
            ArticleClozeRules rule = ruleBySentence.get(sent.getId());
            if (rule != null) {
                item.setCloze(buildCloze(rule, sent.getOriginalText()));
            }
            items.add(item);
        }
        dto.setSentences(items);
        return dto;
    }

    @Override
    @Transactional
    public Map<String, Object> submitAnswer(Long sessionId, Long sentenceId, Long ruleId,
                                            String answer, Integer hintCount, Integer durationMs,
                                            String requestId) {
        if (requestId == null || requestId.isBlank()) {
            throw new BusinessException(ApiResultCode.PARAM_INVALID.getCode(), "缺少 request_id");
        }
        RecitationAttempts existing = recitationAttemptsMapper.selectByIdem(sessionId, sentenceId, requestId);
        if (existing != null) {
            String standard = resolveStandard(existing.getRuleId(), existing.getSentenceId());
            return buildResult(Integer.valueOf(1).equals(existing.getIsCorrect()),
                    standard, TextNormalizer.normalize(existing.getAnswer()));
        }

        String standard = resolveStandard(ruleId, sentenceId);
        String normalizedUser = TextNormalizer.normalize(answer);
        boolean isCorrect = standard != null && !standard.isBlank()
                && TextNormalizer.normalize(standard).equalsIgnoreCase(normalizedUser);

        RecitationAttempts a = new RecitationAttempts();
        a.setSessionId(sessionId);
        a.setSentenceId(sentenceId);
        a.setAnswer(answer);
        a.setIsCorrect(isCorrect ? 1 : 0);
        a.setHintCount(hintCount);
        a.setDurationMs(durationMs);
        a.setRequestId(requestId);
        a.setRuleId(ruleId);
        a.setCreatedAt(LocalDateTime.now());
        try {
            recitationAttemptsMapper.insert(a);
        } catch (DuplicateKeyException e) {
            RecitationAttempts dup = recitationAttemptsMapper.selectByIdem(sessionId, sentenceId, requestId);
            if (dup != null) {
                return buildResult(Integer.valueOf(1).equals(dup.getIsCorrect()),
                        resolveStandard(dup.getRuleId(), dup.getSentenceId()),
                        TextNormalizer.normalize(dup.getAnswer()));
            }
            throw e;
        }
        return buildResult(isCorrect, standard, normalizedUser);
    }

    private Map<Long, ArticleClozeRules> indexRulesBySentence(Long articleId) {
        Map<Long, ArticleClozeRules> result = new LinkedHashMap<>();
        List<ArticleClozeRules> rules = articleClozeRulesMapper.selectActiveByArticleId(articleId);
        if (rules != null) {
            for (ArticleClozeRules r : rules) {
                if (r.getSentenceId() != null && !result.containsKey(r.getSentenceId())) {
                    result.put(r.getSentenceId(), r);
                }
            }
        }
        return result;
    }

    private String resolveStandard(Long ruleId, Long sentenceId) {
        ArticleClozeRules rule = ruleId != null ? articleClozeRulesMapper.selectById(ruleId) : null;
        if (rule != null && rule.getAnswer() != null) {
            return rule.getAnswer();
        }
        ArticleSentences sent = sentenceId != null ? articleSentencesService.getById(sentenceId) : null;
        return sent == null ? null : sent.getOriginalText();
    }

    private RecitationSessionDTO.ClozeItem buildCloze(ArticleClozeRules rule, String originalText) {
        RecitationSessionDTO.ClozeItem cloze = new RecitationSessionDTO.ClozeItem();
        cloze.setRuleId(rule.getId());
        cloze.setType(rule.getClozeType());
        cloze.setHint(rule.getHint());
        cloze.setBlankText(buildBlankText(originalText, rule.getAnswer()));
        return cloze;
    }

    private String buildBlankText(String originalText, String answer) {
        if (originalText == null) {
            return null;
        }
        if (answer == null || answer.isEmpty()) {
            return originalText;
        }
        int idx = originalText.indexOf(answer);
        if (idx < 0) {
            return originalText;
        }
        return originalText.substring(0, idx) + BLANK + originalText.substring(idx + answer.length());
    }

    private Map<String, Object> buildResult(boolean isCorrect, String standard, String normalizedUser) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("is_correct", isCorrect);
        m.put("standard_answer", standard);
        m.put("normalized_user_input", normalizedUser);
        return m;
    }
}