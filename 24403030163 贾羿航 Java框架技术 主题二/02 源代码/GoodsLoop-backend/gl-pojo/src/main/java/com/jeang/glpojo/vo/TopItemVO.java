package com.jeang.glpojo.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "热门物品")
public class TopItemVO implements Serializable {

    private Long itemId;

    private String title;

    private String coverImage;

    private Long borrowCount;
}
