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
 * TTS音频
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("tts_assets")
public class TtsAssets implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 音频ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 所属篇目ID
     */
    @TableField("article_id")
    private Long articleId;

    /**
     * 作用范围
     */
    @TableField("scope")
    private Integer scope;

    /**
     * 关联ID
     */
    @TableField("ref_id")
    private Long refId;

    /**
     * 音频地址
     */
    @TableField("audio_url")
    private String audioUrl;

    /**
     * 时长(毫秒)
     */
    @TableField("duration_ms")
    private Integer durationMs;

    /**
     * 发音人
     */
    @TableField("voice")
    private String voice;

    /**
     * 内容哈希
     */
    @TableField("content_hash")
    private String contentHash;

    /**
     * 状态
     */
    @TableField("status")
    private Integer status;

    /**
     * 创建时间
     */
    @TableField("created_at")
    private LocalDateTime createdAt;
}