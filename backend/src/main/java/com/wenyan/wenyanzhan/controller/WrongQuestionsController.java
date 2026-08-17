package com.wenyan.wenyanzhan.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.dto.request.BaseRequest;
import com.wenyan.wenyanzhan.dto.response.PageResult;
import com.wenyan.wenyanzhan.dto.response.WrongQuestionVO;
import com.wenyan.wenyanzhan.entity.Questions;
import com.wenyan.wenyanzhan.entity.WrongQuestions;
import com.wenyan.wenyanzhan.service.QuestionsService;
import com.wenyan.wenyanzhan.service.WrongQuestionsService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 错题控制器
 * 前端：GET /wrong-questions/list（关联题目内容）
 */
@RestController
@RequestMapping("/api/wrong-questions")
@RequiredArgsConstructor
public class WrongQuestionsController {

    private final WrongQuestionsService wrongQuestionsService;
    private final QuestionsService questionsService;

    /**
     * 查询当前用户错题列表 — LEFT JOIN 返回题干/选项/解析
     * 前端：GET /wrong-questions/list
     */
    @GetMapping("/list")
    public ApiResponse<List<WrongQuestionVO>> listWithQuestions(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (userId == null) userId = 1L;
        List<WrongQuestions> wrongs = wrongQuestionsService.selectByUserIdOrderByLastWrongAtDesc(userId);

        Set<Long> qids = wrongs.stream()
                .map(WrongQuestions::getQuestionId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, Questions> qMap = qids.isEmpty() ? Map.of()
                : questionsService.listByIds(qids).stream()
                        .collect(Collectors.toMap(Questions::getId, Function.identity()));

        List<WrongQuestionVO> vos = new ArrayList<>(wrongs.size());
        for (WrongQuestions w : wrongs) {
            WrongQuestionVO vo = new WrongQuestionVO();
            vo.setId(w.getId());
            vo.setQuestionId(w.getQuestionId());
            vo.setWrongCount(w.getWrongCount());
            vo.setCorrectCount(w.getCorrectCount());
            vo.setIsConsolidated(w.getIsConsolidated());
            vo.setLastWrongAt(w.getLastWrongAt());
            vo.setCreatedAt(w.getCreatedAt());
            Questions q = qMap.get(w.getQuestionId());
            if (q != null) {
                vo.setQuestionContent(q.getStem());
                vo.setQuestionType(q.getQuestionType());
                vo.setOptions(q.getAnswer()); // 暂无独立选项表，先占位
                vo.setCorrectAnswer(q.getAnswer());
                vo.setAnalysis(q.getAnalysis());
            }
            vos.add(vo);
        }
        return ApiResponse.success(vos);
    }

    /* ============ 其余接口保留 ============ */

    @GetMapping("/page")
    public ApiResponse<PageResult<WrongQuestions>> page(
            BaseRequest request, Integer isConsolidated, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (userId == null) userId = 1L;
        Page<WrongQuestions> p = new Page<>(request.getPage(), request.getPageSize());
        IPage<WrongQuestions> r = wrongQuestionsService.selectPageWithCondition(p, userId, isConsolidated);
        return ApiResponse.success(PageResult.fromPage(r));
    }

    @GetMapping("/count")
    public ApiResponse<Integer> count(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (userId == null) userId = 1L;
        return ApiResponse.success(wrongQuestionsService.countByUserId(userId));
    }

    @GetMapping("/question/{questionId}")
    public ApiResponse<WrongQuestions> getByQuestion(@PathVariable Long questionId, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (userId == null) userId = 1L;
        return ApiResponse.success(wrongQuestionsService.selectByUserIdAndQuestionId(userId, questionId));
    }

    @PostMapping
    public ApiResponse<Void> save(@RequestBody WrongQuestions wq, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (userId == null) userId = 1L;
        wq.setUserId(userId);
        wrongQuestionsService.save(wq);
        return ApiResponse.success();
    }

    @PutMapping("/{id}/consolidated/{isConsolidated}")
    public ApiResponse<Void> updateConsolidated(@PathVariable Long id, @PathVariable Integer isConsolidated) {
        wrongQuestionsService.updateConsolidatedStatus(id, isConsolidated);
        return ApiResponse.success();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        wrongQuestionsService.removeById(id);
        return ApiResponse.success();
    }
}
