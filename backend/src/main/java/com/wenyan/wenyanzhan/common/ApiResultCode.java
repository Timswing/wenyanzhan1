package com.wenyan.wenyanzhan.common;

import lombok.Getter;

/**
 * 文档规范错误码（section 6.2 / section 10）。
 * <ul>
 *   <li>0           —— success 成功</li>
 *   <li>20000-20999 —— info 信息类提示</li>
 *   <li>30000-30999 —— warning 警告类提示</li>
 *   <li>40000-40999 —— error 业务错误</li>
 *   <li>50000-50999 —— error 系统错误</li>
 * </ul>
 */
@Getter
public enum ApiResultCode {

    SUCCESS(0, "操作成功"),

    // ---- info 20000-20999 ----
    INFO(20001, "提示信息"),

    // ---- warning 30000-30999 ----
    WARNING(30001, "警告信息"),

    // ---- 业务错误 40000-40999 ----
    NOT_FOUND(40001, "该记录不存在或已被删除"),
    PARAM_INVALID(40002, "参数验证失败"),
    UNAUTHORIZED(40003, "未认证或登录已过期"),
    FORBIDDEN(40004, "无权限执行此操作"),
    DUPLICATE_OPERATION(40005, "请勿重复提交"),
    TOO_MANY_REQUESTS(40029, "操作过于频繁，请稍后再试"),

    // ---- 系统错误 50000-50999 ----
    INTERNAL_ERROR(50001, "系统异常，请稍后重试"),
    DATABASE_ERROR(50002, "数据操作失败"),
    THIRD_PARTY_ERROR(50003, "外部服务异常");

    private final Integer code;
    private final String message;

    ApiResultCode(Integer code, String message) {
        this.code = code;
        this.message = message;
    }
}
