package com.easyarch.starlive.project.starliveuser;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.context.config.annotation.RefreshScope;

@SpringBootApplication
@RefreshScope
public class StarliveUserApplication {

    public static void main(String[] args) {
        SpringApplication.run(StarliveUserApplication.class, args);
    }

}
