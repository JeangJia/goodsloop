package com.jeang.glserver.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jeang.glcommon.constant.MessageConstant;
import com.jeang.glcommon.context.BaseContext;
import com.jeang.glcommon.enumeration.ItemStatus;
import com.jeang.glcommon.exception.BaseException;
import com.jeang.glcommon.exception.ItemNotAvailableException;
import com.jeang.glcommon.exception.ItemNotFoundException;
import com.jeang.glcommon.result.PageResult;
import com.jeang.glcommon.utils.PageUtil;
import com.jeang.glpojo.entity.ItemComment;
import com.jeang.glpojo.entity.ShareItem;
import com.jeang.glpojo.vo.ItemCommentVO;
import com.jeang.glserver.mapper.ItemCommentMapper;
import com.jeang.glserver.mapper.ShareItemMapper;
import com.jeang.glserver.service.ItemCommentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Slf4j
public class ItemCommentServiceImpl implements ItemCommentService {

    private static final int MAX_CONTENT_LENGTH = 500;

    private static final long TOP_LEVEL_PARENT_ID = 0L;

    @Autowired
    private ItemCommentMapper commentMapper;

    @Autowired
    private ShareItemMapper shareItemMapper;

    @Override
    public PageResult page(Long itemId, Integer page, Integer pageSize) {
        checkItemVisible(itemId);
        Page<ItemCommentVO> pageParam = new Page<>(PageUtil.page(page), PageUtil.pageSize(pageSize));
        Page<ItemCommentVO> result = commentMapper.selectTopLevelPage(pageParam, itemId);
        List<ItemCommentVO> roots = result.getRecords();
        if (!roots.isEmpty()) {
            List<Long> rootIds = roots.stream().map(ItemCommentVO::getId).toList();
            Map<Long, List<ItemCommentVO>> replyMap = commentMapper.selectRepliesByRootIds(rootIds).stream()
                    .collect(Collectors.groupingBy(ItemCommentVO::getParentId));
            roots.forEach(root -> root.setReplies(replyMap.getOrDefault(root.getId(), List.of())));
        }
        return new PageResult(result.getTotal(), roots);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ItemCommentVO submit(Long itemId, String content, Long parentId) {
        checkItemVisible(itemId);
        String text = content == null ? "" : content.trim();
        if (text.isEmpty()) {
            throw new BaseException("评论内容不能为空");
        }
        if (text.length() > MAX_CONTENT_LENGTH) {
            throw new BaseException("评论内容不能超过 500 个字符");
        }
        // 回复统一挂在顶层评论下，并记录被回复人；只能回复同物品下的评论
        long rootId = TOP_LEVEL_PARENT_ID;
        Long replyToUserId = null;
        if (parentId != null && parentId > 0) {
            ItemComment target = commentMapper.selectById(parentId);
            if (target == null || !itemId.equals(target.getItemId())) {
                throw new BaseException(MessageConstant.COMMENT_NOT_FOUND);
            }
            rootId = target.getParentId() == null || target.getParentId() == TOP_LEVEL_PARENT_ID
                    ? target.getId()
                    : target.getParentId();
            replyToUserId = target.getUserId();
        }
        Long userId = BaseContext.getCurrentId();
        ItemComment comment = ItemComment.builder()
                .itemId(itemId)
                .parentId(rootId)
                .userId(userId)
                .replyToUserId(replyToUserId)
                .content(text)
                .createTime(LocalDateTime.now())
                .build();
        commentMapper.insert(comment);
        log.info("用户 {} 评论物品 {}，评论ID {}，回复对象 {}", userId, itemId, comment.getId(), replyToUserId);
        return commentMapper.selectCommentById(comment.getId());
    }

    /**
     * 仅可针对上架中（可借/借出中）的物品查看与发布评论
     */
    private void checkItemVisible(Long itemId) {
        ShareItem item = shareItemMapper.selectById(itemId);
        if (item == null) {
            throw new ItemNotFoundException(MessageConstant.ITEM_NOT_FOUND);
        }
        boolean visible = item.getStatus() != null
                && (item.getStatus() == ItemStatus.AVAILABLE.getCode()
                || item.getStatus() == ItemStatus.LENT.getCode());
        if (!visible) {
            throw new ItemNotAvailableException(MessageConstant.ITEM_NOT_AVAILABLE);
        }
    }
}
