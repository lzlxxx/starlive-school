package com.starlive.org.Service.Impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.starlive.org.Pojo.LiveCount;

import com.starlive.org.Service.LiveCountService;
import com.starlive.org.mapper.LiveCountMapper;
import org.springframework.stereotype.Service;

/**
* @author nan
* @description 针对表【live_count】的数据库操作Service实现
* @createDate 2024-10-15 18:04:15
*/
@Service
public class LiveCountServiceImpl extends ServiceImpl<LiveCountMapper, LiveCount>
    implements LiveCountService {

}




