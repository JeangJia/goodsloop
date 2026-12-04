package com.jeang.glpojo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

@Data
@Schema(description = "收藏分页查询参数")
public class FavoritePageQueryDTO implements Serializable {

    private Integer page = 1;

    private Integer pageSize = 10;
}
