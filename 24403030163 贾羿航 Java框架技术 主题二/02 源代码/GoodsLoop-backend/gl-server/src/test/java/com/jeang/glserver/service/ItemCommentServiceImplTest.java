package com.jeang.glserver.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jeang.glcommon.context.BaseContext;
import com.jeang.glcommon.exception.BaseException;
import com.jeang.glcommon.exception.ItemNotAvailableException;
import com.jeang.glcommon.exception.ItemNotFoundException;
import com.jeang.glpojo.entity.ItemComment;
import com.jeang.glpojo.entity.ShareItem;
import com.jeang.glpojo.vo.ItemCommentVO;
import com.jeang.glserver.mapper.ItemCommentMapper;
import com.jeang.glserver.mapper.ShareItemMapper;
import com.jeang.glserver.service.impl.ItemCommentServiceImpl;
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

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ItemCommentServiceImplTest {

    @Mock
    private ItemCommentMapper commentMapper;

    @Mock
    private ShareItemMapper shareItemMapper;

    @InjectMocks
    private ItemCommentServiceImpl itemCommentService;

    @BeforeAll
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), ItemComment.class);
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

    private ShareItem visibleItem() {
        return ShareItem.builder().id(8L).ownerId(5L).status(1).title("电路实验工具箱").build();
    }

    private void stubInsertAssignId(long id) {
        when(commentMapper.insert(any(ItemComment.class))).thenAnswer(invocation -> {
            ItemComment entity = invocation.getArgument(0);
            entity.setId(id);
            return 1;
        });
    }

    @Test
    @DisplayName("正常：发布顶层评论去除首尾空白并写入评论记录")
    void submitTrimsContentAndInserts() {
        when(shareItemMapper.selectById(8L)).thenReturn(visibleItem());
        stubInsertAssignId(100L);
        ItemCommentVO created = new ItemCommentVO();
        created.setId(100L);
        created.setItemId(8L);
        created.setParentId(0L);
        created.setUserId(3L);
        created.setUserName("王雨桐");
        created.setContent("万用表是全新的吗？");
        created.setCreateTime(LocalDateTime.now());
        when(commentMapper.selectCommentById(100L)).thenReturn(created);

        ItemCommentVO vo = itemCommentService.submit(8L, "  万用表是全新的吗？  ", null);

        ArgumentCaptor<ItemComment> captor = ArgumentCaptor.forClass(ItemComment.class);
        verify(commentMapper).insert(captor.capture());
        assertEquals(3L, captor.getValue().getUserId());
        assertEquals(8L, captor.getValue().getItemId());
        assertEquals(0L, captor.getValue().getParentId());
        assertNull(captor.getValue().getReplyToUserId());
        assertEquals("万用表是全新的吗？", captor.getValue().getContent());
        assertNotNull(vo);
        assertEquals(100L, vo.getId());
    }

    @Test
    @DisplayName("正常：回复顶层评论挂到该评论下并记录被回复人")
    void replyToTopLevelCommentSetsParentAndTarget() {
        when(shareItemMapper.selectById(8L)).thenReturn(visibleItem());
        when(commentMapper.selectById(1L)).thenReturn(ItemComment.builder()
                .id(1L).itemId(8L).parentId(0L).userId(4L).content("原评论").build());
        stubInsertAssignId(101L);
        when(commentMapper.selectCommentById(101L)).thenReturn(new ItemCommentVO());

        itemCommentService.submit(8L, "同问，也想了解一下", 1L);

        ArgumentCaptor<ItemComment> captor = ArgumentCaptor.forClass(ItemComment.class);
        verify(commentMapper).insert(captor.capture());
        assertEquals(1L, captor.getValue().getParentId());
        assertEquals(4L, captor.getValue().getReplyToUserId());
        assertEquals(3L, captor.getValue().getUserId());
    }

    @Test
    @DisplayName("正常：回复某条回复时仍归并到顶层评论并指向该回复作者")
    void replyToNestedReplyGroupsUnderRoot() {
        when(shareItemMapper.selectById(8L)).thenReturn(visibleItem());
        when(commentMapper.selectById(11L)).thenReturn(ItemComment.builder()
                .id(11L).itemId(8L).parentId(1L).userId(5L).content("回复内容").build());
        stubInsertAssignId(102L);
        when(commentMapper.selectCommentById(102L)).thenReturn(new ItemCommentVO());

        itemCommentService.submit(8L, "谢谢物主解答", 11L);

        ArgumentCaptor<ItemComment> captor = ArgumentCaptor.forClass(ItemComment.class);
        verify(commentMapper).insert(captor.capture());
        assertEquals(1L, captor.getValue().getParentId());
        assertEquals(5L, captor.getValue().getReplyToUserId());
    }

    @Test
    @DisplayName("异常：回复不存在或其他物品的评论被拒绝")
    void replyRejectsMissingOrForeignComment() {
        when(shareItemMapper.selectById(8L)).thenReturn(visibleItem());
        when(commentMapper.selectById(99L)).thenReturn(null);

        assertThrows(BaseException.class, () -> itemCommentService.submit(8L, "回复不存在的评论", 99L));
        verify(commentMapper, never()).insert(any(ItemComment.class));

        when(commentMapper.selectById(3L)).thenReturn(ItemComment.builder()
                .id(3L).itemId(1L).parentId(0L).userId(4L).content("其他物品的评论").build());

        assertThrows(BaseException.class, () -> itemCommentService.submit(8L, "跨物品回复", 3L));
        verify(commentMapper, never()).insert(any(ItemComment.class));
    }

    @Test
    @DisplayName("异常：空白评论内容被拒绝且不写入")
    void submitRejectsBlankContent() {
        when(shareItemMapper.selectById(8L)).thenReturn(visibleItem());

        assertThrows(BaseException.class, () -> itemCommentService.submit(8L, "   ", null));
        verify(commentMapper, never()).insert(any(ItemComment.class));
    }

    @Test
    @DisplayName("边界：超过 500 字符的评论被拒绝")
    void submitRejectsTooLongContent() {
        when(shareItemMapper.selectById(8L)).thenReturn(visibleItem());
        String content = "评".repeat(501);

        assertThrows(BaseException.class, () -> itemCommentService.submit(8L, content, null));
        verify(commentMapper, never()).insert(any(ItemComment.class));
    }

    @Test
    @DisplayName("异常：已下架或待审核物品不可发布评论")
    void submitRejectsUnavailableItem() {
        when(shareItemMapper.selectById(8L)).thenReturn(ShareItem.builder()
                .id(8L).ownerId(5L).status(3).title("已下架").build());

        assertThrows(ItemNotAvailableException.class, () -> itemCommentService.submit(8L, "还能借吗", null));
        verify(commentMapper, never()).insert(any(ItemComment.class));
    }

    @Test
    @DisplayName("异常：物品不存在时评论分页抛出物品不存在异常")
    void pageRejectsMissingItem() {
        when(shareItemMapper.selectById(99L)).thenReturn(null);

        assertThrows(ItemNotFoundException.class, () -> itemCommentService.page(99L, 1, 5));
        verify(commentMapper, never()).selectTopLevelPage(any(), eq(99L));
    }

    @Test
    @DisplayName("正常：评论分页为顶层评论挂载回复列表")
    void pageGroupsRepliesUnderTopLevel() {
        when(shareItemMapper.selectById(8L)).thenReturn(visibleItem());
        ItemCommentVO root = new ItemCommentVO();
        root.setId(1L);
        root.setItemId(8L);
        root.setParentId(0L);
        root.setUserName("王雨桐");
        root.setContent("配件齐全吗？");
        Page<ItemCommentVO> page = new Page<>();
        page.setTotal(1);
        page.setRecords(List.of(root));
        when(commentMapper.selectTopLevelPage(any(), eq(8L))).thenReturn(page);

        ItemCommentVO reply = new ItemCommentVO();
        reply.setId(2L);
        reply.setItemId(8L);
        reply.setParentId(1L);
        reply.setUserName("赵敏");
        reply.setReplyToUserName("王雨桐");
        reply.setContent("配件齐全");
        when(commentMapper.selectRepliesByRootIds(anyList())).thenReturn(List.of(reply));

        var result = itemCommentService.page(8L, 1, 5);

        assertEquals(1L, result.getTotal());
        ItemCommentVO record = (ItemCommentVO) result.getRecords().get(0);
        assertEquals(1, record.getReplies().size());
        assertEquals("配件齐全", record.getReplies().get(0).getContent());
        assertEquals(1L, record.getReplies().get(0).getParentId());
    }
}
