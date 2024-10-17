package com.starlive.org.service.impl;

import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.starlive.org.Vo.ExistVo;
import com.starlive.org.Vo.UserVo;
import com.starlive.org.entity.Followers;
import com.starlive.org.entity.GeoPoint;
import com.starlive.org.entity.Users;
import com.starlive.org.mapper.FollowersMapper;
import com.starlive.org.mapper.UsersMapper;
import com.starlive.org.service.IUsersService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import io.minio.*;
import io.minio.errors.MinioException;
import io.minio.http.Method;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.Date;
import java.util.Random;
import java.util.UUID;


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

    @Autowired
    private FollowersMapper followersMapper;

    @Autowired
    private MinioClient minioClient;

    @Value("${minio.bucketName}")
    private String bucketName;

    @Override
    public ExistVo exist(String phone) {


        int n=1,y=0;//存在1；不存在0

        Random random=new Random();
        LambdaQueryWrapper<Users> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Users::getPhone, phone);
        Users u=baseMapper.selectOne(wrapper);
        if(u!=null){
            return  new ExistVo(n);

        }else {
            Users user = new Users();
            user.setPhone(phone);
            String name="用户"+random.nextInt(1000);
            user.setUsername(name);
            double longitude = 116.4074; // 示例经度
            double latitude = 39.9042;    // 示例纬度

            GeoPoint geoPoint = new GeoPoint(longitude, latitude);
            user.setLocation(geoPoint);
            baseMapper.addUser(user);
            u=baseMapper.selectOne(wrapper);
            Followers followers = new Followers();
            followers.setFollowerId(u.getUserId());
            followers.setFollowedId(u.getUserId());
            followersMapper.insert(followers);
            return  new ExistVo(n);
        }
    }

    @Override
    public Users getUser(Long userId) {
        baseMapper.getUser(userId);
        return baseMapper.getUser(userId);
    }

    @Override
    public UserVo getInfo(String phone) {
        LambdaQueryWrapper<Users> wrapper=new LambdaQueryWrapper<>();
        LambdaQueryWrapper<Followers> wrapper1=new LambdaQueryWrapper<>();
        wrapper.eq(Users::getPhone, phone);
        Users u=baseMapper.selectOne(wrapper);
        Long id=u.getUserId();
        wrapper1.eq(Followers::getFollowerId,id);
        Followers followers=followersMapper.selectOne(wrapper1);
        if(u!=null){
            UserVo userVo=new UserVo();
            userVo.setUserName(u.getUsername());
            userVo.setUserId(u.getUserId());
            userVo.setFollowedId(followers.getFollowerId());
            userVo.setBio(u.getBio());
            return userVo;
        }else {
            return null;
        }

    }

    @Override
    public void changName(String userId, String newName) {
        LambdaQueryWrapper<Users> wrapper=new LambdaQueryWrapper<>();
        Long id=  Long.parseLong(userId);
        wrapper.eq(Users::getUserId, id);
        Users u=baseMapper.selectOne(wrapper);
        u.setUsername(newName);
        baseMapper.updateById(u);

    }


    @Override
    public String uploadImage(MultipartFile file,Long userId) {
        try {

            if("image/png".equals(file.getContentType())||"image/jpeg".equals(file.getContentType())){
                // 生成唯一文件名
                String dateDir = DateUtil.format(new Date(), "yyyyMMdd");
                String uFileName = dateDir+"/"+UUID.randomUUID().toString().replace("-", "") + "_" + file.getOriginalFilename();

                // 获取文件流和文件大小
                InputStream inputStream = file.getInputStream();
                long fileSize = file.getSize();

                // 上传文件到 MinIO
                minioClient.putObject(
                        PutObjectArgs.builder()
                                .bucket(bucketName)
                                .object(uFileName)
                                .stream(inputStream, fileSize, -1)
                                .contentType(file.getContentType()) // 设置文件内容类型
                                .build()
                );

                String url=getObjectURL(bucketName,uFileName);
                baseMapper.updateUser(userId,url);
                // 返回文件的 URL
                return url;
            }else {
                return "error";
            }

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

}
