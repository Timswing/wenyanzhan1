package com.wenyan.wenyanzhan.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.common.ApiResultCode;
import com.wenyan.wenyanzhan.common.BusinessException;
import com.wenyan.wenyanzhan.dto.response.ClozeRuleVO;
import com.wenyan.wenyanzhan.entity.ArticleClozeRules;
import com.wenyan.wenyanzhan.entity.ArticleSentences;
import com.wenyan.wenyanzhan.mapper.ArticleClozeRulesMapper;
import com.wenyan.wenyanzhan.service.ArticleSentencesService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 挖空规则 CRUD（/api/cloze-rules）。
 */
@RestController
@RequestMapping("/api/cloze-rules")
@RequiredArgsConstructor
public class ClozeRulesController {

    private final ArticleClozeRulesMapper articleClozeRulesMapper;
    private final ArticleSentencesService articleSentencesService;

    @GetMapping
    public ApiResponse<Map<String, Object>> list(@RequestParam(required = false) Long articleId,
                                                 @RequestParam(required = false, defaultValue = "1") Long page,
                                                 @RequestParam(required = false, defaultValue = "20") Long size) {
        Page<ArticleClozeRules> p = new Page<>(page, size);
        LambdaQueryWrapper<ArticleClozeRules> w = new LambdaQueryWrapper<>();
        w.eq(articleId != null, ArticleClozeRules::getArticleId, articleId)
                .ne(ArticleClozeRules::getStatus, 2)
                .orderByAsc(ArticleClozeRules::getSentenceId)
                .orderByAsc(ArticleClozeRules::getId);
        IPage<ArticleClozeRules> r = articleClozeRulesMapper.selectPage(p, w);

        List<Long> sentenceIds = r.getRecords().stream()
                .map(ArticleClozeRules::getSentenceId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, ArticleSentences> sentMap = sentenceIds.isEmpty() ? Map.of()
                : articleSentencesService.selectByIds(sentenceIds).stream()
                        .collect(Collectors.toMap(ArticleSentences::getId, Function.identity()));

        List<ClozeRuleVO> vos = r.getRecords().stream()
                .map(rule -> toVO(rule, sentMap.get(rule.getSentenceId())))
                .collect(Collectors.toList());

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("records", vos);
        resp.put("total", r.getTotal());
        resp.put("page", page);
        resp.put("size", size);
        return ApiResponse.success(resp);
    }

    @PostMapping
    public ApiResponse<ClozeRuleVO> create(@RequestBody Map<String, Object> body) {
        Long articleId = toLong(body.get("article_id"));
        Long sentenceId = toLong(body.get("sentence_id"));
        Integer clozeType = toInt(body.get("cloze_type"));
        String position = body.get("position") == null ? null : String.valueOf(body.get("position"));
        String answer = body.get("answer") == null ? null : String.valueOf(body.get("answer"));
        String hint = body.get("hint") == null ? null : String.valueOf(body.get("hint"));

        validateClozeType(clozeType);
        if (answer == null || answer.isBlank()) {
            throw new BusinessException(ApiResultCode.PARAM_INVALID.getCode(), "answer 不能为空");
        }
        if (articleId == null || sentenceId == null) {
            throw new BusinessException(ApiResultCode.PARAM_INVALID.getCode(), "缺少 article_id / sentence_id");
        }
        ArticleSentences sent = articleSentencesService.getById(sentenceId);
        if (sent == null || !articleId.equals(sent.getArticleId())) {
            throw new BusinessException(ApiResultCode.PARAM_INVALID.getCode(), "句子不存在或不属于该篇目");
        }

        ArticleClozeRules rule = new ArticleClozeRules();
        rule.setArticleId(articleId);
        rule.setSentenceId(sentenceId);
        rule.setClozeType(clozeType);
        rule.setPosition(position);
        rule.setAnswer(answer);
        rule.setHint(hint);
        rule.setContentVersion(1);
        rule.setStatus(1);
        rule.setCreatedAt(LocalDateTime.now());
        rule.setUpdatedAt(LocalDateTime.now());
        articleClozeRulesMapper.insert(rule);

        return ApiResponse.success(toVO(rule, sent), "创建成功");
    }

    @PutMapping("/{id}")
    public ApiResponse<ClozeRuleVO> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        ArticleClozeRules rule = articleClozeRulesMapper.selectById(id);
        if (rule == null) {
            throw new BusinessException(ApiResultCode.NOT_FOUND);
        }
        if (body.containsKey("article_id")) rule.setArticleId(toLong(body.get("article_id")));
        if (body.containsKey("sentence_id")) rule.setSentenceId(toLong(body.get("sentence_id")));
        if (body.containsKey("cloze_type")) {
            validateClozeType(toInt(body.get("cloze_type")));
            rule.setClozeType(toInt(body.get("cloze_type")));
        }
        if (body.containsKey("position")) {
            rule.setPosition(body.get("position") == null ? null : String.valueOf(body.get("position")));
        }
        if (body.containsKey("answer")) {
            String answer = body.get("answer") == null ? null : String.valueOf(body.get("answer"));
            if (answer == null || answer.isBlank()) {
                throw new BusinessException(ApiResultCode.PARAM_INVALID.getCode(), "answer 不能为空");
            }
            rule.setAnswer(answer);
        }
        if (body.containsKey("hint")) {
            rule.setHint(body.get("hint") == null ? null : String.valueOf(body.get("hint")));
        }
        rule.setStatus(1);
        rule.setContentVersion(rule.getContentVersion() == null ? 1 : rule.getContentVersion() + 1);
        rule.setUpdatedAt(LocalDateTime.now());
        articleClozeRulesMapper.updateById(rule);

        ArticleSentences sent = rule.getSentenceId() == null ? null : articleSentencesService.getById(rule.getSentenceId());
        return ApiResponse.success(toVO(rule, sent), "更新成功");
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        ArticleClozeRules rule = articleClozeRulesMapper.selectById(id);
        if (rule == null) {
            throw new BusinessException(ApiResultCode.NOT_FOUND);
        }
        rule.setStatus(2);
        rule.setUpdatedAt(LocalDateTime.now());
        articleClozeRulesMapper.updateById(rule);
        return ApiResponse.success(null, "已删除");
    }

    private void validateClozeType(Integer clozeType) {
        if (clozeType == null || (clozeType != 1 && clozeType != 2 && clozeType != 3)) {
            throw new BusinessException(ApiResultCode.PARAM_INVALID.getCode(), "cloze_type 非法");
        }
    }

    private ClozeRuleVO toVO(ArticleClozeRules rule, ArticleSentences sent) {
        ClozeRuleVO vo = new ClozeRuleVO();
        vo.setId(rule.getId());
        vo.setArticleId(rule.getArticleId());
        vo.setSentenceId(rule.getSentenceId());
        vo.setSentenceText(sent == null ? null : sent.getOriginalText());
        vo.setClozeType(rule.getClozeType());
        vo.setPosition(rule.getPosition());
        vo.setAnswer(rule.getAnswer());
        vo.setHint(rule.getHint());
        vo.setStatus(rule.getStatus());
        vo.setContentVersion(rule.getContentVersion());
        return vo;
    }

    private Long toLong(Object o) {
        return o instanceof Number n ? n.longValue() : null;
    }

    private Integer toInt(Object o) {
        return o instanceof Number n ? n.intValue() : null;
    }
}