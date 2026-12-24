package com.jeang.glserver;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * 校园闲置物品共享与循环利用系统启动类
 */
@SpringBootApplication(scanBasePackages = "com.jeang")
@EnableTransactionManagement
@EnableScheduling
@Slf4j
public class GoodsLoopApplication {

    public static void main(String[] args) {
        SpringApplication.run(GoodsLoopApplication.class, args);
        log.info("goodsloop server started");
    }
}
