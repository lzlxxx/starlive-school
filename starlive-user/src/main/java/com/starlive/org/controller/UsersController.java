package com.starlive.org.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.starlive.org.Vo.ExistVo;
import com.starlive.org.Vo.UserVo;
import com.starlive.org.result.Result;
import com.starlive.org.result.WebResult;
import com.starlive.org.result.WebResultUtil;
import com.starlive.org.service.IUsersService;
import com.starlive.org.util.StringUtil;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiOperation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import net.sf.jsqlparser.statement.select.KSQLWindow;
import org.bouncycastle.cms.PasswordRecipient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.connection.ReturnType;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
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
    @Autowired
    private RedisTemplate redisTemplate;
    @Value("${cache.ttl}")
    private Long cacheTtl;

    @GetMapping("exist")
    @Operation(summary = "手机号是否存在")
    public WebResult exist(@RequestParam("tel") String phone) {
        if(StringUtil.isValidPhoneNumber(phone)) {
            //RequestContextHolder.getRequestAttributes().getAttribute("requestId", RequestAttributes.SCOPE_REQUEST);获取请求id
            String cacheKey = "user:" + phone;
            Integer cacheValue = (Integer) redisTemplate.opsForValue().get(cacheKey);
            if (cacheValue != null && cacheValue == 1) {
                return WebResultUtil.success(new ExistVo(cacheValue));
            }
            //  防止缓存击穿，尝试获取分布式锁
            String lockKey = "lock:" + phone;
            String lockValue = UUID.randomUUID().toString();
            Boolean isLockAcquired = redisTemplate.opsForValue().setIfAbsent(lockKey, lockValue, 10, TimeUnit.SECONDS); // 10秒锁定

            try {
                if (Boolean.TRUE.equals(isLockAcquired)) {
                    // 再次检查缓存，双重检查，防止多个线程等待锁之后重复查询数据库
                    cacheValue = (Integer) redisTemplate.opsForValue().get(cacheKey);
                    if (cacheValue != null && cacheValue != 0) {
                        return WebResultUtil.success(new ExistVo(cacheValue));
                    }

                    int phoneExist = usersService.exist(phone).getIsExist();

                    //  将结果写入缓存，并设置缓存时间
                    redisTemplate.opsForValue().set(cacheKey, phoneExist, cacheTtl, TimeUnit.SECONDS);

                    return WebResultUtil.success(new ExistVo(phoneExist));
                } else {
                    //  如果获取锁失败，短暂休眠后重试从缓存获取

                    for (int i = 0; i < 5; i++) {
                        Thread.sleep(100);
                        cacheValue = (Integer) redisTemplate.opsForValue().get(cacheKey);
                        if (cacheValue != null && cacheValue == 1) {
                            return WebResultUtil.success(new ExistVo(cacheValue));
                        }
                    }
                    return WebResultUtil.failure("500", "服务繁忙，请稍等");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                //释放锁，使用 Lua 脚本保证原子性
                // Lua 脚本
                String luaScript = "if redis.call('get', KEYS[1]) == ARGV[1] then " +
                        "return redis.call('del', KEYS[1]) " +
                        "else return 0 end";

                // 执行 Lua 脚本
                redisTemplate.execute((RedisCallback<Long>) connection -> {
                    return connection.eval(
                            luaScript.getBytes(),           // Lua 脚本
                            ReturnType.INTEGER,             // 返回类型
                            1,                              // 键的数量
                            lockKey.getBytes(),             // 锁的 Key
                            lockValue.getBytes()            // 锁的 Value
                    );
                });

            }
        }
        return WebResultUtil.failure("400","入参不是手机号");

    }

    @GetMapping("info")
    @Operation(summary = "用户信息")
    public WebResult info(@RequestParam("tel") String phone) throws JsonProcessingException {
        String cacheKey = "userinfo:" + phone;
        ObjectMapper objectMapper = new ObjectMapper();
        UserVo userVo=null;
        String userVoJson = (String) redisTemplate.opsForValue().get(cacheKey);
        if(userVoJson != null) {
            userVo = objectMapper.readValue(userVoJson, UserVo.class);
            if (userVo != null) {
                return WebResultUtil.success(userVo);
            }
        }

        String lockKey = "lockinfo:" + phone;
        String lockValue=UUID.randomUUID().toString();
        try {
            Boolean isLockAcquired = redisTemplate.opsForValue().setIfAbsent(lockKey, lockValue, 10, TimeUnit.SECONDS);
            if (Boolean.TRUE.equals(isLockAcquired)) {
                userVo=(UserVo) redisTemplate.opsForValue().get(cacheKey);
                if (userVo != null) {
                    return WebResultUtil.success(userVo);
                }
                userVo=usersService.getInfo(phone);
                if(userVo==null) {
                    redisTemplate.opsForValue().set(cacheKey, new UserVo(),5,TimeUnit.MINUTES);
                    return WebResultUtil.failure("400","用户不存在");
                }
                userVoJson = objectMapper.writeValueAsString(userVo);
                redisTemplate.opsForValue().set(cacheKey, userVoJson, 60, TimeUnit.MINUTES);
            }else {
                for(int i=0;i<5;i++){
                    Thread.sleep(100);
                    userVo=(UserVo) redisTemplate.opsForValue().get(cacheKey);
                    if (userVo != null) {
                        return WebResultUtil.success(userVo);
                    }
                    return WebResultUtil.failure("500","服务繁忙，请稍等");
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        } finally {
            // Lua 脚本
            String luaScript = "if redis.call('get', KEYS[1]) == ARGV[1] then " +
                    "return redis.call('del', KEYS[1]) " +
                    "else return 0 end";
            // 执行 Lua 脚本
            redisTemplate.execute((RedisCallback<Long>) connection -> {
                return connection.eval(
                        luaScript.getBytes(),           // Lua 脚本
                        ReturnType.INTEGER,             // 返回类型
                        1,                              // 键的数量
                        lockKey.getBytes(),             // 锁的 Key
                        lockValue.getBytes()            // 锁的 Value
                );
            });
        }


        return WebResultUtil.success(userVo);

    }

    @GetMapping("change/name")
    @Operation(summary = "修改用户名")
    public WebResult changeName(@RequestParam("userId") String userId,@RequestParam("newName") String newName) {
        usersService.changName(userId,newName);
        return WebResultUtil.success();
    }

    @PostMapping("/upload")
    @Operation(summary = "更改用户头像")
    public WebResult uploadFile(@RequestParam("file") MultipartFile file,@RequestParam("userId") String userId) {
        Long id=Long.parseLong(userId);
        String url = usersService.uploadImage(file,id);
        if(url.equals("error")){
            Map<String, String> response = new HashMap<>();
            response.put("url", url);
            return WebResultUtil.success(response);
        }else
            return WebResultUtil.failure("400","图片格式不符合jpg/png");

    }

}
