package com.jeang.glserver.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jeang.glpojo.entity.ItemFavorite;
import com.jeang.glpojo.vo.ItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 物品收藏数据访问层
 */
@Mapper
public interface ItemFavoriteMapper extends BaseMapper<ItemFavorite> {

    /**
     * 我的收藏分页，联表查询仍处于可借/借出中的物品
     */
    Page<ItemVO> selectFavoritePage(Page<ItemVO> page, @Param("userId") Long userId);
}
