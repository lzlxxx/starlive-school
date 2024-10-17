package com.starlive.org.Service.Impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.starlive.org.Pojo.Video;
import com.starlive.org.Service.VideoService;
import com.starlive.org.mapper.VideoMapper;
import org.springframework.stereotype.Service;

/**
* @author nan
* @description 针对表【video】的数据库操作Service实现
* @createDate 2024-10-14 18:05:28
*/
@Service
public class VideoServiceImpl extends ServiceImpl<VideoMapper, Video> implements VideoService {}



