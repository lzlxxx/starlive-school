package org.example.private_video_list.model;


import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.yaml.snakeyaml.events.Event;

import java.time.LocalDateTime;


@Entity  // 标注为实体类
@Data  // 自动生成getter、setter、toString、equals和hashCode等方法
@NoArgsConstructor  // 无参构造函数
@AllArgsConstructor // 全参构造函数
public class Video {
    @Id  // 主键
    private int id;  // 视频唯一标识符
    private int uploaderId;  // 上传者的用户ID
    private String title;  // 视频标题
    private String description;  // 视频描述
    private String filePath;  // 视频文件的存储路径
    private String thumbnailPath;  // 视频缩略图的存储路径
    private LocalDateTime createTime;  // 创建时间
    private LocalDateTime uploadTime;  // 视频上传时间，默认为当前时间
    private int duration;  // 视频时长（秒）
    private int views;  // 视频观看次数
    private int likes;  // 视频点赞次数
    private int totalCollections;  // 视频累计收藏总数
    private int comments;  // 视频评论次数
    private String tags;  // 视频标签，逗号分隔
    private String category;  // 视频分类
    private String status;  // 视频状态，如待审核、已通过、已拒绝
    private String privacy;  // 视频隐私设置
    private int pv;  // 页面访问量
}
