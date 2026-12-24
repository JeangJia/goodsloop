package com.jeang.glserver.service;

import com.jeang.glpojo.dto.CategoryDTO;
import com.jeang.glpojo.entity.ItemCategory;

import java.util.List;

/**
 * 物品分类服务
 */
public interface CategoryService {

    /**
     * 查询启用的分类（用户端）
     */
    List<ItemCategory> listEnabled();

    /**
     * 查询全部分类（管理端）
     */
    List<ItemCategory> listAll();

    void save(CategoryDTO categoryDTO);

    void update(CategoryDTO categoryDTO);

    void delete(Long id);
}
