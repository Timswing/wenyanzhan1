package com.wenyan.wenyanzhan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wenyan.wenyanzhan.dto.response.ClassStudentVO;
import com.wenyan.wenyanzhan.entity.ClassMembers;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 班级成员 Mapper（支持历史追溯：active_flag = 1 表示在籍）
 */
@Mapper
public interface ClassMembersMapper extends BaseMapper<ClassMembers> {

    /**
     * 统计班级在籍人数
     */
    @Select("SELECT COUNT(*) FROM class_members WHERE class_id = #{classId} AND active_flag = 1")
    Long countActiveByClassId(@Param("classId") Long classId);

    /**
     * 查询班级在籍学生名单（关联 users 取姓名），按加入时间升序
     * 字段名与 ClassStudentVO 驼峰一致，配合 map-underscore-to-camel-case 映射
     */
    @Select("""
            SELECT cm.user_id AS student_id,
                   u.student_name AS name,
                   cm.student_number AS student_number
            FROM class_members cm
            JOIN users u ON u.id = cm.user_id
            WHERE cm.class_id = #{classId} AND cm.active_flag = 1
            ORDER BY cm.joined_at ASC, cm.id ASC
            """)
    List<ClassStudentVO> selectActiveStudents(@Param("classId") Long classId);
}