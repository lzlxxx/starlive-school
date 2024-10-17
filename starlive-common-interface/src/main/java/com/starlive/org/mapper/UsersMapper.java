package com.starlive.org.mapper;

import com.starlive.org.pojo.Users;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
* @author nan
* @description 针对表【users】的数据库操作Mapper
* @createDate 2024-10-14 21:23:51
* @Entity com.starlive.org.Pojo.Users
*/
@Mapper
public interface UsersMapper extends BaseMapper<Users> {

      @Update("update users set followers_count =#{count} where user_id = #{userId}")
      public  void UpdateFollowersCountById(@Param("userId") Long userId,@Param("count") Long count);
}




