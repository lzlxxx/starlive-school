package com.starlive.org.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.starlive.org.vo.ExistVo;
import com.starlive.org.vo.UserVo;
import com.starlive.org.result.WebResult;
import com.starlive.org.result.WebResultUtil;
import com.starlive.org.service.IUsersService;
import com.starlive.org.util.StringUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.connection.ReturnType;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * <p>
 *  前端控制器
 * </p>
 *
 * @author meng
 * @since 2024-10-13
 */
@RestController
@Tag(name = "用户接口")
@RequestMapping("/user")
public class UsersController {


    @Autowired
    private IUsersService usersService;

    @Value("${cache.ttl}")
    private Long cacheTtl;

    @GetMapping("exist")
    @Operation(summary = "手机号是否存在")
    public WebResult exist(@RequestParam("tel") String phone) {
        if(StringUtil.isValidPhoneNumber(phone)) {
            //RequestContextHolder.getRequestAttributes().getAttribute("requestId", RequestAttributes.SCOPE_REQUEST);获取请求id

            ExistVo exist=usersService.exist(phone);
            if(exist.getIsExist()==1) {
                return WebResultUtil.success(exist);
            } else if(exist.getIsExist()==4) {
                return WebResultUtil.failure("500", "服务繁忙，请稍等");
                }
            }
            return WebResultUtil.failure("400","入参不是手机号");
    }

    @GetMapping("info")
    @Operation(summary = "用户信息")
    public WebResult info(@RequestParam("tel") String phone) throws JsonProcessingException {
       UserVo userVo=usersService.getInfo(phone);
       if(userVo!=null) {
           return WebResultUtil.success(userVo);
       }
       return WebResultUtil.failure("400","用户信息不存在");

    }

    @GetMapping("change/name")
    @Operation(summary = "修改用户名")
    public WebResult changeName(@RequestParam("userId") String userId,@RequestParam("newName") String newName) throws JsonProcessingException {
        String code=usersService.changeName(userId,newName);
        if(code.equals("200")){
            return WebResultUtil.success();
        }else {
            return WebResultUtil.failure("400","用户不存在");
        }

    }

    @PostMapping("/upload")
    @Operation(summary = "更改用户头像")
    public WebResult uploadFile(@RequestParam("file") MultipartFile file,@RequestParam("userId") String userId) {
        Long id=Long.parseLong(userId);
        String url = usersService.uploadImage(file,id);
        if((url.equals("400"))){
            return WebResultUtil.failure("400","图片格式不符合jpg/png");
        }else{
            Map<String, String> response = new HashMap<>();
            response.put("url", url);
            return WebResultUtil.success(response);
        }


    }

}
