package com.wenyan.wenyanzhan.service;

import com.wenyan.wenyanzhan.common.BusinessException;
import com.wenyan.wenyanzhan.dto.response.RecitationSessionDTO;
import com.wenyan.wenyanzhan.entity.ArticleClozeRules;
import com.wenyan.wenyanzhan.entity.ArticleSentences;
import com.wenyan.wenyanzhan.entity.PracticeSessions;
import com.wenyan.wenyanzhan.entity.RecitationAttempts;
import com.wenyan.wenyanzhan.mapper.ArticleClozeRulesMapper;
import com.wenyan.wenyanzhan.mapper.RecitationAttemptsMapper;
import com.wenyan.wenyanzhan.service.impl.RecitationServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 背诵服务单测（Mockito，不依赖 Spring/DB）。
 */
@ExtendWith(MockitoExtension.class)
class RecitationServiceTest {

    @Mock private ArticleSentencesService articleSentencesServiceMock;
    @Mock private ArticleClozeRulesMapper articleClozeRulesMapperMock;
    @Mock private PracticeSessionsService practiceSessionsServiceMock;
    @Mock private RecitationAttemptsMapper recitationAttemptsMapperMock;

    @InjectMocks
    private RecitationServiceImpl service;

    @Test
    void createSessionBuildsClozeAndBlankText() {
        List<ArticleSentences> sentences = List.of(sentence(1L, 1, "学而时习之，不亦说乎。", "学习后经常复习，不也快乐吗？"));
        ArticleClozeRules rule = rule(1L, 1L, "时习之");
        when(articleSentencesServiceMock.selectByArticleId(10L)).thenReturn(sentences);
        when(articleClozeRulesMapperMock.selectActiveByArticleId(10L))
                .thenReturn(List.of(rule));
        doAnswer(inv -> { inv.<PracticeSessions>getArgument(0).setId(100L); return true; })
                .when(practiceSessionsServiceMock).save(any());

        RecitationSessionDTO dto = service.createSession(10L, 1L);

        assertEquals(100L, dto.getSessionId());
        assertEquals(1, dto.getSentences().size());
        RecitationSessionDTO.SentenceItem item = dto.getSentences().get(0);
        assertEquals(1L, item.getSentenceId());
        assertEquals("学而____，不亦说乎。", item.getCloze().getBlankText());
    }

    @Test
    void submitAnswerFullWidthCommaNormalizesAndKeepsRawAnswer() {
        when(recitationAttemptsMapperMock.selectByIdem(eq(100L), eq(1L), eq("r1"))).thenReturn(null);
        when(articleClozeRulesMapperMock.selectById(1L)).thenReturn(rule(1L, 1L, "a,b"));

        Map<String, Object> r = service.submitAnswer(100L, 1L, 1L, "a，b", 0, 1000, "r1");

        assertTrue((Boolean) r.get("is_correct"));
        assertEquals("a,b", r.get("standard_answer"));
        assertEquals("a,b", r.get("normalized_user_input"));

        ArgumentCaptor<RecitationAttempts> captor = ArgumentCaptor.forClass(RecitationAttempts.class);
        verify(recitationAttemptsMapperMock).insert(captor.capture());
        assertEquals("a，b", captor.getValue().getAnswer());
    }

    @Test
    void submitAnswerIdempotentReturnsHistoryWithoutSecondInsert() {
        RecitationAttempts existing = new RecitationAttempts();
        existing.setSessionId(100L);
        existing.setSentenceId(1L);
        existing.setRuleId(1L);
        existing.setAnswer("a，b");
        existing.setIsCorrect(1);
        when(recitationAttemptsMapperMock.selectByIdem(100L, 1L, "r1")).thenReturn(existing);
        when(articleClozeRulesMapperMock.selectById(1L)).thenReturn(rule(1L, 1L, "a,b"));

        Map<String, Object> r = service.submitAnswer(100L, 1L, 1L, "a,b", 1, 2000, "r1");

        assertTrue((Boolean) r.get("is_correct"));
        verify(recitationAttemptsMapperMock, never()).insert(any(RecitationAttempts.class));
    }

    @Test
    void submitAnswerWrongInputIsIncorrect() {
        when(recitationAttemptsMapperMock.selectByIdem(eq(100L), eq(1L), eq("r1"))).thenReturn(null);
        when(articleClozeRulesMapperMock.selectById(1L)).thenReturn(rule(1L, 1L, "君子"));

        Map<String, Object> r = service.submitAnswer(100L, 1L, 1L, "小人", 0, 500, "r1");

        assertEquals(false, r.get("is_correct"));
        verify(recitationAttemptsMapperMock, times(1)).insert(any(RecitationAttempts.class));
    }

    @Test
    void createSessionNoSentencesThrows() {
        when(articleSentencesServiceMock.selectByArticleId(10L)).thenReturn(new ArrayList<>());

        assertThrows(BusinessException.class, () -> service.createSession(10L, 1L));
    }

    @Test
    void submitAnswerBlankRequestIdThrows() {
        assertThrows(BusinessException.class,
                () -> service.submitAnswer(100L, 1L, 1L, "a", 0, 500, " "));
        verify(recitationAttemptsMapperMock, never()).insert(any(RecitationAttempts.class));
    }

    private ArticleSentences sentence(Long id, Integer seq, String text, String translation) {
        ArticleSentences s = new ArticleSentences();
        s.setId(id);
        s.setSequence(seq);
        s.setOriginalText(text);
        s.setTranslation(translation);
        return s;
    }

    private ArticleClozeRules rule(Long id, Long sentenceId, String answer) {
        ArticleClozeRules r = new ArticleClozeRules();
        r.setId(id);
        r.setSentenceId(sentenceId);
        r.setClozeType(1);
        r.setAnswer(answer);
        r.setHint("提示");
        return r;
    }
}