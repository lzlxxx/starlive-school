package com.starlive.org.controller;

import com.starlive.org.result.Result;
import com.starlive.org.service.IUsersService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

/**
 * <p>
 *  前端控制器
 * </p>
 *
 * @author meng
 * @since 2024-10-13
 */
@RestController
@RequestMapping("/user")
public class UsersController {


    @Autowired
    private IUsersService usersService;

    @GetMapping("exist")
    public Result exist(@RequestParam("tel") String phone) {

        return Result.ok(usersService.exist(phone));

    }

    @GetMapping("info")
    public Result info(@RequestParam("tel") String phone) {
        return Result.ok(usersService.getInfo(phone));

    }

    @GetMapping("change/name")
    public Result changeName(@RequestParam("userId") String userId,@RequestParam("newName") String newName) {
        usersService.changName(userId,newName);
        return Result.ok();
    }

    @PostMapping("/upload")
    public Result uploadFile(@RequestParam("file") MultipartFile file,@RequestParam("userId") String userId) {
        Long id=Long.parseLong(userId);
        String url = usersService.uploadImage(file,id);
        Map<String, String> response = new HashMap<>();
        response.put("url", url);
        return Result.ok(response);
    }

}
