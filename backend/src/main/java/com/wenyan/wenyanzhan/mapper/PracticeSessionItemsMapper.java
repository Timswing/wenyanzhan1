package com.wenyan.wenyanzhan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wenyan.wenyanzhan.entity.PracticeSessionItems;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PracticeSessionItemsMapper extends BaseMapper<PracticeSessionItems> {

    @Select("SELECT * FROM practice_session_items WHERE session_id = #{sessionId} ORDER BY sequence ASC")
    List<PracticeSessionItems> selectBySessionIdOrderBySequence(@Param("sessionId") Long sessionId);

    @Select("SELECT * FROM practice_session_items WHERE id = #{id} AND session_id = #{sessionId}")
    PracticeSessionItems selectByIdAndSession(@Param("id") Long id, @Param("sessionId") Long sessionId);
}