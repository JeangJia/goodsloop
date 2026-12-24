package com.jeang.glcommon.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * JWT 令牌配置
 */
@Component
@ConfigurationProperties(prefix = "gl.jwt")
@Data
public class JwtProperties {

    /**
     * 签名秘钥
     */
    private String secretKey;

    /**
     * 过期时间（毫秒）
     */
    private long ttl;

    /**
     * 前端传递令牌的请求头名称
     */
    private String tokenName;
}
