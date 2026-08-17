package com.wenyan.wenyanzhan.service;

import com.wenyan.wenyanzhan.dto.request.PageQuery;
import com.wenyan.wenyanzhan.dto.response.ApiPageResult;

import java.util.List;

/**
 * 文档规范通用业务接口，提供列表/详情/增删改/批量删除等通用能力（section 9）。
 * <p>不继承 MyBatis-Plus {@code IService}，以保持方法命名与文档端点一致、避免签名冲突；
 * 实现类 {@link com.wenyan.wenyanzhan.service.impl.BaseServiceImpl} 通过继承
 * {@code ServiceImpl} 仍享有 MyBatis-Plus 的全部 CRUD 能力。
 *
 * @param <T> 实体类型
 */
public interface BaseService<T> {

    /**
     * 分页查询列表（GET /api/[resource]/list）
     */
    ApiPageResult<T> list(PageQuery query);

    /**
     * 根据ID查询详情（GET /api/[resource]/detail）
     */
    T getDetail(Long id);

    /**
     * 创建资源，返回含生成ID的实体（POST /api/[resource]/create）
     */
    T create(T entity);

    /**
     * 更新资源，返回受影响行数（PUT /api/[resource]/update）
     */
    Integer update(T entity);

    /**
     * 删除资源，返回受影响行数（DELETE /api/[resource]/delete）
     */
    Integer delete(Long id);

    /**
     * 批量删除，返回受影响行数（POST /api/[resource]/batch-delete）
     */
    Integer batchDelete(List<Long> ids);
}
