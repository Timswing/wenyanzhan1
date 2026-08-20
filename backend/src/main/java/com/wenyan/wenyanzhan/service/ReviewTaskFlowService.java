package com.wenyan.wenyanzhan.service;

import com.wenyan.wenyanzhan.dto.request.ReviewAnswerRequest;
import com.wenyan.wenyanzhan.dto.response.ReviewAnswerResult;
import com.wenyan.wenyanzhan.dto.response.ReviewGenerationSummary;
import com.wenyan.wenyanzhan.entity.ReviewTasks;

import java.util.List;

public interface ReviewTaskFlowService {

    List<ReviewTasks> refreshTasks(Long userId);

    ReviewGenerationSummary generateTasksForAllDueUsers();

    ReviewAnswerResult answerTask(Long userId, Long taskId, ReviewAnswerRequest request);
}
