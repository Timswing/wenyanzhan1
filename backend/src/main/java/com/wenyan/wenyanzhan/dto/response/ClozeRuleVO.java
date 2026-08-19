package com.wenyan.wenyanzhan.dto.response;

import lombok.Data;

import java.io.Serializable;

@Data
public class ClozeRuleVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long articleId;
    private Long sentenceId;
    /** 冗余句子原文（join article_sentences） */
    private String sentenceText;
    private Integer clozeType;
    private String position;
    private String answer;
    private String hint;
    private Integer status;
    private Integer contentVersion;
}