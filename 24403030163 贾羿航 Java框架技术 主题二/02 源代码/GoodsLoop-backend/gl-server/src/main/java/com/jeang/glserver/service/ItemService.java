package com.jeang.glserver.service;

import com.jeang.glcommon.result.PageResult;
import com.jeang.glpojo.dto.AuditDTO;
import com.jeang.glpojo.dto.ItemDTO;
import com.jeang.glpojo.dto.ItemPageQueryDTO;
import com.jeang.glpojo.vo.ItemDetailVO;
import com.jeang.glpojo.vo.TimeSlotVO;

import java.util.List;

/**
 * 共享物品服务
 */
public interface ItemService {

    /**
     * 用户端物品分页（仅可借/借出中）
     */
    PageResult pageQuery(ItemPageQueryDTO queryDTO);

    /**
     * 我发布的物品分页
     */
    PageResult pageMine(ItemPageQueryDTO queryDTO);

    /**
     * 管理端全量分页
     */
    PageResult pageAll(ItemPageQueryDTO queryDTO);

    /**
     * 物品详情
     */
    ItemDetailVO detail(Long id);

    /**
     * 发布物品（进入待审核）
     */
    void save(ItemDTO itemDTO);

    /**
     * 编辑物品（编辑后重新进入待审核）
     */
    void update(ItemDTO itemDTO);

    /**
     * 逻辑删除物品
     */
    void delete(Long id);

    /**
     * 下架物品
     */
    void offShelf(Long id);

    /**
     * 管理员下架平台物品
     */
    void offShelfByAdmin(Long id);

    /**
     * 管理员审核
     */
    void audit(AuditDTO auditDTO);

    /**
     * 查询物品已被占用的有效时段
     */
    List<TimeSlotVO> occupiedSlots(Long itemId);
}
