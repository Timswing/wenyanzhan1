package com.wenyan.wenyanzhan.common;

import lombok.Data;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import java.io.Serializable;
import java.util.UUID;

/**
 * 统一响应体（全项目唯一使用）。
 * code = 0 表示成功，非 0 表示失败。
 * request_id 从 X-Request-Id 请求头取，否则生成 UUID v4。
 */
@Data
public class ApiResponse<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer code;
    private T data;
    private String message;
    private String requestId;   // JSON -> request_id (Jackson SNAKE_CASE 生效后)

    /* ---------- 成功 ---------- */
    public static <T> ApiResponse<T> success(T data) {
        ApiResponse<T> r = new ApiResponse<>();
        r.setCode(ApiResultCode.SUCCESS.getCode());
        r.setData(data);
        r.setMessage(ApiResultCode.SUCCESS.getMessage());
        r.setRequestId(extractRequestId());
        return r;
    }

    public static <T> ApiResponse<T> success(T data, String message) {
        ApiResponse<T> r = success(data);
        r.setMessage(message);
        return r;
    }

    public static <T> ApiResponse<T> success() {
        return success(null);
    }

    /* ---------- 失败 ---------- */
    public static <T> ApiResponse<T> error(ApiResultCode resultCode) {
        ApiResponse<T> r = new ApiResponse<>();
        r.setCode(resultCode.getCode());
        r.setMessage(resultCode.getMessage());
        r.setRequestId(extractRequestId());
        return r;
    }

    public static <T> ApiResponse<T> error(Integer code, String message) {
        ApiResponse<T> r = new ApiResponse<>();
        r.setCode(code);
        r.setMessage(message);
        r.setRequestId(extractRequestId());
        return r;
    }

    /* ---------- 工具：取 request_id ---------- */
    private static String extractRequestId() {
        try {
            ServletRequestAttributes attr =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attr != null) {
                HttpServletRequest req = attr.getRequest();
                String rid = req.getHeader("X-Request-Id");
                if (rid != null && !rid.isBlank()) return rid;
            }
        } catch (Exception ignored) { /* 非 Web 上下文时兜底 UUID */ }
        return UUID.randomUUID().toString().replace("-", "");
    }
}
