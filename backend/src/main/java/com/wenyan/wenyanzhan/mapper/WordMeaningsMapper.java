package com.wenyan.wenyanzhan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.entity.WordMeanings;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface WordMeaningsMapper extends BaseMapper<WordMeanings> {

    @Select("""
            <script>
            SELECT * FROM word_meanings
            <where>
                <if test="wordId != null">AND word_id = #{wordId}</if>
                <if test="meaningTag != null and meaningTag != ''">AND meaning_tag LIKE CONCAT('%', #{meaningTag}, '%')</if>
            </where>
            ORDER BY id DESC
            </script>
            """)
    IPage<WordMeanings> selectPageWithCondition(Page<WordMeanings> page, @Param("wordId") Long wordId,
                                                @Param("meaningTag") String meaningTag);

    @Select("""
            <script>
            SELECT * FROM word_meanings WHERE id IN
            <foreach collection="ids" item="id" open="(" separator="," close=")">
                #{id}
            </foreach>
            </script>
            """)
    List<WordMeanings> selectByIds(@Param("ids") List<Long> ids);

    @Select("SELECT * FROM word_meanings WHERE word_id = #{wordId} ORDER BY meaning_seq ASC")
    List<WordMeanings> selectByWordId(@Param("wordId") Long wordId);

    /**
     * 根据词条ID删除全部义项（重建义项时用）
     */
    @Delete("DELETE FROM word_meanings WHERE word_id = #{wordId}")
    int deleteByWordId(@Param("wordId") Long wordId);

    @Select("SELECT COUNT(*) FROM word_meanings WHERE word_id = #{wordId}")
    int countByWordId(@Param("wordId") Long wordId);

    @Insert("""
            <script>
            INSERT INTO word_meanings (word_id, meaning_seq, meaning, example, translation, source, meaning_tag, created_at, updated_at) VALUES
            <foreach collection="list" item="item" separator=",">(#{item.wordId}, #{item.meaningSeq}, #{item.meaning}, #{item.example}, #{item.translation}, #{item.source}, #{item.meaningTag}, #{item.createdAt}, #{item.updatedAt})</foreach>
            </script>
            """)
    int insertBatch(@Param("list") List<WordMeanings> list);
}
