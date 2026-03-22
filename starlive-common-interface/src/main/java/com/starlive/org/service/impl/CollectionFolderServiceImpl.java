package com.starlive.org.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.starlive.org.mapper.CollectionMapper;
import com.starlive.org.mapper.VideoMapper;
import com.starlive.org.pojo.Collection;
import com.starlive.org.pojo.Video;
import com.starlive.org.vo.CollectionFolderInfo;

import com.starlive.org.pojo.CollectionFolder;

import com.starlive.org.service.CollectionFolderService;
import com.starlive.org.mapper.CollectionFolderMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
* @author nan
* @description 针对表【collection_folder】的数据库操作Service实现
* @createDate 2024-10-15 11:31:17
*/
@Service
public class CollectionFolderServiceImpl extends ServiceImpl<CollectionFolderMapper, CollectionFolder>
    implements CollectionFolderService {
    @Autowired
    private CollectionFolderMapper collectionFolderMapper;
    @Autowired
    private CollectionMapper collectionMapper;
    @Autowired
    private VideoMapper videoMapper;

    @Override
    public List<CollectionFolderInfo> getCollectionFolderList(Long userId) {
        //根据用户id从数据库中查询收藏夹列表
        List<CollectionFolderInfo> collectionFolderList = collectionFolderMapper.getCollectionFolderById(userId);
        if(collectionFolderList.isEmpty()){
          return null;
        }
        return collectionFolderList;
    }

    @Override
    public Object getCollectionDetail(Long folderId, Integer pageNum) {
        int pageSize = 10;
        int offset = (pageNum - 1) * pageSize;

        // 查询收藏记录
        QueryWrapper<Collection> wrapper = new QueryWrapper<>();
        wrapper.eq("folder_id", folderId)
               .eq("content_type", "video")
               .orderByDesc("create_time")
               .last("LIMIT " + offset + ", " + pageSize);

        List<Collection> collections = collectionMapper.selectList(wrapper);

        if (collections.isEmpty()) {
            return new java.util.ArrayList<>();
        }

        // 批量查询视频信息
        List<Long> videoIds = collections.stream()
                .map(Collection::getContentId)
                .collect(java.util.stream.Collectors.toList());

        List<Video> videos = videoMapper.selectBatchIds(videoIds);

        return videos;
    }
}




