package com.wenyan.wenyanzhan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.entity.Units;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface UnitsMapper extends BaseMapper<Units> {

    @Select("""
            <script>
            SELECT * FROM units
            <where>
                <if test="status != null">AND status = #{status}</if>
                <if test="keyword != null and keyword != ''">AND name LIKE CONCAT('%', #{keyword}, '%')</if>
            </where>
            ORDER BY sequence ASC, id ASC
            </script>
            """)
    IPage<Units> selectPageWithCondition(Page<Units> page, @Param("status") Integer status,
                                         @Param("keyword") String keyword);

    @Select("""
            <script>
            SELECT * FROM units WHERE id IN
            <foreach collection="ids" item="id" open="(" separator="," close=")">
                #{id}
            </foreach>
            </script>
            """)
    List<Units> selectByIds(@Param("ids") List<Long> ids);

    @Select("SELECT * FROM units WHERE status = #{status} ORDER BY sequence ASC")
    List<Units> selectByStatus(@Param("status") Integer status);

    /**
     * 按排序序号查询单元列表
     */
    @Select("SELECT * FROM units ORDER BY sequence ASC, id ASC")
    List<Units> selectAllOrderBySequence();

    @Select("SELECT COUNT(*) FROM units WHERE status = #{status}")
    int countByStatus(@Param("status") Integer status);

    @Update("UPDATE units SET status = 0 WHERE id = #{id}")
    int softDeleteById(@Param("id") Long id);
}
