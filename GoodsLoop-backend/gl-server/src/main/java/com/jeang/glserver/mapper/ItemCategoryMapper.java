package com.jeang.glserver.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jeang.glpojo.entity.ItemCategory;
import org.apache.ibatis.annotations.Mapper;

/**
 * 物品分类数据访问层
 */
@Mapper
public interface ItemCategoryMapper extends BaseMapper<ItemCategory> {
}
