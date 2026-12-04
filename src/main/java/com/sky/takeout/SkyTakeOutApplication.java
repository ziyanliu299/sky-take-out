package com.sky.takeout;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.sky.takeout.mapper")
public class SkyTakeOutApplication {
    public static void main(String[] args) {
        SpringApplication.run(SkyTakeOutApplication.class, args);
    }
}
