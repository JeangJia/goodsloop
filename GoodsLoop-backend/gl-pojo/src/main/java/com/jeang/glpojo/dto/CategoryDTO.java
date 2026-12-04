package com.jeang.glpojo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

@Data
@Schema(description = "物品分类参数")
public class CategoryDTO implements Serializable {

    private Long id;

    @NotBlank(message = "分类名称不能为空")
    @Size(max = 50, message = "分类名称不能超过 50 个字符")
    private String name;

    @Size(max = 50, message = "图标标识过长")
    private String icon;

    @Min(value = 0, message = "排序号不能为负数")
    private Integer sort;

    @Min(value = 0, message = "状态只能为启用或停用")
    @Max(value = 1, message = "状态只能为启用或停用")
    @Schema(description = "状态：1-启用，0-停用")
    private Integer status;
}
