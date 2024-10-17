package com.starlive.org.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.starlive.org.pojo.Video;
import com.starlive.org.service.VideoService;
import com.starlive.org.mapper.VideoMapper;
import org.springframework.stereotype.Service;

/**
* @author nan
* @description 针对表【video】的数据库操作Service实现
* @createDate 2024-10-14 18:05:28
*/
@Service
public class VideoServiceImpl extends ServiceImpl<VideoMapper, Video> implements VideoService {}



