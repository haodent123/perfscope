package com.yisu.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class YisuServerApplication {
    public static void main(String[] args) {
        SpringApplication.run(YisuServerApplication.class, args);
    }
}
