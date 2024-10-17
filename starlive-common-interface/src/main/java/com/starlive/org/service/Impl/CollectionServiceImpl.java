package com.starlive.org.service.Impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.starlive.org.dto.FavoriteRequest;
import com.starlive.org.vo.FavoriteResult;

import com.starlive.org.errcode.BaseErrorCode;
import com.starlive.org.pojo.*;
import com.starlive.org.exception.ServiceException;


import com.starlive.org.service.CollectionService;
import com.starlive.org.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;


import java.util.Date;

/**
* @author nan
* @description 针对表【collection】的数据库操作Service实现
* @createDate 2024-10-15 09:20:24
*/
@Service
public class CollectionServiceImpl extends ServiceImpl<CollectionMapper, Collection> implements CollectionService {

    @Autowired
    private CollectionMapper collectionMapper;
    @Autowired
    private CollectionFolderMapper collectionFolderMapper;
    @Autowired
    private VideoMapper videoMapper;
    @Autowired
    private LiveCountMapper liveCountMapper;

    @Override
    public FavoriteResult Collection(FavoriteRequest favoriteRequest) {


        Long userId = Long.parseLong(favoriteRequest.getUserId());
        int action = favoriteRequest.getAction();
        String type = favoriteRequest.getType();
        Long contentId = Long.parseLong(favoriteRequest.getContentId());
        String folderName = favoriteRequest.getFolderName();
        Long folderId = favoriteRequest.getFolderId() != null ? Long.parseLong(favoriteRequest.getFolderId()) : null;
        // 判断操作类型，1 为添加收藏，0 为取消收藏
        if (action == 1) {
            return handleAddCollection(userId, contentId, type, folderName, folderId);
        } else {
            return handleRemoveCollection(contentId, type);
        }
    }

    private FavoriteResult handleAddCollection(Long userId, Long contentId, String type, String folderName, Long folderId) {
        Date date = new Date();
        CollectionFolder collectionFolder;

        // 新建收藏夹
        if (folderName != null) {
            collectionFolder = createNewFolder(userId, folderName, type, date);
            folderId = collectionFolder.getFolderId();
        } else {
            // 查找已有的收藏夹
            collectionFolder = collectionFolderMapper.selectById(folderId);
            if (collectionFolder == null || !collectionFolder.getFolderType().equals(type)) {
//               (null, "收藏夹类型与收藏内容类型不匹配", "500");
                throw new ServiceException("收藏夹类型与收藏内容类型不匹配",BaseErrorCode.CLIENT_ERROR);
            }
        }

        // 插入收藏记录
        insertCollection(userId, contentId, type, folderId, date);

        // 更新收藏夹的收藏数
        collectionFolder.setCollectionCount(collectionFolder.getCollectionCount() + 1);
        collectionFolder.setUpdateTime(date);
        collectionFolderMapper.updateById(collectionFolder);


        // 增加视频或直播间的总收藏数
        Integer totalCount = ChangeFavoriteCount(contentId, type, 1);


        //       (addResult, "收藏成功", "200");
        return new FavoriteResult(folderId, collectionFolder.getFolderName(), totalCount, "added", true);
    }

    private FavoriteResult handleRemoveCollection(Long contentId, String type) {
        Date date = new Date();
        Collection collection = collectionMapper.getByContentId(contentId);
        if (collection == null) {
//          (null, "收藏记录不存在", "500");
            throw new ServiceException("没收藏过",BaseErrorCode.CLIENT_ERROR);
        }

        // 获取收藏夹信息
        CollectionFolder collectionFolder = collectionFolderMapper.selectById(collection.getFolderId());
        if (collectionFolder == null) {
//          (null, "收藏夹不存在", "500");
            throw new ServiceException("收藏夹不存在", BaseErrorCode.CLIENT_ERROR);
        }

        // 更新收藏夹的收藏数
        collectionFolder.setCollectionCount(Math.max(0, collectionFolder.getCollectionCount() - 1));
        collectionFolder.setUpdateTime(date);
        collectionFolderMapper.updateById(collectionFolder);

        // 减少视频或直播间的总收藏数
        Integer totalCount = ChangeFavoriteCount(contentId, type, -1);

        // 删除收藏记录
        collectionMapper.deleteById(collection.getCollectionId());

        //       (removeResult, "取消收藏成功", "200");
        return new FavoriteResult(collection.getFolderId(), collectionFolder.getFolderName(), totalCount, "取消收藏成功", false);
    }

    private CollectionFolder createNewFolder(Long userId, String folderName, String type, Date date) {
        CollectionFolder newFolder = new CollectionFolder();
        newFolder.setUserId(userId);
        newFolder.setFolderName(folderName);
        newFolder.setFolderType(type);
        newFolder.setCollectionCount(0);
        newFolder.setCreateTime(date);
        newFolder.setUpdateTime(date);
        collectionFolderMapper.insert(newFolder);
        return newFolder;
    }

    private void insertCollection(Long userId, Long contentId, String type, Long folderId, Date date) {
        Collection collection = new Collection();
        collection.setUserId(userId);
        collection.setContentId(contentId);
        collection.setContentType(type);
        collection.setFolderId(folderId);
        collection.setCreateTime(date);
        collectionMapper.insert(collection);
    }

    private Integer ChangeFavoriteCount(Long contentId, String type, int x) {

        if ("video".equals(type)) {
            Video video = videoMapper.selectById(contentId);
            if (video != null) {
                video.setTotalCollections(video.getTotalCollections() + x);
                videoMapper.updateById(video);
                return video.getTotalCollections();
            }
            throw new ServiceException("视频不存在", BaseErrorCode.CLIENT_ERROR);
        } else {
            LiveCount liveCount = liveCountMapper.selectById(contentId);
            if (liveCount != null) {
                liveCount.setLiveFollows(liveCount.getLiveFollows() + x);
                liveCountMapper.updateById(liveCount);
                return Math.toIntExact(liveCount.getLiveFollows());
            }
            throw new ServiceException("直播间不存在", BaseErrorCode.CLIENT_ERROR);
        }
    }
}