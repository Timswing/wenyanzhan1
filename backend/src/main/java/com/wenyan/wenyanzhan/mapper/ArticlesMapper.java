package com.wenyan.wenyanzhan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.entity.Articles;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface ArticlesMapper extends BaseMapper<Articles> {

    @Select("""
        <script>
        SELECT * FROM articles
        <where>
            <if test="author != null and author != ''">AND author LIKE CONCAT('%', #{author}, '%')</if>
            <if test="dynasty != null and dynasty != ''">AND dynasty = #{dynasty}</if>
            <if test="status != null">AND status = #{status}</if>
            <if test="keyword != null and keyword != ''">AND (title LIKE CONCAT('%', #{keyword}, '%') OR author LIKE CONCAT('%', #{keyword}, '%'))</if>
        </where>
        ORDER BY id DESC
        </script>
        """)
    IPage<Articles> selectPageWithCondition(Page<Articles> page, @Param("author") String author,
                                            @Param("dynasty") String dynasty,
                                            @Param("status") Integer status,
                                            @Param("keyword") String keyword);

    @Select("""
        <script>
        SELECT * FROM articles WHERE id IN
        <foreach collection="ids" item="id" open="(" separator="," close=")">
            #{id}
        </foreach>
        </script>
        """)
    List<Articles> selectByIds(@Param("ids") List<Long> ids);

    @Select("SELECT * FROM articles WHERE author LIKE CONCAT('%', #{author}, '%') AND status = 1")
    List<Articles> selectByAuthor(@Param("author") String author);

    @Select("SELECT * FROM articles WHERE dynasty = #{dynasty} AND status = 1")
    List<Articles> selectByDynasty(@Param("dynasty") String dynasty);

    @Update("UPDATE articles SET status = 2 WHERE id = #{id}")
    int softDeleteById(@Param("id") Long id);

    @Update("""
        <script>
        UPDATE articles SET status = 2 WHERE id IN
        <foreach collection="ids" item="id" open="(" separator="," close=")">
            #{id}
        </foreach>
        </script>
        """)
    int softDeleteByIds(@Param("ids") List<Long> ids);
}
