package com.wenyan.wenyanzhan.dto.response;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 统一分页响应体（与前端 PageResult 类型严格一致）。
 * JSON 字段：items / total / page / page_size（Jackson SNAKE_CASE）
 */
@Data
public class PageResult<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 当前页数据 */
    private List<T> items;

    /** 总记录数 */
    private Long total;

    /** 当前页码（从 1 开始） */
    private Long page;

    /** 每页条数 */
    private Long pageSize;

    public static <T> PageResult<T> fromPage(IPage<T> page) {
        PageResult<T> r = new PageResult<>();
        r.setItems(page.getRecords());
        r.setTotal(page.getTotal());
        r.setPage(page.getCurrent());
        r.setPageSize(page.getSize());
        return r;
    }

    /** 手工构造（非分页查询场景） */
    public static <T> PageResult<T> of(List<T> items, long total, long page, long pageSize) {
        PageResult<T> r = new PageResult<>();
        r.setItems(items);
        r.setTotal(total);
        r.setPage(page);
        r.setPageSize(pageSize);
        return r;
    }
}
