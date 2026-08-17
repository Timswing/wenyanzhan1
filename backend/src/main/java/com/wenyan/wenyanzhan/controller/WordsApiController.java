package com.wenyan.wenyanzhan.controller;

import com.wenyan.wenyanzhan.entity.Words;
import com.wenyan.wenyanzhan.service.BaseService;
import com.wenyan.wenyanzhan.service.impl.WordsApiServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 文档规范通用基类的示例控制器：文言词条（管理端/后台）。
 * <p>继承 {@link BaseController} 即获得 /list /detail /create /update /delete
 * /batch-delete /export 等端点；业务逻辑由 {@link WordsApiServiceImpl} 提供。
 *
 * <p>注意：主前端（移动端/前端主链路）对接请使用 {@code WordsController}（@RequestMapping /api/words），
 * 本控制器走 /api/admin/words 前缀，专供管理后台使用，避免路径歧义。
 */
@Deprecated
@RestController
@RequestMapping("/api/admin/words")
@RequiredArgsConstructor
public class WordsApiController extends BaseController<Words> {

    private final BaseService<Words> wordsService;

    @Override
    protected BaseService<Words> getService() {
        return wordsService;
    }
}
