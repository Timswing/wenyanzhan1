package com.wenyan.wenyanzhan.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 文言词条
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("words")
public class Words implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 词条ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 文言文字词
     */
    @TableField("word")
    private String word;

    /**
     * 读音（多音字如 被[bèi/pī]）
     */
    @TableField("pinyin")
    private String pinyin;

    /**
     * 词条类型：1-实词 2-虚词
     */
    @TableField("word_type")
    private Integer wordType;

    /**
     * 词性：名/动/形/介/连/助
     */
    @TableField("part_of_speech")
    private String partOfSpeech;

    /**
     * 关联学习单元ID
     */
    @TableField("unit_id")
    private Long unitId;

    /**
     * 状态：0-草稿 1-发布 2-下线
     */
    @TableField("status")
    private Integer status;

    /**
     * 内容版本号
     */
    @TableField("content_version")
    private Integer contentVersion;

    /**
     * 请求ID（幂等）
     */
    @TableField("request_id")
    private String requestId;

    /**
     * 义项列表（非持久化，详情接口 LEFT JOIN 后填充）
     */
    @TableField(exist = false)
    private java.util.List<com.wenyan.wenyanzhan.entity.WordMeanings> meanings;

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
}
