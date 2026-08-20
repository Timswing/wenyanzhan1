package com.wenyan.wenyanzhan.service.impl;

import com.wenyan.wenyanzhan.mapper.StatsAggregationMapper;
import com.wenyan.wenyanzhan.service.StatsAggregationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class StatsAggregationServiceImpl implements StatsAggregationService {

    private final StatsAggregationMapper mapper;

    @Override
    public Map<String, Object> aggregateDaily(LocalDate utcDate) {
        LocalDateTime startAt = utcDate.atStartOfDay();
        LocalDateTime endAt = utcDate.plusDays(1).atStartOfDay();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("utc_date", utcDate.toString());
        result.put("class_metrics", mapper.selectClassDailyMetrics(startAt, endAt));
        result.put("weak_words_top20", mapper.selectWeakWordsTop20());
        return result;
    }
}
