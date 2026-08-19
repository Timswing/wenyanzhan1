package com.wenyan.wenyanzhan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wenyan.wenyanzhan.entity.LearningEvents;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface LearningEventsMapper extends BaseMapper<LearningEvents> {

    @Select("SELECT * FROM learning_events WHERE request_id = #{requestId} LIMIT 1")
    LearningEvents selectByRequestId(@Param("requestId") String requestId);
}