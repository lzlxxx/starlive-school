package com.easyarch.starlive.project.starlivelive;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.context.config.annotation.RefreshScope;

@SpringBootApplication
@RefreshScope
public class StarliveLiveApplication {

    public static void main(String[] args) {
        SpringApplication.run(StarliveLiveApplication.class, args);
    }

}
