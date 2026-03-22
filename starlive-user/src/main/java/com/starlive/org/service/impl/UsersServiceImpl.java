package com.starlive.org.service.impl;

import cn.hutool.core.date.DateUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.starlive.org.mapper.VideoMapper;
import com.starlive.org.util.RedisUtil;
import com.starlive.org.vo.ExistVo;
import com.starlive.org.vo.UserVo;
import com.starlive.org.exception.ServiceException;
import com.starlive.org.entity.Followers;
import com.starlive.org.entity.GeoPoint;
import com.starlive.org.entity.Users;
import com.starlive.org.mapper.FollowersMapper;
import com.starlive.org.mapper.UsersMapper;
import com.starlive.org.service.IUsersService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.starlive.org.vo.WorkInfoListVo;
import com.starlive.org.vo.WorkInfoVo;
import io.minio.*;
import io.minio.errors.MinioException;
import io.minio.http.Method;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.util.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.Date;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;


/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author meng
 * @since 2024-10-11
 */
@Service
public class UsersServiceImpl extends ServiceImpl<UsersMapper, Users> implements IUsersService {

    public static final Random random=new Random();
    private static final int Time=60;

    @Autowired
    private FollowersMapper followersMapper;

    @Autowired
    private VideoMapper videoMapper;

    @Autowired
    private RedisUtil redisUtil;

    @Autowired
    private MinioClient minioClient;

    @Value("${minio.bucketName}")
    private String bucketName;

    @Value("${minio.endpoint}")
    private String minioEndpoint;

    private String normalizeMinioUrl(String url) {
        if (!StringUtils.hasText(url)) {
            return url;
        }
        if (!StringUtils.hasText(minioEndpoint)) {
            return url;
        }

        String trimmedEndpoint = minioEndpoint.endsWith("/") ? minioEndpoint.substring(0, minioEndpoint.length() - 1) : minioEndpoint;
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            if (url.startsWith("/")) {
                return trimmedEndpoint + url;
            }
            return trimmedEndpoint + "/" + url;
        }

        int schemeIdx = url.indexOf("://");
        int firstSlash = schemeIdx >= 0 ? url.indexOf('/', schemeIdx + 3) : -1;
        if (firstSlash < 0) {
            return url;
        }
        String pathAndQuery = url.substring(firstSlash);
        return trimmedEndpoint + pathAndQuery;
    }

    @Override
    public ExistVo exist(String phone) {

        // 0：用户不存在，1：用户存在
        String cacheKey = "user:" + phone;
        Integer cacheValue = (Integer) redisUtil.get(cacheKey);
        if (cacheValue != null) {
            return new ExistVo(cacheValue);
        }

        Users u = baseMapper.selectByPhone(phone);
        int phoneExist = (u != null) ? 1 : 0;
        redisUtil.set(cacheKey, phoneExist, 60, TimeUnit.MINUTES);
        return new ExistVo(phoneExist);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVo register(String phone, String password) throws JsonProcessingException {
        if (phone == null || phone.trim().isEmpty()) {
            throw new ServiceException("手机号不能为空");
        }
        if (password == null || password.trim().isEmpty()) {
            throw new ServiceException("密码不能为空");
        }

        Users existing = baseMapper.selectByPhone(phone);
        String hashed = sha256Hex(password);

        if (existing != null) {
            // 兼容历史：曾经自动注册过但未设置密码
            if (existing.getPassword() == null || existing.getPassword().trim().isEmpty()) {
                baseMapper.updatePasswordByPhone(phone, hashed);
            } else {
                throw new ServiceException("手机号已注册");
            }
        } else {
            Users user = new Users();
            user.setPhone(phone);
            user.setPassword(hashed);
            user.setUsername("用户" + random.nextInt(1000));
            user.setLocation(new GeoPoint(116.4074, 39.9042));
            baseMapper.addUser(user);

            Users u = baseMapper.selectByPhone(phone);
            Followers followers = new Followers();
            followers.setFollowerId(u.getUserId());
            followers.setFollowedId(u.getUserId());
            followersMapper.insertFollowers(followers);
        }

        redisUtil.delete("user:" + phone);
        redisUtil.delete("userinfo:" + phone);
        return getInfo(phone);
    }

    @Override
    public UserVo login(String phone, String password) throws JsonProcessingException {
        if (phone == null || phone.trim().isEmpty()) {
            throw new ServiceException("手机号不能为空");
        }
        if (password == null || password.trim().isEmpty()) {
            throw new ServiceException("密码不能为空");
        }

        Users u = baseMapper.selectByPhone(phone);
        if (u == null) {
            throw new ServiceException("手机号未注册");
        }
        if (u.getPassword() == null || u.getPassword().trim().isEmpty()) {
            throw new ServiceException("该账号未设置密码，请先注册设置密码");
        }

        String hashed = sha256Hex(password);
        if (!hashed.equals(u.getPassword())) {
            throw new ServiceException("密码错误");
        }

        return getInfo(phone);
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    @Override
    public Users getUser(Long userId) {
        Users user = baseMapper.getUser(userId);
        if (user != null) {
            user.setAvatarUrl(normalizeMinioUrl(user.getAvatarUrl()));
        }
        return user;
    }

    @Override
    public UserVo getInfo(String phone) throws JsonProcessingException {
        String cacheKey = "userinfo:" + phone;
        ObjectMapper objectMapper = new ObjectMapper();

        String userVoJson = (String) redisUtil.get(cacheKey);
        if (userVoJson != null) {
            UserVo cached = objectMapper.readValue(userVoJson, UserVo.class);
            if (cached != null) {
                cached.setAvatarUrl(normalizeMinioUrl(cached.getAvatarUrl()));
            }
            return cached;
        }

        Users u = baseMapper.selectByPhone(phone);
        if (u == null) return null;

        UserVo userVo = new UserVo();
        userVo.setUserName(u.getUsername());
        userVo.setUserId(u.getUserId());
        userVo.setBio(u.getBio());
        userVo.setAvatarUrl(normalizeMinioUrl(u.getAvatarUrl()));

        userVoJson = objectMapper.writeValueAsString(userVo);
        redisUtil.set(cacheKey, userVoJson, Time, TimeUnit.MINUTES);

        return userVo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVo changeName(String userId, String newName) throws JsonProcessingException {
        Long id = Long.parseLong(userId);

        Users user = baseMapper.selectByUserId(id);
        if (user == null) return null;

        baseMapper.updateUserName(newName, id);
        user = baseMapper.selectByUserId(id);
        if (user == null) return null;

        UserVo userVo = new UserVo();
        userVo.setBio(user.getBio());
        userVo.setUserName(user.getUsername());
        userVo.setUserId(user.getUserId());
        userVo.setAvatarUrl(normalizeMinioUrl(user.getAvatarUrl()));

        String cacheKey = "userinfo:" + user.getPhone();
        redisUtil.delete(cacheKey);

        return userVo;
    }




    @Override
    public UserVo uploadImage(MultipartFile file, Long userId) throws JsonProcessingException {
        try {
            if(!"image/png".equals(file.getContentType()) &&
               !"image/jpeg".equals(file.getContentType()) &&
               !"image/jpg".equals(file.getContentType())) {
                return null;
            }

            String suffix = file.getOriginalFilename().substring(file.getOriginalFilename().lastIndexOf("."));
            String uFileName = "user_" + userId + suffix;

            InputStream inputStream = file.getInputStream();
            long fileSize = file.getSize();

            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(uFileName)
                            .stream(inputStream, fileSize, -1)
                            .contentType(file.getContentType())
                            .build()
            );

            String url = String.format("%s/%s/%s?t=%d", minioEndpoint, bucketName, uFileName, System.currentTimeMillis());
            baseMapper.updateUserUrl(userId, url);

            Users user = baseMapper.selectByUserId(userId);
            if (user == null) return null;

            redisUtil.delete("userinfo:" + user.getPhone());

            UserVo userVo = new UserVo();
            userVo.setUserName(user.getUsername());
            userVo.setUserId(user.getUserId());
            userVo.setBio(user.getBio());
            userVo.setAvatarUrl(url);

            return userVo;

        } catch (MinioException e) {
            throw new RuntimeException("上传文件到 MinIO 失败: " + e.getMessage());
        } catch (Exception e) {
            throw new RuntimeException("上传文件失败", e);
        }
    }



    public String getObjectURL(String bucketName, String objectName) throws Exception{
        String url = minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                .bucket(bucketName)
                .object(objectName)
                .method(Method.GET)
                .build());
        System.out.println(url);
        return url;
    }

    @Override
    public WorkInfoListVo workInfo(Long id) throws JsonProcessingException {
        String cacheKey = "workInfo:" + id;
        ObjectMapper objectMapper = new ObjectMapper();

        String workInfoJson = (String) redisUtil.get(cacheKey);
        if (workInfoJson != null) {
            WorkInfoListVo cached = objectMapper.readValue(workInfoJson, WorkInfoListVo.class);
            if (cached != null && cached.getWorkInfoList() != null) {
                for (WorkInfoVo vo : cached.getWorkInfoList()) {
                    if (vo == null) {
                        continue;
                    }
                    vo.setFile_path(normalizeMinioUrl(vo.getFile_path()));
                    vo.setThumbnail_path(normalizeMinioUrl(vo.getThumbnail_path()));
                }
            }
            return cached;
        }

        WorkInfoListVo workInfoListVo = new WorkInfoListVo();
        workInfoListVo.setWorknum(videoMapper.getVideoCount(id));
        workInfoListVo.setWorkInfoList(videoMapper.getWorkInfo(id));

        if (workInfoListVo.getWorkInfoList() != null) {
            for (WorkInfoVo vo : workInfoListVo.getWorkInfoList()) {
                if (vo == null) {
                    continue;
                }
                vo.setFile_path(normalizeMinioUrl(vo.getFile_path()));
                vo.setThumbnail_path(normalizeMinioUrl(vo.getThumbnail_path()));
            }
        }

        workInfoJson = objectMapper.writeValueAsString(workInfoListVo);
        redisUtil.set(cacheKey, workInfoJson, Time, TimeUnit.MINUTES);

        return workInfoListVo;
    }

}
