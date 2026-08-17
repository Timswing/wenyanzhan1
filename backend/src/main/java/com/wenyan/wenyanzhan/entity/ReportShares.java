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
 * 报告分享
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("report_shares")
public class ReportShares implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 报告ID
     */
    @TableField("report_id")
    private Long reportId;

    /**
     * 分享令牌哈希
     */
    @TableField("token_hash")
    private String tokenHash;

    /**
     * 隐私级别：1-脱敏 2-自定义
     */
    @TableField("privacy_level")
    private Integer privacyLevel;

    /**
     * 过期时间
     */
    @TableField("expires_at")
    private LocalDateTime expiresAt;

    /**
     * 撤销时间
     */
    @TableField("revoked_at")
    private LocalDateTime revokedAt;

    /**
     * 创建时间
     */
    @TableField("created_at")
    private LocalDateTime createdAt;
}
