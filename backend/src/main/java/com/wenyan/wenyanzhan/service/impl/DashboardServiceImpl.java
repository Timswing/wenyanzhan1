package com.wenyan.wenyanzhan.service.impl;

import com.wenyan.wenyanzhan.config.MasteryProperties;
import com.wenyan.wenyanzhan.dto.response.DashboardSummary;
import com.wenyan.wenyanzhan.mapper.LearningEventsMapper;
import com.wenyan.wenyanzhan.mapper.ReviewTasksMapper;
import com.wenyan.wenyanzhan.mapper.UserWordProgressMapper;
import com.wenyan.wenyanzhan.mapper.WordsMapper;
import com.wenyan.wenyanzhan.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final ReviewTasksMapper reviewTasksMapper;
    private final LearningEventsMapper learningEventsMapper;
    private final UserWordProgressMapper userWordProgressMapper;
    private final WordsMapper wordsMapper;
    private final MasteryProperties masteryProperties;

    @Override
    public DashboardSummary getDashboard(Long userId) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        LocalDateTime startAt = today.atStartOfDay();
        LocalDateTime endAt = today.plusDays(1).atStartOfDay();

        int todayDueCount = reviewTasksMapper.countDueByEndOfDay(
                userId, endAt.minusNanos(1));
        int todayLearnedWords = learningEventsMapper.countDistinctLearnedWords(
                userId, startAt, endAt);
        int masteredWords = userWordProgressMapper.countByUserIdAndMasteryAtLeast(
                userId, masteryProperties.getMasteredThreshold());
        int totalWords = wordsMapper.countPublished();
        int streakDays = calculateStreak(
                learningEventsMapper.selectActiveDates(userId, today.minusDays(89).atStartOfDay()),
                today);

        return new DashboardSummary(
                todayDueCount,
                todayLearnedWords,
                masteredWords,
                totalWords,
                streakDays);
    }

    private int calculateStreak(List<LocalDate> activeDates, LocalDate today) {
        Set<LocalDate> dates = new HashSet<>(activeDates);
        LocalDate cursor;
        if (dates.contains(today)) {
            cursor = today;
        } else if (dates.contains(today.minusDays(1))) {
            cursor = today.minusDays(1);
        } else {
            return 0;
        }

        int streak = 0;
        while (streak < 90 && dates.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }
}
