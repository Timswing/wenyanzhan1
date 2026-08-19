package com.wenyan.wenyanzhan.dto.response;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 背诵会话响应（POST /api/recitation/sessions）
 */
@Data
public class RecitationSessionDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long sessionId;
    private Long articleId;
    private List<SentenceItem> sentences;

    @Data
    public static class SentenceItem implements Serializable {
        private static final long serialVersionUID = 1L;
        private Long sentenceId;
        private Integer sequence;
        private String originalText;
        private String translation;
        /** 命中挖空规则时的挖空题面，未命中为 null */
        private ClozeItem cloze;
    }

    @Data
    public static class ClozeItem implements Serializable {
        private static final long serialVersionUID = 1L;
        private Long ruleId;
        /** 挖空类型 cloze_type */
        private Integer type;
        /** 原文把答案替换为 ____ 后的题面 */
        private String blankText;
        private String hint;
    }
}