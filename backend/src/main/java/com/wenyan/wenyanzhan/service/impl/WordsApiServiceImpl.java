package com.wenyan.wenyanzhan.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.wenyan.wenyanzhan.dto.request.PageQuery;
import com.wenyan.wenyanzhan.entity.Words;
import com.wenyan.wenyanzhan.mapper.WordsMapper;
import org.springframework.stereotype.Service;

/**
 * 文档规范通用基类的示例实现：文言词条。
 * <p>复用既有 {@link WordsMapper}，通过覆写 {@link #buildQueryWrapper} 演示
 * keyword（按 word 模糊匹配）与 status（整型状态）的实体特定过滤。
 * <p>与既有 {@code WordsServiceImpl}（MyBatis-Plus 风格）并存，互不影响。
 */
@Service
public class WordsApiServiceImpl extends BaseServiceImpl<WordsMapper, Words> {

    @Override
    protected QueryWrapper<Words> buildQueryWrapper(PageQuery query) {
        QueryWrapper<Words> wrapper = new QueryWrapper<>();
        String keyword = query.getKeyword();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like("word", keyword);
        }
        String status = query.getStatus();
        if (status != null && !status.isBlank()) {
            try {
                wrapper.eq("status", Integer.parseInt(status));
            } catch (NumberFormatException ignored) {
                // 非法 status 值忽略，不影响查询
            }
        }
        return wrapper;
    }
}
