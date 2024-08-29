package com.easyarch.starlive.project.starlivechat;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.context.config.annotation.RefreshScope;

@SpringBootApplication
@RefreshScope
public class StarliveChatApplication {

    public static void main(String[] args) {
        SpringApplication.run(StarliveChatApplication.class, args);
    }

}
