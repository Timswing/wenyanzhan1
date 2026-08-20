package com.wenyan.wenyanzhan.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.common.BusinessException;
import com.wenyan.wenyanzhan.common.ApiResultCode;
import com.wenyan.wenyanzhan.dto.request.BaseRequest;
import com.wenyan.wenyanzhan.dto.request.QuestionSaveRequest;
import com.wenyan.wenyanzhan.dto.response.PageResult;
import com.wenyan.wenyanzhan.entity.QuestionOptions;
import com.wenyan.wenyanzhan.entity.Questions;
import com.wenyan.wenyanzhan.mapper.QuestionOptionsMapper;
import com.wenyan.wenyanzhan.service.QuestionOptionsService;
import com.wenyan.wenyanzhan.service.QuestionsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 题目控制器
 */
@RestController
@RequestMapping("/api/questions")
@RequiredArgsConstructor
public class QuestionsController {

    private final QuestionsService questionsService;
    private final QuestionOptionsService questionOptionsService;
    private final QuestionOptionsMapper questionOptionsMapper;

    /**
     * 分页查询题目
     */
    @GetMapping("/page")
    public ApiResponse<PageResult<Questions>> page(BaseRequest request,
                                              Long bankId,
                                              Long unitId,
                                              String questionType,
                                              Integer difficulty,
                                              Integer status) {
        Page<Questions> page = new Page<>(request.getPage(), request.getPageSize());
        IPage<Questions> result = questionsService.selectPageWithCondition(page, bankId, unitId, questionType, difficulty, status);
        return ApiResponse.success(PageResult.fromPage(result));
    }

    /**
     * 根据ID查询题目（附带选项列表）
     */
    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> getById(@PathVariable Long id) {
        Questions q = questionsService.getById(id);
        if (q == null) {
            throw new BusinessException(ApiResultCode.NOT_FOUND);
        }
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("id", q.getId());
        resp.put("bank_id", q.getBankId());
        resp.put("unit_id", q.getUnitId());
        resp.put("article_id", q.getArticleId());
        resp.put("knowledge_point_id", q.getKnowledgePointId());
        resp.put("question_type", q.getQuestionType());
        resp.put("answer_type", q.getAnswerType());
        resp.put("stem", q.getStem());
        resp.put("answer", q.getAnswer());
        resp.put("answer_regex", q.getAnswerRegex());
        resp.put("answer_key", q.getAnswerKey());
        resp.put("analysis", q.getAnalysis());
        resp.put("difficulty", q.getDifficulty());
        resp.put("status", q.getStatus());
        resp.put("content_version", q.getContentVersion());
        resp.put("options", questionOptionsService.selectByQuestionIdOrderBySequence(id));
        return ApiResponse.success(resp);
    }

    /**
     * 根据题库查询题目
     */
    @GetMapping("/bank/{bankId}")
    public ApiResponse<List<Questions>> listByBankId(@PathVariable Long bankId) {
        return ApiResponse.success(questionsService.selectByBankId(bankId));
    }

    /**
     * 根据单元查询题目
     */
    @GetMapping("/unit/{unitId}")
    public ApiResponse<List<Questions>> listByUnitId(@PathVariable Long unitId) {
        return ApiResponse.success(questionsService.selectByUnitId(unitId));
    }

    /**
     * 根据题型查询题目
     */
    @GetMapping("/type/{questionType}")
    public ApiResponse<List<Questions>> listByQuestionType(@PathVariable String questionType) {
        return ApiResponse.success(questionsService.selectByQuestionType(questionType));
    }

    /**
     * 统计题库题目数
     */
    @GetMapping("/count/bank/{bankId}")
    public ApiResponse<Integer> countByBankId(@PathVariable Long bankId) {
        return ApiResponse.success(questionsService.countByBankId(bankId));
    }

    /**
     * 新增题目（含可选选项）
     */
    @PostMapping
    public ApiResponse<Long> save(@RequestBody QuestionSaveRequest req) {
        if (req.getStem() == null || req.getStem().isBlank()) {
            throw new BusinessException(ApiResultCode.PARAM_INVALID.getCode(), "题干不能为空");
        }
        Questions entity = toEntity(req);
        entity.setStatus(req.getStatus() == null ? 0 : req.getStatus());
        entity.setContentVersion(1);
        entity.setRequestId("q-" + java.util.UUID.randomUUID());
        entity.setCreatedAt(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());
        questionsService.save(entity);
        if (req.getOptions() != null && !req.getOptions().isEmpty()) {
            saveOptions(entity.getId(), req);
        }
        return ApiResponse.success(entity.getId());
    }

    /**
     * 更新题目（含可选选项，选项传入时整体重建）
     */
    @PutMapping
    public ApiResponse<Void> update(@RequestBody QuestionSaveRequest req) {
        if (req.getId() == null) {
            throw new BusinessException(ApiResultCode.PARAM_INVALID.getCode(), "缺少题目 id");
        }
        Questions entity = toEntity(req);
        entity.setId(req.getId());
        entity.setUpdatedAt(LocalDateTime.now());
        questionsService.updateById(entity);
        if (req.getOptions() != null && !req.getOptions().isEmpty()) {
            questionOptionsMapper.deleteByQuestionId(req.getId());
            saveOptions(req.getId(), req);
        }
        return ApiResponse.success();
    }

    /**
     * 软删除题目
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        questionsService.softDeleteById(id);
        return ApiResponse.success();
    }

    private Questions toEntity(QuestionSaveRequest req) {
        Questions entity = new Questions();
        entity.setBankId(req.getBankId());
        entity.setUnitId(req.getUnitId());
        entity.setArticleId(req.getArticleId());
        entity.setKnowledgePointId(req.getKnowledgePointId());
        entity.setQuestionType(req.getQuestionType());
        entity.setAnswerType(req.getAnswerType());
        entity.setStem(req.getStem());
        entity.setAnswer(req.getAnswer());
        entity.setAnswerRegex(req.getAnswerRegex());
        entity.setAnswerKey(req.getAnswerKey());
        entity.setAnalysis(req.getAnalysis());
        entity.setDifficulty(req.getDifficulty());
        entity.setStatus(req.getStatus());
        return entity;
    }

    private void saveOptions(Long questionId, QuestionSaveRequest req) {
        List<QuestionOptions> options = new ArrayList<>();
        List<QuestionSaveRequest.OptionDraft> drafts = req.getOptions();
        for (int i = 0; i < drafts.size(); i++) {
            QuestionSaveRequest.OptionDraft d = drafts.get(i);
            if (d == null || d.getText() == null || d.getText().isBlank()) {
                continue;
            }
            QuestionOptions o = new QuestionOptions();
            o.setQuestionId(questionId);
            o.setSequence(i);
            o.setOptionText(d.getText().trim());
            o.setIsCorrect(Boolean.TRUE.equals(Integer.valueOf(1).equals(d.getIsCorrect())) ? 1 : 0);
            o.setContentVersion(1);
            o.setCreatedAt(LocalDateTime.now());
            options.add(o);
        }
        if (!options.isEmpty()) {
            questionOptionsMapper.insertBatch(options);
        }
    }
}
