package com.jeang.glserver.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jeang.glcommon.context.BaseContext;
import com.jeang.glcommon.exception.ItemNotAvailableException;
import com.jeang.glpojo.dto.FavoritePageQueryDTO;
import com.jeang.glpojo.entity.ItemFavorite;
import com.jeang.glpojo.entity.ShareItem;
import com.jeang.glpojo.vo.ItemVO;
import com.jeang.glserver.mapper.ItemFavoriteMapper;
import com.jeang.glserver.mapper.ShareItemMapper;
import com.jeang.glserver.service.impl.FavoriteServiceImpl;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FavoriteServiceImplTest {

    @Mock
    private ItemFavoriteMapper favoriteMapper;

    @Mock
    private ShareItemMapper shareItemMapper;

    @InjectMocks
    private FavoriteServiceImpl favoriteService;

    @BeforeAll
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), ItemFavorite.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), ShareItem.class);
    }

    @BeforeEach
    void setUp() {
        BaseContext.setCurrentId(3L);
    }

    @AfterEach
    void tearDown() {
        BaseContext.remove();
    }

    private ShareItem availableItem() {
        return ShareItem.builder().id(1L).ownerId(2L).status(1).title("测试物品").build();
    }

    @Test
    @DisplayName("正常：首次收藏写入收藏记录并返回 true")
    void addCreatesFavorite() {
        when(shareItemMapper.selectById(1L)).thenReturn(availableItem());
        when(favoriteMapper.selectCount(any())).thenReturn(0L);

        assertTrue(favoriteService.add(1L));

        ArgumentCaptor<ItemFavorite> captor = ArgumentCaptor.forClass(ItemFavorite.class);
        verify(favoriteMapper).insert(captor.capture());
        assertEquals(3L, captor.getValue().getUserId());
        assertEquals(1L, captor.getValue().getItemId());
    }

    @Test
    @DisplayName("边界：重复收藏保持幂等，不重复插入")
    void addIsIdempotent() {
        when(shareItemMapper.selectById(1L)).thenReturn(availableItem());
        when(favoriteMapper.selectCount(any())).thenReturn(1L);

        assertTrue(favoriteService.add(1L));

        verify(favoriteMapper, never()).insert(any(ItemFavorite.class));
    }

    @Test
    @DisplayName("异常：下架或待审核物品不可收藏")
    void addRejectsUnavailableItem() {
        when(shareItemMapper.selectById(1L)).thenReturn(ShareItem.builder()
                .id(1L).ownerId(2L).status(3).title("已下架").build());

        assertThrows(ItemNotAvailableException.class, () -> favoriteService.add(1L));
        verify(favoriteMapper, never()).insert(any(ItemFavorite.class));
    }

    @Test
    @DisplayName("正常：取消收藏执行删除并返回 false")
    void removeDeletesFavorite() {
        assertFalse(favoriteService.remove(1L));

        verify(favoriteMapper).delete(any());
    }

    @Test
    @DisplayName("正常：我的收藏分页补充状态与成色描述")
    void pageMineFillsDescriptions() {
        ItemVO item = ItemVO.builder().id(1L).status(1).conditionLevel(2).build();
        Page<ItemVO> page = new Page<>();
        page.setTotal(1);
        page.setRecords(List.of(item));
        when(favoriteMapper.selectFavoritePage(any(), any())).thenReturn(page);

        var result = favoriteService.pageMine(new FavoritePageQueryDTO());

        assertEquals(1L, result.getTotal());
        ItemVO record = (ItemVO) result.getRecords().get(0);
        assertEquals("良好", record.getConditionDesc());
        assertEquals("可借", record.getStatusDesc());
    }
}
