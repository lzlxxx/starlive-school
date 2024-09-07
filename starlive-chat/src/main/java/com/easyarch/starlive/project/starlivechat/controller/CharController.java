package com.easyarch.starlive.project.starlivechat.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/chat")
public class CharController {
    @GetMapping("/test")
    public String test() {
        return "Chat Server is running!";
    }

}
