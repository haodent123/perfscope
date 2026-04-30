package org.jeecg.modules.loadcalc.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class DataInitializer implements CommandLineRunner {

    @Override
    public void run(String... args) {
        log.info("Pier2Pier 3D Load Calculator started successfully");
        log.info("Available endpoints under /api/calculations");
    }
}
