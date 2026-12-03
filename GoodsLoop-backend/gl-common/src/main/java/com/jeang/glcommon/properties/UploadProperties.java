package com.jeang.glcommon.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 本地文件上传配置
 */
@Component
@ConfigurationProperties(prefix = "gl.upload")
@Data
public class UploadProperties {

    /**
     * 文件存储目录
     */
    private String path = "./uploads/";

    /**
     * 访问前缀
     */
    private String urlPrefix = "/uploads/";
}
