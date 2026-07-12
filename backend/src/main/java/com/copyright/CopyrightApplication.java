package com.copyright;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@MapperScan("com.copyright.mapper")
@EnableScheduling
public class CopyrightApplication {

    public static void main(String[] args) {
        SpringApplication.run(CopyrightApplication.class, args);
    }
}
