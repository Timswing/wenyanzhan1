package com.wenyan.wenyanzhan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.entity.ArticleSentences;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ArticleSentencesMapper extends BaseMapper<ArticleSentences> {

    @Select("""
        <script>
        SELECT * FROM article_sentences
        <where>
            <if test="articleId != null">AND article_id = #{articleId}</if>
            <if test="sectionId != null">AND section_id = #{sectionId}</if>
        </where>
        ORDER BY sequence ASC
        </script>
        """)
    IPage<ArticleSentences> selectPageWithCondition(Page<ArticleSentences> page,
                                                    @Param("articleId") Long articleId,
                                                    @Param("sectionId") Long sectionId);

    @Select("""
        <script>
        SELECT * FROM article_sentences WHERE id IN
        <foreach collection="ids" item="id" open="(" separator="," close=")">
            #{id}
        </foreach>
        </script>
        """)
    List<ArticleSentences> selectByIds(@Param("ids") List<Long> ids);

    @Select("SELECT * FROM article_sentences WHERE article_id = #{articleId} ORDER BY sequence ASC")
    List<ArticleSentences> selectByArticleId(@Param("articleId") Long articleId);

    @Select("SELECT * FROM article_sentences WHERE section_id = #{sectionId} ORDER BY sequence ASC")
    List<ArticleSentences> selectBySectionId(@Param("sectionId") Long sectionId);

    /**
     * 根据篇目ID删除全部句子（重建句子时用）
     */
    @Delete("DELETE FROM article_sentences WHERE article_id = #{articleId}")
    int deleteByArticleId(@Param("articleId") Long articleId);

    @Delete("DELETE FROM article_sentences WHERE section_id = #{sectionId}")
    int deleteBySectionId(@Param("sectionId") Long sectionId);

    @Select("SELECT COUNT(*) FROM article_sentences WHERE article_id = #{articleId}")
    int countByArticleId(@Param("articleId") Long articleId);

    @Insert("""
        <script>
        INSERT INTO article_sentences (article_id, section_id, sequence, original_text, translation, created_at) VALUES
        <foreach collection="list" item="item" separator=",">(#{item.articleId}, #{item.sectionId}, #{item.sequence}, #{item.originalText}, #{item.translation}, #{item.createdAt})</foreach>
        </script>
        """)
    int insertBatch(@Param("list") List<ArticleSentences> list);
}
