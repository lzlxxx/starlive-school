package com.starlive.org.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.starlive.org.pojo.Notice;
import com.starlive.org.vo.NoticeVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface NoticeMapper extends BaseMapper<Notice> {

    @Select({
            "<script>",
            "select count(1) from notice where user_id = #{userId}",
            "<if test='category != null and category != \"\"'>",
            "  <choose>",
            "    <when test='category == \"FOLLOW\"'> and type in (\"FOLLOW\",\"MUTUAL_FOLLOW\") </when>",
            "    <when test='category == \"PRIVATE_CHAT\"'> and type = \"PRIVATE_CHAT\" </when>",
            "  </choose>",
            "</if>",
            "</script>"
    })
    Long countByUserId(@Param("userId") Long userId, @Param("category") String category);

    @Select({
            "<script>",
            "select count(1) from notice where user_id = #{userId} and read_flag = 0",
            "<if test='category != null and category != \"\"'>",
            "  <choose>",
            "    <when test='category == \"FOLLOW\"'> and type in (\"FOLLOW\",\"MUTUAL_FOLLOW\") </when>",
            "    <when test='category == \"PRIVATE_CHAT\"'> and type = \"PRIVATE_CHAT\" </when>",
            "  </choose>",
            "</if>",
            "</script>"
    })
    Long countUnread(@Param("userId") Long userId, @Param("category") String category);

    @Select({
            "<script>",
            "select n.id as id, n.user_id as userId, n.actor_id as actorId, u.username as actorName, u.avatar_url as actorAvatarUrl, n.type as type, n.read_flag as readFlag, n.create_time as createTime ",
            "from notice n left join users u on u.user_id = n.actor_id ",
            "where n.user_id = #{userId}",
            "<if test='category != null and category != \"\"'>",
            "  <choose>",
            "    <when test='category == \"FOLLOW\"'> and n.type in (\"FOLLOW\",\"MUTUAL_FOLLOW\") </when>",
            "    <when test='category == \"PRIVATE_CHAT\"'> and n.type = \"PRIVATE_CHAT\" </when>",
            "  </choose>",
            "</if>",
            "order by n.create_time desc limit #{pageSize} offset #{offset}",
            "</script>"
    })
    List<NoticeVo> listByUserId(@Param("userId") Long userId,
                               @Param("category") String category,
                               @Param("offset") int offset,
                               @Param("pageSize") int pageSize);

    @Update({
            "<script>",
            "update notice set read_flag = 1 where user_id = #{userId} and read_flag = 0",
            "<if test='category != null and category != \"\"'>",
            "  <choose>",
            "    <when test='category == \"FOLLOW\"'> and type in (\"FOLLOW\",\"MUTUAL_FOLLOW\") </when>",
            "    <when test='category == \"PRIVATE_CHAT\"'> and type = \"PRIVATE_CHAT\" </when>",
            "  </choose>",
            "</if>",
            "</script>"
    })
    int readAll(@Param("userId") Long userId, @Param("category") String category);
}
