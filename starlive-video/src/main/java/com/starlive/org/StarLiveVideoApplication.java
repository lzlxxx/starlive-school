package com.starlive.org;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.starlive.org.mapper")
public class StarLiveVideoApplication {

    public static void main(String[] args) {
        SpringApplication.run(StarLiveVideoApplication.class, args);
    }

}