package com.wenyan.wenyanzhan.dto.request;

import lombok.Data;

import java.io.Serializable;

/**
 * 基础分页请求。
 * JSON 字段：page / page_size（Jackson SNAKE_CASE）。
 * pageSize 最大 100，超出截断。
 */
@Data
public class BaseRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 当前页码（从 1 开始） */
    private Long page = 1L;

    /** 每页条数，默认 20，最大 100 */
    private Long pageSize = 20L;

    /** 关键词搜索 */
    private String keyword;

    /** 排序字段 */
    private String sortField;

    /** 排序方向 asc/desc */
    private String sortOrder;

    /* setter 中做 pageSize 截断 */
    public void setPageSize(Long pageSize) {
        if (pageSize == null) {
            this.pageSize = 20L;
        } else if (pageSize < 1) {
            this.pageSize = 20L;
        } else {
            this.pageSize = Math.min(pageSize, 100L);
        }
    }

    /* ---------- Query 参数别名（前端传 snake_case，Spring MVC 不走 Jackson，setter 别名兜底）---------- */
    public void setPage_size(Long v) { setPageSize(v); }
    public void setSort_field(String v) { this.sortField = v; }
    public void setSort_order(String v) { this.sortOrder = v; }
}
