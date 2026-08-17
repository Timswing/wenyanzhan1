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
 * 登录会话
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("auth_sessions")
public class AuthSessions implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 用户ID
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 访问令牌哈希
     */
    @TableField("access_token_hash")
    private String accessTokenHash;

    /**
     * 刷新令牌哈希
     */
    @TableField("refresh_token_hash")
    private String refreshTokenHash;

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

    /**
     * 幂等键
     */
    @TableField("request_id")
    private String requestId;
}
