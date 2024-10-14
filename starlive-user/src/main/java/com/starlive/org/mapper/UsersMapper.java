package com.starlive.org.mapper;

import com.starlive.org.entity.Users;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author meng
 * @since 2024-10-13
 */
@Repository
public interface UsersMapper extends BaseMapper<Users> {
    void addUser(Users users);
    Users getUser(@Param("userId") Long userId);
    int updateUser(@Param("userId") Long userId,@Param("url") String url);


}
