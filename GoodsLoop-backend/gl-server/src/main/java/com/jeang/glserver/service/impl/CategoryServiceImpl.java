package com.jeang.glserver.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.jeang.glcommon.constant.MessageConstant;
import com.jeang.glcommon.exception.BaseException;
import com.jeang.glcommon.exception.DeletionNotAllowedException;
import com.jeang.glpojo.dto.CategoryDTO;
import com.jeang.glpojo.entity.ItemCategory;
import com.jeang.glserver.mapper.ItemCategoryMapper;
import com.jeang.glserver.mapper.ShareItemMapper;
import com.jeang.glserver.service.AdminLogService;
import com.jeang.glserver.service.CategoryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
public class CategoryServiceImpl implements CategoryService {

    @Autowired
    private ItemCategoryMapper categoryMapper;

    @Autowired
    private ShareItemMapper shareItemMapper;

    @Autowired
    private AdminLogService adminLogService;

    @Override
    public List<ItemCategory> listEnabled() {
        return categoryMapper.selectList(Wrappers.<ItemCategory>lambdaQuery()
                .eq(ItemCategory::getStatus, 1)
                .orderByAsc(ItemCategory::getSort)
                .orderByAsc(ItemCategory::getId));
    }

    @Override
    public List<ItemCategory> listAll() {
        return categoryMapper.selectList(Wrappers.<ItemCategory>lambdaQuery()
                .orderByAsc(ItemCategory::getSort)
                .orderByAsc(ItemCategory::getId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void save(CategoryDTO categoryDTO) {
        checkNameUnique(categoryDTO.getName(), null);
        LocalDateTime now = LocalDateTime.now();
        ItemCategory category = ItemCategory.builder()
                .name(categoryDTO.getName())
                .icon(categoryDTO.getIcon())
                .sort(categoryDTO.getSort() == null ? 0 : categoryDTO.getSort())
                .status(categoryDTO.getStatus() == null ? 1 : categoryDTO.getStatus())
                .createTime(now)
                .updateTime(now)
                .build();
        categoryMapper.insert(category);
        adminLogService.record("新增分类", "CATEGORY", category.getId(), category.getName());
        log.info("新增物品分类：{}", category.getName());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(CategoryDTO categoryDTO) {
        if (categoryDTO.getId() == null) {
            throw new BaseException("分类ID不能为空");
        }
        ItemCategory existing = categoryMapper.selectById(categoryDTO.getId());
        if (existing == null) {
            throw new BaseException("分类不存在");
        }
        checkNameUnique(categoryDTO.getName(), categoryDTO.getId());
        ItemCategory update = ItemCategory.builder()
                .id(categoryDTO.getId())
                .name(categoryDTO.getName())
                .icon(categoryDTO.getIcon())
                .sort(categoryDTO.getSort() == null ? existing.getSort() : categoryDTO.getSort())
                .status(categoryDTO.getStatus() == null ? existing.getStatus() : categoryDTO.getStatus())
                .updateTime(LocalDateTime.now())
                .build();
        categoryMapper.updateById(update);
        adminLogService.record("编辑分类", "CATEGORY", categoryDTO.getId(), update.getName());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        ItemCategory category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BaseException("分类不存在");
        }
        // 外键引用包含已逻辑删除的物品，因此这里必须统计全部行，避免触发数据库约束异常
        Long itemCount = shareItemMapper.countByCategoryIdIncludeDeleted(id);
        if (itemCount != null && itemCount > 0) {
            throw new DeletionNotAllowedException("该分类下存在物品，无法删除");
        }
        categoryMapper.deleteById(id);
        adminLogService.record("删除分类", "CATEGORY", id, category.getName());
        log.info("删除物品分类：{}", id);
    }

    private void checkNameUnique(String name, Long excludeId) {
        Long count = categoryMapper.selectCount(Wrappers.<ItemCategory>lambdaQuery()
                .eq(ItemCategory::getName, name)
                .ne(excludeId != null, ItemCategory::getId, excludeId));
        if (count != null && count > 0) {
            throw new BaseException("分类名称已存在");
        }
    }
}
