package com.starlive.org.Pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.util.Date;
import lombok.Data;

/**
 * 
 * @TableName video
 */
@TableName(value ="video")
@Data
public class Video implements Serializable {
    /**
     * 
     */
    @TableId(type = IdType.AUTO)
    private Integer id;//主键 视频唯一标识符

    /**
     * ID
     */
    private Integer uploaderId;//上传者 ID

    /**
     * 
     */
    private String title;

    /**
     * 
     */
    private String description;

    /**
     * 
     */
    private String filePath;

    /**
     * 
     */
    private String thumbnailPath;

    /**
     * 
     */
    private Date createTime;

    /**
     * 
     */
    private Date uploadTime;

    /**
     * 
     */
    private Integer duration;

    /**
     * 
     */
    private Integer views;

    /**
     * 
     */
    private Integer likes;//点赞次数

    /**
     * 
     */
    private Integer comments;

    /**
     * 
     */
    private String tags;

    /**
     * 
     */
    private String category;

    /**
     * 
     */
    private Object status;

    /**
     * 
     */
    private Object privacy;

    /**
     * 
     */
    private Integer pv;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}