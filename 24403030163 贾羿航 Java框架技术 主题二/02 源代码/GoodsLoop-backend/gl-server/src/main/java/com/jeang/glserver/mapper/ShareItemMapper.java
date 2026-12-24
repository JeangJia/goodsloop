package com.jeang.glserver.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jeang.glpojo.dto.ItemPageQueryDTO;
import com.jeang.glpojo.entity.ShareItem;
import com.jeang.glpojo.vo.ItemDetailVO;
import com.jeang.glpojo.vo.ItemVO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 共享物品数据访问层
 */
@Mapper
public interface ShareItemMapper extends BaseMapper<ShareItem> {

    /**
     * 物品分页多条件查询（动态 SQL，联表查询物主与分类）
     */
    Page<ItemVO> selectItemPage(Page<ItemVO> page, @Param("query") ItemPageQueryDTO query);

    /**
     * 物品详情（联表查询物主与分类）
     */
    ItemDetailVO selectItemDetail(@Param("id") Long id);

    /**
     * 锁定物品行，用于预约并发控制
     */
    ShareItem selectByIdForUpdate(@Param("id") Long id);

    /**
     * 统计分类下的物品数量（包含逻辑删除的记录，用于外键删除保护）
     */
    Long countByCategoryIdIncludeDeleted(@Param("categoryId") Long categoryId);

    /**
     * 注销账号时物理删除用户名下物品，避免逻辑删除残留触发外键约束
     */
    @Delete("DELETE FROM share_item WHERE owner_id = #{ownerId}")
    int deleteByOwnerIdPhysically(@Param("ownerId") Long ownerId);
}
