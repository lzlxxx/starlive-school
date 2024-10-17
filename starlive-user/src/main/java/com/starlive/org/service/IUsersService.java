package com.starlive.org.service;

import com.starlive.org.Vo.ExistVo;
import com.starlive.org.Vo.UserVo;
import com.starlive.org.entity.Users;
import com.baomidou.mybatisplus.extension.service.IService;
import org.springframework.web.multipart.MultipartFile;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author meng
 * @since 2024-10-13
 */
public interface IUsersService extends IService<Users> {

    ExistVo exist(String phone);


    Users getUser(Long userId);

    UserVo getInfo(String phone);

    void changName(String userId, String newName);

    String uploadImage(MultipartFile file,Long userId);
}
