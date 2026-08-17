package com.wenyan.wenyanzhan.dto.request;

import lombok.Data;

import java.io.Serializable;

/**
 * 通用列表查询参数。
 * pageSize 默认 20，最大 100（超出自动截断，不抛错）。
 */
@Data
public class PageQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long page = 1L;

    private Long pageSize = 20L;

    private String keyword;

    private String status;

    private String sortBy;

    private String sortOrder;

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
    public void setSort_by(String v) { this.sortBy = v; }
    public void setSort_order(String v) { this.sortOrder = v; }
}
