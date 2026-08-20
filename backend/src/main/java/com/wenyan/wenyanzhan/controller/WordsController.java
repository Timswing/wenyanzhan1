package com.wenyan.wenyanzhan.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.dto.LearnResult;
import com.wenyan.wenyanzhan.dto.request.PageQuery;
import com.wenyan.wenyanzhan.dto.response.PageResult;
import com.wenyan.wenyanzhan.entity.WordMeanings;
import com.wenyan.wenyanzhan.entity.Words;
import com.wenyan.wenyanzhan.service.LearningFlowService;
import com.wenyan.wenyanzhan.service.WordMeaningsService;
import com.wenyan.wenyanzhan.service.WordsService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 词条控制器
 * 前端：GET /words/search, GET /words/{id}, POST /words/{id}/learn
 */
@RestController
@RequestMapping("/api/words")
@RequiredArgsConstructor
public class WordsController {

    private final WordsService wordsService;
    private final WordMeaningsService wordMeaningsService;
    private final LearningFlowService learningFlowService;

    /**
     * 搜索词条（分页）
     * 前端：GET /words/search?page=&page_size=&keyword=&part_of_speech=&unit_id=
     */
    @GetMapping("/search")
    public ApiResponse<PageResult<Words>> search(
            PageQuery query,
            @RequestParam(required = false) String partOfSpeech,
            @RequestParam(required = false) Long unitId,
            @RequestParam(required = false) Integer status) {
        Page<Words> p = new Page<>(query.getPage(), query.getPageSize());
        // partOfSpeech（前端）映射 wordType（后端）：shi=1实词, xu=2虚词
        Integer wordType = null;
        if ("shi".equals(partOfSpeech)) wordType = 1;
        else if ("xu".equals(partOfSpeech)) wordType = 2;
        if (status == null) status = 1; // 默认仅查已发布词条
        IPage<Words> r = wordsService.selectPageWithCondition(p, wordType, unitId, status, query.getKeyword());
        // 批量嵌套义项，避免 N+1
        List<Words> records = r.getRecords();
        if (records != null && !records.isEmpty()) {
            Set<Long> wids = records.stream()
                    .map(Words::getId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            if (!wids.isEmpty()) {
                Map<Long, List<WordMeanings>> group = wordMeaningsService
                        .list(Wrappers.<WordMeanings>lambdaQuery()
                                .in(WordMeanings::getWordId, wids)
                                .orderByAsc(WordMeanings::getMeaningSeq))
                        .stream()
                        .collect(Collectors.groupingBy(WordMeanings::getWordId));
                records.forEach(w -> w.setMeanings(group.get(w.getId())));
            }
        }
        return ApiResponse.success(PageResult.fromPage(r));
    }

    /**
     * 词条详情（嵌套返回义项数组 meanings）
     * 前端：GET /words/{id}
     */
    @GetMapping("/{id}")
    public ApiResponse<Words> getById(@PathVariable Long id) {
        Words w = wordsService.getById(id);
        if (w != null) {
            List<WordMeanings> meanings = wordMeaningsService.selectByWordId(id);
            w.setMeanings(meanings);
        }
        return ApiResponse.success(w);
    }

    /**
     * 标记词条已学（接入掌握度算法 + 事件埋点）
     * 首次学习：初始化进度（mastery=20, interval=1天, learn_count=1）
     * 已存在：仅 learn_count+1、last_learned_at=now，不改变掌握度
     * 前端：POST /words/{id}/learn
     */
    @PostMapping("/{id}/learn")
    public ApiResponse<LearnResult> markLearned(@PathVariable Long id, HttpServletRequest httpRequest) {
        Object userIdAttribute = httpRequest.getAttribute("userId");
        Long userId = userIdAttribute instanceof Number number ? number.longValue() : 1L;
        String requestId = httpRequest.getHeader("X-Request-Id");

        LearnResult result = learningFlowService.learnWord(userId, id, requestId);
        return ApiResponse.success(result, "已记录学习");
    }

    /* ---------- 原有接口保留，路径兼容（Result→ApiResponse，getPageNum→getPage）---------- */
    @Deprecated
    @GetMapping("/page")
    public ApiResponse<PageResult<Words>> pageOld(
            PageQuery query, Integer wordType, Long unitId, Integer status) {
        Page<Words> p = new Page<>(query.getPage(), query.getPageSize());
        IPage<Words> r = wordsService.selectPageWithCondition(p, wordType, unitId, status, query.getKeyword());
        return ApiResponse.success(PageResult.fromPage(r));
    }

    @GetMapping("/unit/{unitId}")
    public ApiResponse<List<Words>> selectByUnitId(@PathVariable Long unitId) {
        return ApiResponse.success(wordsService.selectByUnitId(unitId));
    }

    @GetMapping("/type/{wordType}")
    public ApiResponse<List<Words>> selectByWordType(@PathVariable Integer wordType) {
        return ApiResponse.success(wordsService.selectByWordType(wordType));
    }

    @GetMapping("/count/unit/{unitId}")
    public ApiResponse<Integer> countByUnitId(@PathVariable Long unitId) {
        return ApiResponse.success(wordsService.countByUnitId(unitId));
    }

    @PostMapping
    public ApiResponse<Long> save(@RequestBody Words entity) {
        wordsService.save(entity);
        return ApiResponse.success(entity.getId());
    }

    @PutMapping
    public ApiResponse<Void> update(@RequestBody Words entity) {
        wordsService.updateById(entity);
        return ApiResponse.success();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        wordsService.softDeleteById(id);
        return ApiResponse.success();
    }
}
