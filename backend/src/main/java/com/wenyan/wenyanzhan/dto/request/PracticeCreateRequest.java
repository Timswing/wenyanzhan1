package com.wenyan.wenyanzhan.dto.request;

import lombok.Data;

import java.io.Serializable;

/**
 * 练习会话创建请求。
 */
@Data
public class PracticeCreateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 模式：1-顺序 2-随机 3-专项 4-错题重练 */
    private Integer mode;

    /** 题库ID（可选） */
    private Long bankId;

    /** 专项：单元过滤 */
    private Long unitId;

    /** 专项：题型过滤 */
    private String questionType;

    /** 题量，默认 10，上限 50 */
    private Integer limit;
}