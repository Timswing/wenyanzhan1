package com.wenyan.wenyanzhan.service;

import com.wenyan.wenyanzhan.config.MasteryProperties;
import com.wenyan.wenyanzhan.dto.MasteryResult;
import com.wenyan.wenyanzhan.entity.UserWordProgress;
import com.wenyan.wenyanzhan.mapper.UserWordProgressMapper;
import com.wenyan.wenyanzhan.service.impl.MasteryServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * MasteryServiceImpl 单元测试
 * 使用 Mockito mock UserWordProgressMapper，不依赖真实数据库
 * 参考测试用例：mastery-algorithm.md §4.3 T1-T27
 */
@ExtendWith(MockitoExtension.class)
class MasteryServiceImplTest {

    @Mock
    private UserWordProgressMapper userWordProgressMapper;

    private MasteryServiceImpl masteryService;

    private static final Long USER_ID = 1L;
    private static final Long WORD_ID = 100L;

    @BeforeEach
    void setUp() {
        MasteryProperties props = new MasteryProperties();
        // 使用与文档一致的默认值
        props.setFirstMastery(20);
        props.setIntervals(Arrays.asList(1, 2, 4, 7, 15, 30));
        props.setRollbackSteps(2);
        props.setBaseGain(8.0);
        props.setWrongDecay(10.0);
        props.setTimeDecayPerDay(0.5);
        props.setWeakErrorThreshold(3);
        props.setWeakMasteryThreshold(30);
        props.setWeakReleaseThreshold(50);
        props.setMasteredThreshold(60);
        masteryService = new MasteryServiceImpl(userWordProgressMapper, props);
    }

    /**
     * 辅助方法：构建一个模拟的已学习进度记录
     */
    private UserWordProgress buildProgress(int mastery, int streak, int errorCount,
                                           int intervalIndex, int isWeak,
                                           LocalDateTime lastLearnedAt) {
        UserWordProgress p = new UserWordProgress();
        p.setUserId(USER_ID);
        p.setWordId(WORD_ID);
        p.setMastery(mastery);
        p.setStreak(streak);
        p.setErrorCount(errorCount);
        p.setReviewIntervalDays(Arrays.asList(1, 2, 4, 7, 15, 30).get(intervalIndex));
        p.setIsWeak(isWeak);
        p.setLearnCount(1);
        p.setStatus(1);
        p.setLastLearnedAt(lastLearnedAt);
        p.setNextReviewAt(lastLearnedAt != null ?
                lastLearnedAt.plusDays(Arrays.asList(1, 2, 4, 7, 15, 30).get(intervalIndex)) : null);
        return p;
    }

    @Test
    @DisplayName("T20: 首次学习落值 - mastery=20, is_weak=0, streak=0, error_count=0, interval=1天")
    void testOnFirstLearn_InitialValues() {
        // 模拟：不存在记录
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(null);

        MasteryResult result = masteryService.onFirstLearn(USER_ID, WORD_ID);

        assertEquals(20, result.mastery());
        assertEquals(0, result.isWeak());
        assertEquals(0, result.streak());
        assertEquals(0, result.errorCount());
        assertEquals(0, result.intervalIndex());
        assertEquals(1, result.reviewIntervalDays());
        assertNotNull(result.nextReviewAt());
        assertEquals(0.0, result.timeDecayApplied());

        // 验证 save 被调用
        ArgumentCaptor<UserWordProgress> captor = ArgumentCaptor.forClass(UserWordProgress.class);
        verify(userWordProgressMapper, times(1)).insert(captor.capture());
        UserWordProgress saved = captor.getValue();
        assertEquals(20, saved.getMastery());
        assertEquals(0, saved.getIsWeak());
        assertEquals(1, saved.getLearnCount());
        assertEquals(0, saved.getStreak());
        assertEquals(0, saved.getErrorCount());
        assertEquals(1, saved.getReviewIntervalDays());
        assertEquals(1, saved.getStatus());
    }

    @Test
    @DisplayName("首次学习幂等：已存在记录则不重复插入")
    void testOnFirstLearn_Idempotent() {
        UserWordProgress existing = buildProgress(20, 0, 0, 0, 0, LocalDateTime.now(ZoneOffset.UTC).minusDays(1));
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(existing);

        MasteryResult result = masteryService.onFirstLearn(USER_ID, WORD_ID);

        assertEquals(20, result.mastery());
        verify(userWordProgressMapper, never()).insert(any(UserWordProgress.class));
    }

    @Test
    @DisplayName("onAnswer 未初始化时抛出异常")
    void testOnAnswer_NotInitialized() {
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(null);
        assertThrows(IllegalStateException.class,
                () -> masteryService.onAnswer(USER_ID, WORD_ID, true, 3));
    }

    @Test
    @DisplayName("T4: 触底答对应上升 - mastery=0, 难度3, streak=0 答对 → mastery=8")
    void testOnAnswer_CorrectFromZero() {
        LocalDateTime lastLearned = LocalDateTime.now(ZoneOffset.UTC).minusDays(1); // 1天前学的，预期1天复习，无逾期
        UserWordProgress progress = buildProgress(0, 0, 0, 0, 0, lastLearned);
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(progress);

        MasteryResult result = masteryService.onAnswer(USER_ID, WORD_ID, true, 3);

        // g = 8 * (3/3) * (1+log2(1)) = 8 * 1 * 1 = 8
        assertEquals(8, result.mastery());
        assertEquals(1, result.streak());
        assertEquals(0, result.errorCount());
        assertEquals(1, result.intervalIndex()); // 0+1=1
        assertEquals(2, result.reviewIntervalDays());
    }

    @Test
    @DisplayName("T1/T3: 已封顶答对保持100；封顶答错下降")
    void testOnAnswer_MasteryBounds() {
        // T1: mastery=100, 答对 → 100 (clamp)
        LocalDateTime lastLearned = LocalDateTime.now(ZoneOffset.UTC).minusDays(30); // 30天前，当前index=5（30天），无逾期
        UserWordProgress progress1 = buildProgress(100, 5, 0, 5, 0, lastLearned);
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(progress1);

        MasteryResult r1 = masteryService.onAnswer(USER_ID, WORD_ID, true, 3);
        assertEquals(100, r1.mastery()); // 已封顶，保持100
        assertEquals(5, r1.intervalIndex()); // 最高档，保持
        assertEquals(30, r1.reviewIntervalDays());

        // T3: mastery=100, 答错 → 90（ℓ=10*1=10）
        UserWordProgress progress2 = buildProgress(100, 5, 0, 5, 0, lastLearned);
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(progress2);

        MasteryResult r2 = masteryService.onAnswer(USER_ID, WORD_ID, false, 3);
        assertEquals(90, r2.mastery());
    }

    @Test
    @DisplayName("T2: 已触底答错保持0")
    void testOnAnswer_WrongAtZero() {
        LocalDateTime lastLearned = LocalDateTime.now(ZoneOffset.UTC).minusDays(1);
        UserWordProgress progress = buildProgress(0, 0, 2, 0, 0, lastLearned);
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(progress);

        MasteryResult result = masteryService.onAnswer(USER_ID, WORD_ID, false, 3);

        assertEquals(0, result.mastery()); // max(0, 0-10)=0
        assertEquals(0, result.streak()); // max(0, 0-1)=0
        assertEquals(3, result.errorCount()); // 2+1=3
    }

    @Test
    @DisplayName("连续答对时按1→2→4→7天前进（第2次到4天，第3次到7天）")
    void testOnAnswer_ThreeCorrectAnswers_IntervalAdvancesTo4() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        // 初始状态：首次学习后的状态 (mastery=20, streak=0, interval_index=0)
        // 第1次答对（难度3）
        UserWordProgress p1 = buildProgress(20, 0, 0, 0, 0, now.minusDays(1));
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(p1);
        MasteryResult r1 = masteryService.onAnswer(USER_ID, WORD_ID, true, 3);
        // g = 8 * (3/3) * (1+log2(1)) = 8*1*1=8, new_mastery=28
        assertEquals(28, r1.mastery());
        assertEquals(1, r1.streak());
        assertEquals(1, r1.intervalIndex()); // 0+1=1 → 2天
        assertEquals(2, r1.reviewIntervalDays());

        // 第2次答对（难度3），假设2天后复习（无逾期）
        UserWordProgress p2 = buildProgress(28, 1, 0, 1, 0, now.minusDays(2));
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(p2);
        MasteryResult r2 = masteryService.onAnswer(USER_ID, WORD_ID, true, 3);
        // g = 8 * (3/3) * (1+log2(2)) = 8*1*2=16, new_mastery=44
        assertEquals(44, r2.mastery());
        assertEquals(2, r2.streak());
        assertEquals(2, r2.intervalIndex()); // 1+1=2 → 4天
        assertEquals(4, r2.reviewIntervalDays());

        // 第3次答对（难度3），假设4天后复习（无逾期）
        UserWordProgress p3 = buildProgress(44, 2, 0, 2, 0, now.minusDays(4));
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(p3);
        MasteryResult r3 = masteryService.onAnswer(USER_ID, WORD_ID, true, 3);
        // g = 8 * (3/3) * (1+log2(3)) = 8*1*(1+1.585)=8*2.585≈20.68, new_mastery≈65
        // round to nearest integer: 65
        assertEquals(65, r3.mastery());
        assertEquals(3, r3.streak());
        assertEquals(3, r3.intervalIndex()); // 2+1=3 → 7天
        assertEquals(7, r3.reviewIntervalDays());
    }

    @Test
    @DisplayName("答错后间隔回退2档且触发薄弱标识")
    void testOnAnswer_WrongAnswer_RollbackAndWeak() {
        // 当前状态：mastery=50, streak=2, error_count=2, interval_index=3 (7天)
        // 答错难度3：
        //   ℓ = 10 * ((6-3)/3) = 10
        //   new_mastery = 50-10 = 40
        //   new_streak = max(0, 2-1) = 1
        //   new_error_count = 3
        //   new_interval_index = max(0, 3-2) = 1 → 2天
        //   薄弱判定：error_count=3 >= 3 → is_weak=1
        LocalDateTime lastLearned = LocalDateTime.now(ZoneOffset.UTC).minusDays(7);
        UserWordProgress progress = buildProgress(50, 2, 2, 3, 0, lastLearned);
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(progress);

        MasteryResult result = masteryService.onAnswer(USER_ID, WORD_ID, false, 3);

        assertEquals(40, result.mastery());
        assertEquals(1, result.streak()); // streak-1=1
        assertEquals(3, result.errorCount()); // 2+1=3
        assertEquals(1, result.intervalIndex()); // 3-2=1
        assertEquals(2, result.reviewIntervalDays());
        assertEquals(1, result.isWeak()); // error_count>=3 触发薄弱
    }

    @Test
    @DisplayName("T5: 难度1答对最小增益 - mastery≈52.67→53")
    void testOnAnswer_MinGainDifficulty1() {
        LocalDateTime lastLearned = LocalDateTime.now(ZoneOffset.UTC).minusDays(4); // 4天前，index=2（4天），无逾期
        UserWordProgress progress = buildProgress(50, 0, 0, 2, 0, lastLearned);
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(progress);

        MasteryResult result = masteryService.onAnswer(USER_ID, WORD_ID, true, 1);

        // g = 8 * (1/3) * (1+log2(1)) = 8 * 0.333 * 1 = 2.67
        // new_mastery = 50 + 2.67 ≈ 53
        assertEquals(53, result.mastery());
    }

    @Test
    @DisplayName("T6: 难度5答错最小损失 - mastery≈46.67→47")
    void testOnAnswer_MinLossDifficulty5() {
        LocalDateTime lastLearned = LocalDateTime.now(ZoneOffset.UTC).minusDays(4);
        UserWordProgress progress = buildProgress(50, 0, 0, 2, 0, lastLearned);
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(progress);

        MasteryResult result = masteryService.onAnswer(USER_ID, WORD_ID, false, 5);

        // ℓ = 10 * ((6-5)/3) = 10 * 0.333 = 3.33
        // new_mastery = 50 - 3.33 ≈ 47
        assertEquals(47, result.mastery());
    }

    @Test
    @DisplayName("T14/T15: 时间衰减计算正确")
    void testOnAnswer_TimeDecay() {
        // T14: 逾期10天，index=2(4天)，答对难度3
        // overdue_days = 14-4 = 10, decay = 10*0.5=5, m̃=50-5=45
        // g=8*1*1=8, new_mastery=45+8=53
        LocalDateTime lastLearned = LocalDateTime.now(ZoneOffset.UTC).minusDays(14);
        UserWordProgress progress = buildProgress(50, 0, 0, 2, 0, lastLearned);
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(progress);

        MasteryResult r1 = masteryService.onAnswer(USER_ID, WORD_ID, true, 3);
        assertEquals(53, r1.mastery());
        assertEquals(5.0, r1.timeDecayApplied());

        // T15: 逾期100天，index=2(4天)，答对难度3
        // overdue_days=104-4=100, decay=100*0.5=50, m̃=max(0,50-50)=0
        // g=8*1*1=8, new_mastery=0+8=8
        LocalDateTime lastLearned2 = LocalDateTime.now(ZoneOffset.UTC).minusDays(104);
        UserWordProgress progress2 = buildProgress(50, 0, 0, 2, 0, lastLearned2);
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(progress2);

        MasteryResult r2 = masteryService.onAnswer(USER_ID, WORD_ID, true, 3);
        assertEquals(8, r2.mastery());
        assertEquals(50.0, r2.timeDecayApplied());
    }

    @Test
    @DisplayName("T16: 严重逾期答错后掌握度为0")
    void testOnAnswer_SevereOverdueWrongAnswer_ZeroMastery() {
        // overdue_days=1000-4=996, decay=996*0.5=498, m̃=max(0,50-498)=0
        // ℓ=10*1=10, new_mastery=max(0,0-10)=0
        LocalDateTime lastLearned = LocalDateTime.now(ZoneOffset.UTC).minusDays(1000);
        UserWordProgress progress = buildProgress(50, 0, 0, 2, 0, lastLearned);
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(progress);

        MasteryResult result = masteryService.onAnswer(USER_ID, WORD_ID, false, 3);
        assertEquals(0, result.mastery());
    }

    @Test
    @DisplayName("间隔封顶30天：最高档答对保持30天")
    void testOnAnswer_IntervalCapAt30() {
        LocalDateTime lastLearned = LocalDateTime.now(ZoneOffset.UTC).minusDays(30);
        UserWordProgress progress = buildProgress(80, 4, 0, 4, 0, lastLearned); // index=4 (15天)
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(progress);

        // 答对：index从4→5（30天）
        MasteryResult r1 = masteryService.onAnswer(USER_ID, WORD_ID, true, 3);
        assertEquals(5, r1.intervalIndex());
        assertEquals(30, r1.reviewIntervalDays());

        // 继续答对：index=5 已是最高，保持5
        UserWordProgress progress2 = buildProgress(90, 5, 0, 5, 0, LocalDateTime.now(ZoneOffset.UTC).minusDays(30));
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(progress2);
        MasteryResult r2 = masteryService.onAnswer(USER_ID, WORD_ID, true, 3);
        assertEquals(5, r2.intervalIndex());
        assertEquals(30, r2.reviewIntervalDays());
    }

    @Test
    @DisplayName("T17/T18/T19: streak同步规则")
    void testOnAnswer_StreakSync() {
        // T17: 答对 streak+1
        LocalDateTime lastLearned = LocalDateTime.now(ZoneOffset.UTC).minusDays(1);
        UserWordProgress p1 = buildProgress(50, 5, 0, 0, 0, lastLearned);
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(p1);
        MasteryResult r1 = masteryService.onAnswer(USER_ID, WORD_ID, true, 3);
        assertEquals(6, r1.streak());

        // T18: 答错 streak>0 减1
        UserWordProgress p2 = buildProgress(50, 5, 0, 0, 0, lastLearned);
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(p2);
        MasteryResult r2 = masteryService.onAnswer(USER_ID, WORD_ID, false, 3);
        assertEquals(4, r2.streak());

        // T19: 答错 streak=0 保持0
        UserWordProgress p3 = buildProgress(50, 0, 0, 0, 0, lastLearned);
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(p3);
        MasteryResult r3 = masteryService.onAnswer(USER_ID, WORD_ID, false, 3);
        assertEquals(0, r3.streak());
    }

    @Test
    @DisplayName("T24: 薄弱解除 - 掌握度≥50时解除并重置error_count")
    void testOnAnswer_WeakRelease() {
        // 当前状态：is_weak=1, mastery=45, error_count=5, streak=0, index=3
        // 答对难度3：
        //   无逾期（7天前学的，index=3→7天）
        //   g=8*1*1=8, new_mastery=53 ≥50
        //   4a解除：is_weak=0, error_count重置为0
        LocalDateTime lastLearned = LocalDateTime.now(ZoneOffset.UTC).minusDays(7);
        UserWordProgress progress = buildProgress(45, 0, 5, 3, 1, lastLearned);
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(progress);

        MasteryResult result = masteryService.onAnswer(USER_ID, WORD_ID, true, 3);

        assertEquals(53, result.mastery());
        assertEquals(0, result.isWeak()); // 解除薄弱
        assertEquals(0, result.errorCount()); // 重置错误计数！
    }

    @Test
    @DisplayName("T25: 薄弱未达解除线则保持薄弱")
    void testOnAnswer_WeakNotReleased() {
        // 当前：is_weak=1, mastery=40, error_count=5
        // 答对难度1（简单题增益小）：g=8*(1/3)*1≈2.67, new_mastery≈43 < 50
        LocalDateTime lastLearned = LocalDateTime.now(ZoneOffset.UTC).minusDays(7);
        UserWordProgress progress = buildProgress(40, 0, 5, 3, 1, lastLearned);
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(progress);

        MasteryResult result = masteryService.onAnswer(USER_ID, WORD_ID, true, 1);

        assertTrue(result.mastery() < 50);
        assertEquals(1, result.isWeak()); // 未解除，保持薄弱
        assertEquals(5, result.errorCount()); // 答对不变
    }

    @Test
    @DisplayName("T23: 掌握度<30触发薄弱")
    void testOnAnswer_LowMasteryTriggersWeak() {
        // 当前：is_weak=0, mastery=35, error_count=0
        // 答错难度1：ℓ=10*((6-1)/3)≈16.67, new_mastery≈18 < 30
        LocalDateTime lastLearned = LocalDateTime.now(ZoneOffset.UTC).minusDays(2);
        UserWordProgress progress = buildProgress(35, 1, 0, 1, 0, lastLearned);
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(progress);

        MasteryResult result = masteryService.onAnswer(USER_ID, WORD_ID, false, 1);

        assertTrue(result.mastery() < 30);
        assertEquals(1, result.isWeak()); // 掌握度<30触发薄弱
    }

    @Test
    @DisplayName("T7/T8/T9/T10: 非边界必升/必降自洽性")
    void testOnAnswer_SelfConsistency() {
        LocalDateTime lastLearned = LocalDateTime.now(ZoneOffset.UTC).minusDays(2); // 无逾期

        // T7: 难度1答对必升
        UserWordProgress p1 = buildProgress(50, 0, 0, 1, 0, lastLearned);
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(p1);
        MasteryResult r1 = masteryService.onAnswer(USER_ID, WORD_ID, true, 1);
        assertTrue(r1.mastery() > 50);

        // T8: 难度5答对必升
        UserWordProgress p2 = buildProgress(50, 0, 0, 1, 0, lastLearned);
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(p2);
        MasteryResult r2 = masteryService.onAnswer(USER_ID, WORD_ID, true, 5);
        assertTrue(r2.mastery() > 50);

        // T9: 难度1答错必降
        UserWordProgress p3 = buildProgress(50, 0, 0, 1, 0, lastLearned);
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(p3);
        MasteryResult r3 = masteryService.onAnswer(USER_ID, WORD_ID, false, 1);
        assertTrue(r3.mastery() < 50);

        // T10: 难度5答错必降
        UserWordProgress p4 = buildProgress(50, 0, 0, 1, 0, lastLearned);
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(p4);
        MasteryResult r4 = masteryService.onAnswer(USER_ID, WORD_ID, false, 5);
        assertTrue(r4.mastery() < 50);
    }

    @Test
    @DisplayName("场景A: 连续全对（难度3）验证掌握度和间隔前进")
    void testOnAnswer_ScenarioA_AllCorrect() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        // 首次学习后状态: mastery=20, index=0
        // 第1次答对: 20→28, index=1
        UserWordProgress p1 = buildProgress(20, 0, 0, 0, 0, now.minusDays(1));
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(p1);
        MasteryResult r1 = masteryService.onAnswer(USER_ID, WORD_ID, true, 3);
        assertEquals(28, r1.mastery());
        assertEquals(1, r1.intervalIndex());

        // 第2次答对: 28→44, index=2
        UserWordProgress p2 = buildProgress(28, 1, 0, 1, 0, now.minusDays(2));
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(p2);
        MasteryResult r2 = masteryService.onAnswer(USER_ID, WORD_ID, true, 3);
        assertEquals(44, r2.mastery());
        assertEquals(2, r2.intervalIndex());

        // 第3次答对: 44→65, index=3
        UserWordProgress p3 = buildProgress(44, 2, 0, 2, 0, now.minusDays(4));
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(p3);
        MasteryResult r3 = masteryService.onAnswer(USER_ID, WORD_ID, true, 3);
        assertEquals(65, r3.mastery());
        assertEquals(3, r3.intervalIndex());

        // 第4次答对: streak=3, gain=8*1*(1+log2(4))=8*1*3=24, 65+24=89, index=4
        UserWordProgress p4 = buildProgress(65, 3, 0, 3, 0, now.minusDays(7));
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(p4);
        MasteryResult r4 = masteryService.onAnswer(USER_ID, WORD_ID, true, 3);
        assertEquals(89, r4.mastery());
        assertEquals(4, r4.intervalIndex());

        // 第5次答对: streak=4, gain=8*1*(1+log2(5))=8*1*(1+2.32)=8*3.32≈27, 89+27=116→clamp to 100
        UserWordProgress p5 = buildProgress(89, 4, 0, 4, 0, now.minusDays(15));
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(p5);
        MasteryResult r5 = masteryService.onAnswer(USER_ID, WORD_ID, true, 3);
        assertEquals(100, r5.mastery());
        assertEquals(5, r5.intervalIndex()); // 4+1=5
        assertEquals(30, r5.reviewIntervalDays());
    }

    @Test
    @DisplayName("场景B: 连续全错（难度3）验证掌握度下降和薄弱触发")
    void testOnAnswer_ScenarioB_AllWrong() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        // 首次学习后: mastery=20
        // 第1次答错: ℓ=10*1=10, 20-10=10, error=1, streak=0, is_weak=?
        // 注意：mastery=10 < 30，应该触发薄弱
        UserWordProgress p1 = buildProgress(20, 0, 0, 0, 0, now.minusDays(1));
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(p1);
        MasteryResult r1 = masteryService.onAnswer(USER_ID, WORD_ID, false, 3);
        assertEquals(10, r1.mastery());
        assertEquals(1, r1.errorCount());
        assertEquals(1, r1.isWeak()); // mastery=10 < 30 触发薄弱！

        // 第2次答错: ℓ=10, 10-10=0, error=2, streak=0
        UserWordProgress p2 = buildProgress(10, 0, 1, 0, 1, now.minusDays(1));
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(p2);
        MasteryResult r2 = masteryService.onAnswer(USER_ID, WORD_ID, false, 3);
        assertEquals(0, r2.mastery());
        assertEquals(2, r2.errorCount());
        assertEquals(1, r2.isWeak());

        // 第3次答错: ℓ=10, 0-10→0, error=3, streak=0
        UserWordProgress p3 = buildProgress(0, 0, 2, 0, 1, now.minusDays(1));
        when(userWordProgressMapper.selectByUserIdAndWordId(USER_ID, WORD_ID)).thenReturn(p3);
        MasteryResult r3 = masteryService.onAnswer(USER_ID, WORD_ID, false, 3);
        assertEquals(0, r3.mastery());
        assertEquals(3, r3.errorCount());
        assertEquals(1, r3.isWeak());
    }
}

