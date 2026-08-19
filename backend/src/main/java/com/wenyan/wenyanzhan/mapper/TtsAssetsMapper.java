package com.wenyan.wenyanzhan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wenyan.wenyanzhan.entity.TtsAssets;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface TtsAssetsMapper extends BaseMapper<TtsAssets> {

    @Select("""
        <script>
        SELECT * FROM tts_assets WHERE article_id = #{articleId} AND status = 1
        <if test="scope != null">AND scope = #{scope}</if>
        ORDER BY id ASC
        </script>
        """)
    List<TtsAssets> selectByArticle(@Param("articleId") Long articleId, @Param("scope") Integer scope);
}