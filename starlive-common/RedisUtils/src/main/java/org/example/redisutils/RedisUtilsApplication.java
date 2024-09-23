package org.example.redisutils;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;

@SpringBootApplication
public class RedisUtilsApplication {
	public static void main(String[] args) {

		ApplicationContext context = SpringApplication.run(RedisUtilsApplication.class, args);

	}
}
