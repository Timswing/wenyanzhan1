package com.wenyan.wenyanzhan.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.metadata.TableInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.core.toolkit.ReflectionKit;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wenyan.wenyanzhan.common.ApiResultCode;
import com.wenyan.wenyanzhan.common.BusinessException;
import com.wenyan.wenyanzhan.dto.request.PageQuery;
import com.wenyan.wenyanzhan.dto.response.ApiPageResult;
import com.wenyan.wenyanzhan.service.BaseService;

import java.io.Serializable;
import java.util.List;

/**
 * 文档规范通用业务实现基类。
 * <p>通过继承 MyBatis-Plus {@link ServiceImpl} 获得 CRUD 能力，并实现
 * {@link BaseService} 的文档约定方法。
 *
 * <p><b>过滤钩子：</b>{@link #buildQueryWrapper(PageQuery)} 默认只应用排序；
 * 子类可覆写以实现实体特定的 keyword/status 过滤（参见 WordsApiServiceImpl 示例）。
 *
 * @param <M> Mapper 类型
 * @param <T> 实体类型
 */
public class BaseServiceImpl<M extends BaseMapper<T>, T> extends ServiceImpl<M, T> implements BaseService<T> {

    private static final long DEFAULT_PAGE_SIZE = 20L;

    /** pageSize 上限，对齐文档约定（可选 10/20/50/100），防止客户端拉取超量数据 */
    private static final long MAX_PAGE_SIZE = 100L;

    @Override
    public ApiPageResult<T> list(PageQuery query) {
        long current = (query.getPage() == null || query.getPage() < 1) ? 1 : query.getPage();
        long size = (query.getPageSize() == null || query.getPageSize() < 1) ? DEFAULT_PAGE_SIZE : query.getPageSize();
        size = Math.min(size, MAX_PAGE_SIZE);
        Page<T> page = new Page<>(current, size);
        QueryWrapper<T> wrapper = buildQueryWrapper(query);
        applySort(wrapper, query);
        IPage<T> result = this.page(page, wrapper);
        return ApiPageResult.fromPage(result);
    }

    @Override
    public T getDetail(Long id) {
        T entity = getById(id);
        if (entity == null) {
            throw new BusinessException(ApiResultCode.NOT_FOUND);
        }
        return entity;
    }

    @Override
    public T create(T entity) {
        save(entity);
        return entity;
    }

    @Override
    public Integer update(T entity) {
        if (!existsById(entity)) {
            throw new BusinessException(ApiResultCode.NOT_FOUND);
        }
        boolean ok = updateById(entity);
        return ok ? 1 : 0;
    }

    @Override
    public Integer delete(Long id) {
        if (getById(id) == null) {
            throw new BusinessException(ApiResultCode.NOT_FOUND);
        }
        boolean ok = removeById(id);
        return ok ? 1 : 0;
    }

    @Override
    public Integer batchDelete(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        boolean ok = removeByIds(ids);
        return ok ? ids.size() : 0;
    }

    /**
     * 获取实体类型。
     * <p>MyBatis-Plus 3.5.3+ 将 {@code AbstractRepository.entityClass} 改为 private，
     * 子类无法直接访问，故通过泛型反射获取。
     */
    @SuppressWarnings("unchecked")
    private Class<T> resolveEntityClass() {
        return (Class<T>) ReflectionKit.getSuperClassGenericType(getClass(), BaseServiceImpl.class, 1);
    }

    /**
     * 通过主键判断记录是否存在，用于 update 的存在性校验。
     * <p>不能直接用 {@code updateById} 的返回值判断：MySQL 默认按 changed-rows 计数，
     * 记录存在但值未变更时也会返回 false，会造成误报"不存在"。
     */
    private boolean existsById(T entity) {
        TableInfo tableInfo = TableInfoHelper.getTableInfo(getEntityClass());
        if (tableInfo == null) {
            return true;
        }
        Object id = ReflectionKit.getFieldValue(entity, tableInfo.getKeyProperty());
        return id != null && getById((Serializable) id) != null;
    }

    /**
     * 构建查询条件。默认返回空 wrapper（仅排序由 {@link #applySort} 处理）。
     * <p>子类可覆写以追加实体特定的 keyword/status 过滤，例如：
     * <pre>
     * if (query.getKeyword() != null &amp;&amp; !query.getKeyword().isBlank()) {
     *     wrapper.like("name", query.getKeyword());
     * }
     * </pre>
     */
    protected QueryWrapper<T> buildQueryWrapper(PageQuery query) {
        return new QueryWrapper<>();
    }

    /**
     * 应用排序。sortBy 仅允许字母/数字/下划线且以字母开头，避免 SQL 注入。
     */
    private void applySort(QueryWrapper<T> wrapper, PageQuery query) {
        String sortBy = query.getSortBy();
        if (sortBy == null || sortBy.isBlank()) {
            return;
        }
        if (!sortBy.matches("^[a-zA-Z][a-zA-Z0-9_]*$")) {
            return;
        }
        boolean asc = "asc".equalsIgnoreCase(query.getSortOrder());
        wrapper.orderBy(true, asc, sortBy);
    }
}
