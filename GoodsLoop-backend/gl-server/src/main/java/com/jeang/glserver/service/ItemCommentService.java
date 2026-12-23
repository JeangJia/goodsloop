package com.jeang.glserver.service;

import com.jeang.glcommon.result.PageResult;
import com.jeang.glpojo.vo.ItemCommentVO;

/**
 * 物品评论服务
 */
public interface ItemCommentService {

    /**
     * 分页查询顶层评论（按发布时间倒序），每条评论附带其回复列表
     */
    PageResult page(Long itemId, Integer page, Integer pageSize);

    /**
     * 发布物品评论或回复，parentId 为空或 0 表示顶层评论
     */
    ItemCommentVO submit(Long itemId, String content, Long parentId);
}
