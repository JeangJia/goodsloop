package com.jeang.glserver.config;

import com.jeang.glcommon.json.JacksonObjectMapper;
import com.jeang.glcommon.properties.UploadProperties;
import com.jeang.glserver.interceptor.AdminRoleInterceptor;
import com.jeang.glserver.interceptor.JwtTokenInterceptor;
import com.jeang.glserver.interceptor.StudentRoleInterceptor;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;
import java.util.List;

/**
 * 配置类，注册 web 层相关组件
 */
@Configuration
@Slf4j
public class WebMvcConfiguration implements WebMvcConfigurer {

    @Autowired
    private JwtTokenInterceptor jwtTokenInterceptor;

    @Autowired
    private StudentRoleInterceptor studentRoleInterceptor;

    @Autowired
    private AdminRoleInterceptor adminRoleInterceptor;

    @Autowired
    private UploadProperties uploadProperties;

    /**
     * 注册自定义拦截器
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        log.info("开始注册自定义拦截器...");
        registry.addInterceptor(jwtTokenInterceptor)
                .addPathPatterns("/user/**", "/admin/**")
                .excludePathPatterns("/user/auth/login", "/user/auth/register", "/admin/auth/login");

        registry.addInterceptor(studentRoleInterceptor)
                .addPathPatterns("/user/**")
                .excludePathPatterns("/user/auth/login", "/user/auth/register");

        registry.addInterceptor(adminRoleInterceptor)
                .addPathPatterns("/admin/**")
                .excludePathPatterns("/admin/auth/login");
    }

    /**
     * 本地图片访问映射
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String absolutePath = Paths.get(uploadProperties.getPath()).toAbsolutePath().normalize().toString();
        registry.addResourceHandler(uploadProperties.getUrlPrefix() + "**")
                .addResourceLocations("file:" + absolutePath + "/");
    }

    /**
     * 跨域配置（开发环境）
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .maxAge(3600);
    }

    /**
     * 统一时间格式
     */
    @Override
    public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
        MappingJackson2HttpMessageConverter converter = new MappingJackson2HttpMessageConverter();
        converter.setObjectMapper(new JacksonObjectMapper());
        converters.add(0, converter);
    }

    /**
     * 通过 knife4j(OpenAPI3) 生成接口文档，地址：http://localhost:8080/doc.html
     */
    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI().info(new Info()
                .title("GoodsLoop 校园闲置物品共享与循环利用系统接口文档")
                .version("1.0")
                .description("校园物品共享平台接口文档"));
    }
}
