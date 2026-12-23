package com.jeang.glserver.controller.user;

import com.jeang.glcommon.result.PageResult;
import com.jeang.glcommon.result.Result;
import com.jeang.glpojo.dto.ItemCommentDTO;
import com.jeang.glpojo.vo.ItemCommentVO;
import com.jeang.glserver.service.ItemCommentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户端物品评论
 */
@RestController
@RequestMapping("/user/item/{itemId}/comments")
@Slf4j
@Tag(name = "用户端-物品评论")
public class ItemCommentController {

    @Autowired
    private ItemCommentService itemCommentService;

    @GetMapping
    @Operation(summary = "物品评论分页")
    public Result<PageResult> page(@PathVariable Long itemId,
                                   @RequestParam(defaultValue = "1") Integer page,
                                   @RequestParam(defaultValue = "10") Integer pageSize) {
        return Result.success(itemCommentService.page(itemId, page, pageSize));
    }

    @PostMapping
    @Operation(summary = "发布物品评论或回复")
    public Result<ItemCommentVO> submit(@PathVariable Long itemId,
                                        @RequestBody @Valid ItemCommentDTO commentDTO) {
        return Result.success(itemCommentService.submit(itemId, commentDTO.getContent(), commentDTO.getParentId()));
    }
}
