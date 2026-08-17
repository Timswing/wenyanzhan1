package com.wenyan.wenyanzhan.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.wenyan.wenyanzhan.entity.Articles;

import java.util.List;

public interface ArticlesService extends IService<Articles> {

    /**
     * 根据作者、朝代、状态、关键字分页查询篇目
     *
     * @param page    分页对象
     * @param author  作者
     * @param dynasty 朝代
     * @param status  状态
     * @param keyword 关键字
     * @return 分页结果
     */
    IPage<Articles> selectPageWithCondition(Page<Articles> page, String author, String dynasty, Integer status, String keyword);

    /**
     * 根据ID集合批量查询篇目
     *
     * @param ids ID集合
     * @return 篇目列表
     */
    List<Articles> selectByIds(List<Long> ids);

    /**
     * 根据作者查询篇目
     *
     * @param author 作者
     * @return 篇目列表
     */
    List<Articles> selectByAuthor(String author);

    /**
     * 根据朝代查询篇目
     *
     * @param dynasty 朝代
     * @return 篇目列表
     */
    List<Articles> selectByDynasty(String dynasty);

    /**
     * 根据ID软删除篇目
     *
     * @param id 篇目ID
     * @return 影响行数
     */
    int softDeleteById(Long id);

    /**
     * 根据ID集合批量软删除篇目
     *
     * @param ids ID集合
     * @return 影响行数
     */
    int softDeleteByIds(List<Long> ids);
}
