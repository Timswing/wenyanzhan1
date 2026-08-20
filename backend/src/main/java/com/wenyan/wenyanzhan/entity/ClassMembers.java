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
 * 班级成员
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("class_members")
public class ClassMembers implements Serializable {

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
     * 班级ID
     */
    @TableField("class_id")
    private Long classId;

    /**
     * 入班学号快照
     */
    @TableField("student_number")
    private String studentNumber;

    /**
     * 加入时间
     */
    @TableField("joined_at")
    private LocalDateTime joinedAt;

    /**
     * 退出时间（非空表示已退出）
     */
    @TableField("left_at")
    private LocalDateTime leftAt;

    /**
     * 在籍标识：1-在籍 0-已退出
     */
    @TableField("active_flag")
    private Integer activeFlag;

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
