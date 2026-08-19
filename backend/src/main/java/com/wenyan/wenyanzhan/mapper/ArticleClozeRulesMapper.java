package com.wenyan.wenyanzhan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wenyan.wenyanzhan.entity.ArticleClozeRules;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ArticleClozeRulesMapper extends BaseMapper<ArticleClozeRules> {

    @Select("SELECT * FROM article_cloze_rules WHERE article_id = #{articleId} AND status = 1 ORDER BY sentence_id ASC, id ASC")
    List<ArticleClozeRules> selectActiveByArticleId(@Param("articleId") Long articleId);
}