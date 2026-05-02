package com.starlive.org.mapper;

import com.starlive.org.enity.VideoReviewLog;
import org.apache.ibatis.annotations.*;

import java.util.Date;
import java.util.List;

@Mapper
public interface VideoReviewLogMapper {
    @Insert("insert into video_review_log(video_id, action, reviewer_id, reason, created_time) " +
            "values(#{videoId}, #{action}, #{reviewerId}, #{reason}, #{createdTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(VideoReviewLog log);

    @Insert("insert into video_review_log(video_id, action, reviewer_id, reason, created_time) " +
            "values(#{videoId}, #{action}, #{reviewerId}, #{reason}, #{createdTime})")
    int insertLog(@Param("videoId") Integer videoId,
                  @Param("action") String action,
                  @Param("reviewerId") Long reviewerId,
                  @Param("reason") String reason,
                  @Param("createdTime") Date createdTime);

    @Select("select id, video_id, action, reviewer_id, reason, created_time from video_review_log " +
            "where video_id = #{videoId} order by created_time desc, id desc")
    List<VideoReviewLog> selectByVideoId(@Param("videoId") Integer videoId);
}
