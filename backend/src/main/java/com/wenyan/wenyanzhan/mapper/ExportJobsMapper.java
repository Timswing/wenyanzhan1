package com.wenyan.wenyanzhan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wenyan.wenyanzhan.entity.ExportJobs;
import org.apache.ibatis.annotations.Mapper;

/**
 * 导出任务 Mapper
 */
@Mapper
public interface ExportJobsMapper extends BaseMapper<ExportJobs> {
}