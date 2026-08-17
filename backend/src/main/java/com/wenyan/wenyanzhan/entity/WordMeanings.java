package com.wenyan.wenyanzhan.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * 词条义项
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("word_meanings")
public class WordMeanings implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 义项ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 所属词条ID
     */
    @TableField("word_id")
    private Long wordId;

    /**
     * 义项顺序
     */
    @TableField("meaning_seq")
    private Integer meaningSeq;

    /**
     * 义项释义
     */
    @TableField("meaning")
    private String meaning;

    /**
     * 例句原文
     */
    @TableField("example")
    private String example;

    /**
     * 例句译文
     */
    @TableField("translation")
    private String translation;

    /**
     * 出处（篇目/作者）
     */
    @TableField("source")
    private String source;

    /**
     * 标签：通假,古今异义,词类活用,一词多义,偏义复词
     */
    @TableField("meaning_tag")
    private String meaningTag;

    /**
     * 创建时间
     */
    @TableField("created_at")
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @TableField("updated_at")
    private LocalDateTime updatedAt;

    /**
     * JSON 序列化：把 meaning_tag 的逗号分隔字符串拆成 tags 数组（学生端展示用）
     */
    @JsonProperty("tags")
    public List<String> getTags() {
        if (meaningTag == null || meaningTag.isBlank()) return Collections.emptyList();
        return Arrays.stream(meaningTag.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
