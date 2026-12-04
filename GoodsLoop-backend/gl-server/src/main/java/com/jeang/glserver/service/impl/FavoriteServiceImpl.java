package com.jeang.glserver.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jeang.glcommon.constant.MessageConstant;
import com.jeang.glcommon.context.BaseContext;
import com.jeang.glcommon.enumeration.ItemStatus;
import com.jeang.glcommon.exception.ItemNotFoundException;
import com.jeang.glcommon.exception.ItemNotAvailableException;
import com.jeang.glcommon.result.PageResult;
import com.jeang.glcommon.utils.PageUtil;
import com.jeang.glpojo.dto.FavoritePageQueryDTO;
import com.jeang.glpojo.entity.ItemFavorite;
import com.jeang.glpojo.entity.ShareItem;
import com.jeang.glpojo.vo.ItemVO;
import com.jeang.glserver.mapper.ItemFavoriteMapper;
import com.jeang.glserver.mapper.ShareItemMapper;
import com.jeang.glserver.service.FavoriteService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class FavoriteServiceImpl implements FavoriteService {

    private static final Map<Integer, String> CONDITION_DESC = Map.of(
            1, "全新",
            2, "良好",
            3, "一般",
            4, "有使用痕迹");

    @Autowired
    private ItemFavoriteMapper favoriteMapper;

    @Autowired
    private ShareItemMapper shareItemMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean add(Long itemId) {
        checkItemAvailable(itemId);
        Long userId = BaseContext.getCurrentId();
        Long count = favoriteMapper.selectCount(Wrappers.<ItemFavorite>lambdaQuery()
                .eq(ItemFavorite::getUserId, userId)
                .eq(ItemFavorite::getItemId, itemId));
        if (count != null && count > 0) {
            return true;
        }
        try {
            favoriteMapper.insert(ItemFavorite.builder()
                    .userId(userId)
                    .itemId(itemId)
                    .createTime(LocalDateTime.now())
                    .build());
        } catch (DuplicateKeyException e) {
            // 并发重复收藏由唯一键兜底，保持幂等
            log.debug("用户 {} 重复收藏物品 {}", userId, itemId);
        }
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean remove(Long itemId) {
        favoriteMapper.delete(Wrappers.<ItemFavorite>lambdaQuery()
                .eq(ItemFavorite::getUserId, BaseContext.getCurrentId())
                .eq(ItemFavorite::getItemId, itemId));
        return false;
    }

    @Override
    public PageResult pageMine(FavoritePageQueryDTO queryDTO) {
        Page<ItemVO> page = new Page<>(PageUtil.page(queryDTO.getPage()), PageUtil.pageSize(queryDTO.getPageSize()));
        Page<ItemVO> result = favoriteMapper.selectFavoritePage(page, BaseContext.getCurrentId());
        List<ItemVO> records = result.getRecords();
        records.forEach(this::fillItemDesc);
        return new PageResult(result.getTotal(), records);
    }

    private void checkItemAvailable(Long itemId) {
        ShareItem item = shareItemMapper.selectById(itemId);
        if (item == null) {
            throw new ItemNotFoundException(MessageConstant.ITEM_NOT_FOUND);
        }
        if (item.getStatus() == null
                || (item.getStatus() != ItemStatus.AVAILABLE.getCode()
                && item.getStatus() != ItemStatus.LENT.getCode())) {
            throw new ItemNotAvailableException(MessageConstant.ITEM_NOT_AVAILABLE);
        }
    }

    private void fillItemDesc(ItemVO vo) {
        vo.setConditionDesc(CONDITION_DESC.getOrDefault(vo.getConditionLevel(), "未知"));
        vo.setStatusDesc(ItemStatus.descOf(vo.getStatus()));
    }
}
