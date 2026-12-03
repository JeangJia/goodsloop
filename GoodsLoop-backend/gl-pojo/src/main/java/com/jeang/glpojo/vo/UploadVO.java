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
@Schema(description = "文件上传结果")
public class UploadVO implements Serializable {

    @Schema(description = "可访问的文件地址")
    private String url;

    @Schema(description = "原始文件名")
    private String fileName;
}
