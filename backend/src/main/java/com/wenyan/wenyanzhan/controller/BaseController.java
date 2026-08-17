package com.wenyan.wenyanzhan.controller;

import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.common.ApiResultCode;
import com.wenyan.wenyanzhan.common.BusinessException;
import com.wenyan.wenyanzhan.dto.request.PageQuery;
import com.wenyan.wenyanzhan.dto.response.ApiPageResult;
import com.wenyan.wenyanzhan.service.BaseService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 文档规范通用控制器基类（section 9 API 清单）。
 * <p>子类只需 {@code @RestController @RequestMapping("/api/[resource]")} 并实现
 * {@link #getService()}，即可获得以下端点：
 * <ul>
 *   <li>GET    /list          分页列表</li>
 *   <li>GET    /detail        详情（?id=）</li>
 *   <li>POST   /create        创建</li>
 *   <li>PUT    /update        更新</li>
 *   <li>DELETE /delete        删除（?id=）</li>
 *   <li>POST   /batch-delete  批量删除</li>
 * </ul>
 *
 * <p>注：导出（/export）属耗时异步操作，需配合任务队列与轮询端点（section 8.2），
 * 故不在通用基类提供伪实现；需要时由具体资源控制器自行实现。
 *
 * <p>本类声明的 {@code @ExceptionHandler} 对子类生效，且优先于全局
 * {@code GlobalExceptionHandler}，从而保证新接口异常以 {@link ApiResponse}
 * （code=0 成功）格式返回，与既有 {@code Result}（200）体系互不影响。
 *
 * @param <T> 实体类型
 */
@Slf4j
public abstract class BaseController<T> {

    /**
     * 子类提供对应的业务服务
     */
    protected abstract BaseService<T> getService();

    /**
     * 分页获取列表（section 3.1）
     */
    @GetMapping("/list")
    public ApiResponse<ApiPageResult<T>> list(PageQuery query) {
        return ApiResponse.success(getService().list(query));
    }

    /**
     * 获取详情（section 9）
     */
    @GetMapping("/detail")
    public ApiResponse<T> detail(@RequestParam Long id) {
        return ApiResponse.success(getService().getDetail(id));
    }

    /**
     * 创建资源（section 9）
     */
    @PostMapping("/create")
    public ApiResponse<T> create(@RequestBody T entity) {
        return ApiResponse.success(getService().create(entity), "创建成功");
    }

    /**
     * 更新资源（section 9）
     */
    @PutMapping("/update")
    public ApiResponse<Map<String, Object>> update(@RequestBody T entity) {
        Integer affectedRows = getService().update(entity);
        Map<String, Object> data = new HashMap<>();
        data.put("affectedRows", affectedRows);
        return ApiResponse.success(data, "更新成功");
    }

    /**
     * 删除资源（section 4.1 / 9）
     */
    @DeleteMapping("/delete")
    public ApiResponse<Map<String, Object>> delete(@RequestParam Long id) {
        Integer affectedRows = getService().delete(id);
        Map<String, Object> data = new HashMap<>();
        data.put("affectedRows", affectedRows);
        return ApiResponse.success(data, "删除成功");
    }

    /**
     * 批量删除（section 9）
     */
    @PostMapping("/batch-delete")
    public ApiResponse<Map<String, Object>> batchDelete(@RequestBody List<Long> ids) {
        Integer affectedRows = getService().batchDelete(ids);
        Map<String, Object> data = new HashMap<>();
        data.put("affectedRows", affectedRows);
        return ApiResponse.success(data, "批量删除成功");
    }

    // ==================== 异常处理（仅作用于本基类的子类控制器） ====================

    @ExceptionHandler(BusinessException.class)
    public ApiResponse<Void> handleBusinessException(BusinessException e) {
        log.warn("业务异常: {}", e.getMessage());
        return ApiResponse.error(e.getCode(), e.getMessage());
    }

    @ExceptionHandler({org.springframework.web.bind.MissingServletRequestParameterException.class,
            org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class,
            org.springframework.http.converter.HttpMessageNotReadableException.class})
    public ApiResponse<Void> handleParamException(Exception e) {
        log.warn("参数异常: {}", e.getMessage());
        return ApiResponse.error(ApiResultCode.PARAM_INVALID.getCode(), "参数验证失败：" + e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ApiResponse<Void> handleException(Exception e) {
        log.error("系统异常", e);
        return ApiResponse.error(ApiResultCode.INTERNAL_ERROR);
    }
}
