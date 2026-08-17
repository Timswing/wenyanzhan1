package com.wenyan.wenyanzhan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.entity.Users;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface UsersMapper extends BaseMapper<Users> {

    @Select("""
            <script>
            SELECT * FROM users
            <where>
                <if test="role != null">AND role = #{role}</if>
                <if test="studentName != null and studentName != ''">AND student_name LIKE CONCAT('%', #{studentName}, '%')</if>
                <if test="studentNumber != null and studentNumber != ''">AND student_number = #{studentNumber}</if>
            </where>
            ORDER BY id DESC
            </script>
            """)
    IPage<Users> selectPageWithCondition(Page<Users> page, @Param("role") Integer role,
                                         @Param("studentName") String studentName,
                                         @Param("studentNumber") String studentNumber);

    @Select("""
            <script>
            SELECT * FROM users WHERE id IN
            <foreach collection="ids" item="id" open="(" separator="," close=")">
                #{id}
            </foreach>
            </script>
            """)
    List<Users> selectByIds(@Param("ids") List<Long> ids);

    @Select("SELECT * FROM users WHERE role = #{role}")
    List<Users> selectByRole(@Param("role") Integer role);

    /**
     * 根据学号查询用户（登录用）
     */
    @Select("SELECT * FROM users WHERE student_number = #{studentNumber}")
    Users selectByStudentNumber(@Param("studentNumber") String studentNumber);

    @Delete("""
            <script>
            DELETE FROM users WHERE id IN
            <foreach collection="ids" item="id" open="(" separator="," close=")">
                #{id}
            </foreach>
            </script>
            """)
    int deleteByIds(@Param("ids") List<Long> ids);
}
