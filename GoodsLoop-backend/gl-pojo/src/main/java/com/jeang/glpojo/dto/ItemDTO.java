package com.jeang.glpojo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
@Schema(description = "物品发布/编辑参数")
public class ItemDTO implements Serializable {

    @Schema(description = "物品ID，编辑时必填")
    private Long id;

    @NotNull(message = "请选择物品分类")
    private Long categoryId;

    @NotBlank(message = "物品名称不能为空")
    @Size(max = 100, message = "物品名称不能超过 100 个字符")
    private String title;

    @Size(max = 1000, message = "物品描述不能超过 1000 个字符")
    private String description;

    @Size(max = 500, message = "封面图地址过长")
    private String coverImage;

    @NotNull(message = "请选择物品成色")
    @Min(value = 1, message = "成色取值为 1-4")
    @Max(value = 4, message = "成色取值为 1-4")
    private Integer conditionLevel;

    @DecimalMin(value = "0.00", message = "押金不能为负数")
    @DecimalMax(value = "99999999.99", message = "押金金额过大")
    @Digits(integer = 8, fraction = 2, message = "押金最多 8 位整数、2 位小数")
    private BigDecimal deposit;

    @DecimalMin(value = "0.00", message = "物品价值不能为负数")
    @DecimalMax(value = "99999999.99", message = "物品价值金额过大")
    @Digits(integer = 8, fraction = 2, message = "物品价值最多 8 位整数、2 位小数")
    private BigDecimal itemValue;

    @Size(max = 500, message = "可借说明不能超过 500 个字符")
    private String borrowNote;

    @Size(max = 100, message = "取还地点不能超过 100 个字符")
    private String pickupLocation;
}
