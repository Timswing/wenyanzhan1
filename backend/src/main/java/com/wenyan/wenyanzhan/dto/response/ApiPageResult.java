package com.wenyan.wenyanzhan.dto.response;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.Data;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 * 文档规范分页结果（section 2.2 / 3.1）：
 * <pre>
 * interface PageResult&lt;T&gt; {
 *   list: T[]
 *   total: number
 *   page: number
 *   pageSize: number
 *   totalPages: number
 * }
 * </pre>
 * 与既有 MyBatis-Plus 风格的 {@link PageResult} 并存。
 */
@Data
@Deprecated
public class ApiPageResult<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    private List<T> list;
    private Long total;
    private Long page;
    private Long pageSize;
    private Long totalPages;

    public static <T> ApiPageResult<T> empty(Long page, Long pageSize) {
        ApiPageResult<T> result = new ApiPageResult<>();
        result.setList(Collections.emptyList());
        result.setTotal(0L);
        result.setPage(page);
        result.setPageSize(pageSize);
        result.setTotalPages(0L);
        return result;
    }

    public static <T> ApiPageResult<T> fromPage(IPage<T> page) {
        ApiPageResult<T> result = new ApiPageResult<>();
        result.setList(page.getRecords());
        result.setTotal(page.getTotal());
        result.setPage(page.getCurrent());
        result.setPageSize(page.getSize());
        result.setTotalPages(page.getPages());
        return result;
    }
}
