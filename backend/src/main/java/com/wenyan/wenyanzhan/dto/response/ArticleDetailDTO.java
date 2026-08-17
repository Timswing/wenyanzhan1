package com.wenyan.wenyanzhan.dto.response;

import com.wenyan.wenyanzhan.entity.ArticleSentences;
import lombok.Data;
import java.io.Serializable;
import java.util.List;
import java.util.stream.Collectors;

@Data
public class ArticleDetailDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String title;
    private String author;
    private String dynasty;
    private String source;
    private String introduction;
    private Integer publishedStatus;

    /** 段落列表，每段内嵌句子列表 */
    private List<SectionVO> sections;

    @Data
    public static class SectionVO implements Serializable {
        private static final long serialVersionUID = 1L;
        private Long sectionId;
        private Integer sectionIndex;
        private String sectionTitle;
        private List<SentenceVO> sentences;
    }

    @Data
    public static class SentenceVO implements Serializable {
        private static final long serialVersionUID = 1L;
        private Long sentenceId;
        private Integer sentenceIndex;
        private String originalText;
        private String translation;
        private String annotation;
    }

    /**
     * 快捷：从 flat 句子列表包装成单段落结构
     */
    public static SectionVO wrapSection(List<ArticleSentences> sentences) {
        SectionVO sec = new SectionVO();
        sec.setSectionId(0L);
        sec.setSectionIndex(1);
        sec.setSectionTitle("正文");
        sec.setSentences(sentences.stream().map(s -> {
            SentenceVO sv = new SentenceVO();
            sv.setSentenceId(s.getId());
            sv.setSentenceIndex(s.getSentenceOrder() != null ? s.getSentenceOrder() : 0);
            sv.setOriginalText(s.getOriginalText());
            sv.setTranslation(s.getTranslation());
            sv.setAnnotation(s.getAnnotation());
            return sv;
        }).collect(Collectors.toList()));
        return sec;
    }
}
