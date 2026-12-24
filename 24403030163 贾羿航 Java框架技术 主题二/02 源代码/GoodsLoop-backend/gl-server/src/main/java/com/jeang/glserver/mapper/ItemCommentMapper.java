package com.jeang.glserver.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jeang.glpojo.entity.ItemComment;
import com.jeang.glpojo.vo.ItemCommentVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 物品评论数据访问层
 */
@Mapper
public interface ItemCommentMapper extends BaseMapper<ItemComment> {

    /**
     * 顶层评论分页，按发布时间倒序并补充评论人信息
     */
    Page<ItemCommentVO> selectTopLevelPage(Page<ItemCommentVO> page, @Param("itemId") Long itemId);

    /**
     * 批量查询顶层评论下的回复，按发布时间正序
     */
    List<ItemCommentVO> selectRepliesByRootIds(@Param("rootIds") List<Long> rootIds);

    /**
     * 按主键查询评论详情（含评论人与被回复人信息）
     */
    ItemCommentVO selectCommentById(@Param("id") Long id);
}
