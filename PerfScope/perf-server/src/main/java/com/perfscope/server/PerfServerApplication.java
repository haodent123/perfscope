package com.perfscope.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PerfServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(PerfServerApplication.class, args);
    }
}
