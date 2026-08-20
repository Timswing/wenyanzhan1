package com.wenyan.wenyanzhan.service;

import java.time.LocalDate;
import java.util.Map;

public interface StatsAggregationService {

    Map<String, Object> aggregateDaily(LocalDate utcDate);
}
