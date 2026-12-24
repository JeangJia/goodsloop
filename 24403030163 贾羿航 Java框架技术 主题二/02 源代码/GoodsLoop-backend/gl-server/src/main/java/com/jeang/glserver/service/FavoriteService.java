package com.jeang.glserver.service;

import com.jeang.glcommon.result.PageResult;
import com.jeang.glpojo.dto.FavoritePageQueryDTO;

/**
 * 物品收藏服务
 */
public interface FavoriteService {

    /**
     * 收藏物品，重复收藏保持幂等
     */
    boolean add(Long itemId);

    /**
     * 取消收藏，未收藏时同样幂等
     */
    boolean remove(Long itemId);

    /**
     * 我的收藏分页
     */
    PageResult pageMine(FavoritePageQueryDTO queryDTO);
}
