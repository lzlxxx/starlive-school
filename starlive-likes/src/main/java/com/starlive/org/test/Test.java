package com.starlive.org.test;

import com.starlive.org.enity.User;
import com.starlive.org.util.RedisUtil;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;

@RestController
@RequestMapping("/test")
public class Test {

    @Resource
    private RedisUtil redisUtil;

    @GetMapping("/t1")
    public String test(){
        User user = new User();
        user.setBio("134");

        User user1 = new User();
        user.setBio("134");

        ArrayList<User> users = new ArrayList<>();
        users.add(user);
        users.add(user1);

        redisUtil.lpush("k5", users);
        System.out.println(redisUtil.lpop("k5"));
        return "成功";
    }
}
