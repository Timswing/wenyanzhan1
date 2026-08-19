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
 * 用户偏好
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("user_preferences")
public class UserPreferences implements Serializable {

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
     * 字号：1-5
     */
    @TableField("font_size")
    private Integer fontSize;

    /**
     * 主题：light/dark（对应表 VARCHAR 列，默认 'light'）
     */
    @TableField("theme")
    private String theme;

    /**
     * 夜间模式：0-关 1-开
     */
    @TableField("night_mode")
    private Integer nightMode;

    /**
     * 是否跟随系统：0-否 1-是
     */
    @TableField("follow_system")
    private Integer followSystem;

    /**
     * 更新时间
     */
    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
