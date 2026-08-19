package com.wenyan.wenyanzhan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wenyan.wenyanzhan.entity.UnitProgress;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UnitProgressMapper extends BaseMapper<UnitProgress> {

    @Select("SELECT * FROM unit_progress WHERE user_id = #{userId} AND unit_id = #{unitId}")
    UnitProgress selectByUserAndUnit(@Param("userId") Long userId, @Param("unitId") Long unitId);
}