package com.wenyan.wenyanzhan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wenyan.wenyanzhan.entity.RecitationAttempts;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface RecitationAttemptsMapper extends BaseMapper<RecitationAttempts> {

    @Select("SELECT * FROM recitation_attempts WHERE session_id = #{sessionId} AND sentence_id = #{sentenceId} AND request_id = #{requestId} LIMIT 1")
    RecitationAttempts selectByIdem(@Param("sessionId") Long sessionId, @Param("sentenceId") Long sentenceId, @Param("requestId") String requestId);
}