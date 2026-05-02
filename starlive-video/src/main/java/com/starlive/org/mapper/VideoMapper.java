package com.starlive.org.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.starlive.org.enity.Video;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface VideoMapper extends BaseMapper<Video> {
    String BASE_COLUMNS = "id,uploader_id,title,description,file_path,thumbnail_path,create_time,upload_time," +
            "duration,views,likes,total_collections,comments,tags,category,status,privacy,pv," +
            "submit_time,review_time,reviewer_id,review_reason";

    @Select("SELECT " + BASE_COLUMNS + " FROM video WHERE id = #{id}")
    Video findById(int id);

    @Select("SELECT " + BASE_COLUMNS + " FROM video")
    List<Video> findAll();

    @Insert("INSERT INTO video (uploader_id, title, description, file_path, thumbnail_path, create_time, upload_time, duration, views, likes, total_collections, comments, tags, category, status, privacy, pv, submit_time, review_time, reviewer_id, review_reason) " +
            "VALUES (#{uploaderId}, #{title}, #{description}, #{filePath}, #{thumbnailPath}, #{createTime}, #{uploadTime}, #{duration}, #{views}, #{likes}, #{totalCollections}, #{comments}, #{tags}, #{category}, #{status}, #{privacy}, #{pv}, #{submitTime}, #{reviewTime}, #{reviewerId}, #{reviewReason})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertVideo(Video video);

    @Update("UPDATE video SET title = #{title}, description = #{description}, file_path = #{filePath}, " +
            "thumbnail_path = #{thumbnailPath}, upload_time = #{uploadTime}, duration = #{duration}, " +
            "views = #{views}, likes = #{likes}, total_collections = #{totalCollections}, comments = #{comments}, " +
            "tags = #{tags}, category = #{category}, status = #{status}, privacy = #{privacy}, pv = #{pv}, " +
            "submit_time = #{submitTime}, review_time = #{reviewTime}, reviewer_id = #{reviewerId}, " +
            "review_reason = #{reviewReason} WHERE id = #{id}")
    void updateVideo(Video video);

    @Delete("DELETE FROM video WHERE id = #{id}")
    void deleteById(int id);

    @Select("select likes from video where id=#{content}")
    Integer getVideoCount(@Param("content") Integer content);

    @Select("select " + BASE_COLUMNS + " from video where id=#{content}")
    Video getVideoById(@Param("content") Integer content);

    @Update("update video set total_collections=#{totalCollections} where id=#{content}")
    void updateTotalCollections(@Param("content") Integer content, @Param("totalCollections") Integer totalCollections);

    @Delete("DELETE FROM video WHERE id = #{id}")
    void deleteVideo(@Param("id") Integer id);

    @Select("select " + BASE_COLUMNS + " from video where uploader_id = #{userId} order by upload_time desc")
    List<Video> getVideoByUserId(@Param("userId") Integer userId);

    @Select("select count(1) from video where uploader_id = #{userId}")
    Integer countByUploaderId(@Param("userId") Integer userId);

    @Select("select " + BASE_COLUMNS + " from video where uploader_id = #{userId} order by upload_time desc limit #{pageSize} offset #{offset}")
    List<Video> listByUploaderIdPage(@Param("userId") Integer userId,
                                     @Param("offset") Integer offset,
                                     @Param("pageSize") Integer pageSize);

    @Select("select count(1) from video where status = #{status}")
    Integer countByStatus(@Param("status") String status);

    @Select("select " + BASE_COLUMNS + " from video where status = #{status} order by submit_time desc, upload_time desc limit #{pageSize} offset #{offset}")
    List<Video> listByStatusPage(@Param("status") String status,
                                 @Param("offset") Integer offset,
                                 @Param("pageSize") Integer pageSize);

    @Update("update video set status = #{status}, review_time = #{reviewTime}, reviewer_id = #{reviewerId}, review_reason = #{reviewReason} where id = #{id}")
    int updateReviewStatus(@Param("id") Integer id,
                           @Param("status") String status,
                           @Param("reviewTime") java.util.Date reviewTime,
                           @Param("reviewerId") Long reviewerId,
                           @Param("reviewReason") String reviewReason);
}
