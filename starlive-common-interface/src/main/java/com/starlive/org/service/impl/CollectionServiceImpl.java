package com.starlive.org.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.starlive.org.dto.FavoriteRequest;
import com.starlive.org.util.RedisUtil;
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
    @Autowired
    private RedisUtil redisUtil;

    @Override
    public FavoriteResult Collection(FavoriteRequest favoriteRequest) {
        try {
            Long userId = Long.parseLong(favoriteRequest.getUserId());
            int action = favoriteRequest.getAction();
            String type = favoriteRequest.getType();
            Long contentId = Long.parseLong(favoriteRequest.getContentId());
            String folderName = favoriteRequest.getFolderName();
            Long folderId = favoriteRequest.getFolderId() != null ? Long.parseLong(favoriteRequest.getFolderId()) : null;

            if (action == 1) {
                return handleAddCollection(userId, contentId, type, folderName, folderId);
            } else {
                return handleRemoveCollection(contentId, type);
            }
        } catch (Exception e) {
            e.printStackTrace();
            throw e;
        }
    }

    private FavoriteResult handleAddCollection(Long userId, Long contentId, String type, String folderName, Long folderId) {
        Date date = new Date();
        CollectionFolder collectionFolder;

        if (folderName != null && !folderName.trim().isEmpty()) {
            // 先查询是否已存在同名收藏夹
            QueryWrapper<CollectionFolder> wrapper = new QueryWrapper<>();
            wrapper.eq("user_id", userId).eq("folder_name", folderName);
            collectionFolder = collectionFolderMapper.selectOne(wrapper);

            if (collectionFolder == null) {
                collectionFolder = createNewFolder(userId, folderName, type, date);
            }
            folderId = collectionFolder.getFolderId();
        } else if (folderId != null) {
            collectionFolder = collectionFolderMapper.getCollectionFolderByFolderId(folderId);
            if (collectionFolder == null || !collectionFolder.getFolderType().equals(type)) {
                throw new ServiceException("收藏夹类型与收藏内容类型不匹配",BaseErrorCode.CLIENT_ERROR);
            }
        } else {
            throw new ServiceException("请指定收藏夹", BaseErrorCode.CLIENT_ERROR);
        }

        // 2.1.3 检查是否已收藏
        QueryWrapper<Collection> collectionWrapper = new QueryWrapper<>();
        collectionWrapper.eq("user_id", userId)
                         .eq("content_id", contentId)
                         .eq("folder_id", folderId);
        Collection existCollection = collectionMapper.selectOne(collectionWrapper);
        if (existCollection != null) {
            throw new ServiceException("已收藏过该内容", BaseErrorCode.CLIENT_ERROR);
        }

        // 2.1.4 数据库中插入收藏记录
        insertCollection(userId, contentId, type, folderId, date);

        // 2.1.4 Redis 记录收藏状态
        if ("video".equals(type)) {
            String userCollectionKey = "user:collection:video:" + userId;
            redisUtil.sAdd(userCollectionKey, contentId.toString());
        }

        // 2.1.5 更新收藏夹的收藏数以及时间
        collectionFolder.setCollectionCount(collectionFolder.getCollectionCount() + 1);
        collectionFolderMapper.updateCollectionCount(collectionFolder.getFolderId(),collectionFolder.getCollectionCount(),date);//////////////////在mapper里实现

        //2.1.6 增加视频或直播间的总收藏数
        Integer totalCount = ChangeFavoriteCount(contentId, type, 1);

        return new FavoriteResult(folderId, collectionFolder.getFolderName(), totalCount, "added", true);
    }

    private FavoriteResult handleRemoveCollection(Long contentId, String type) {
        //2.2.1 获取当前时间
        Date date = new Date();
        //2.2.2 根据内容id查找收藏记录
        Collection collection = collectionMapper.getByContentId(contentId);
        if (collection == null) {
            throw new ServiceException("没收藏过",BaseErrorCode.CLIENT_ERROR);
        }

        // 2.2.3 获取该视频的所存的收藏夹信息
        CollectionFolder collectionFolder = collectionFolderMapper.selectById(collection.getFolderId());//mapper实现
        if (collectionFolder == null) {
            throw new ServiceException("收藏夹不存在", BaseErrorCode.CLIENT_ERROR);
        }

        // 2.2.4 Redis 删除收藏状态
        if ("video".equals(type)) {
            String userCollectionKey = "user:collection:video:" + collection.getUserId();
            redisUtil.sRemove(userCollectionKey, contentId.toString());
        }

        // 2.2.5 更新收藏夹的收藏数
        collectionFolder.setCollectionCount(Math.max(0, collectionFolder.getCollectionCount() - 1));
        collectionFolder.setUpdateTime(date);
        collectionFolderMapper.updateById(collectionFolder);//mapper里实现

        // 2.2.6 减少视频或直播间的总收藏数
        Integer totalCount = ChangeFavoriteCount(contentId, type, -1);

        // 2.2.6删除收藏记录
        collectionMapper.deleteByContentId(collection.getCollectionId());//mapper里实现

        return new FavoriteResult(collection.getFolderId(), collectionFolder.getFolderName(), totalCount, "取消收藏成功", false);
    }
       //创建新的文件夹
    private CollectionFolder createNewFolder(Long userId, String folderName, String type, Date date) {
        CollectionFolder newFolder = new CollectionFolder();
        newFolder.setUserId(userId);
        newFolder.setFolderName(folderName);
        newFolder.setFolderType(type);
        newFolder.setCollectionCount(0);
        newFolder.setCreateTime(date);
        newFolder.setUpdateTime(date);

        // 插入并获取自增ID
        collectionFolderMapper.insert(newFolder);
        return newFolder;
    }
//插入收藏记录
    private void insertCollection(Long userId, Long contentId, String type, Long folderId, Date date) {
        System.out.println("插入收藏记录: userId=" + userId + ", contentId=" + contentId + ", type=" + type + ", folderId=" + folderId);
        collectionMapper.insertOne(userId, contentId, type, folderId, date);
        System.out.println("收藏记录插入成功");
    }
    //增减总收藏数
    private Integer ChangeFavoriteCount(Long contentId, String type, int x) {
        if ("video".equals(type)) {
            //1.获取视频信息
            Video video = videoMapper.getVideoById(contentId.intValue());//mapper里实现
            if (video != null) {
                //2.增删总收藏数
                video.setTotalCollections(video.getTotalCollections() + x);
                videoMapper.updateTotalCollections(video.getId(),video.getTotalCollections());//mapper里实现
                //3.返回视频总收藏数
                return video.getTotalCollections();
            }
            throw new ServiceException("视频不存在", BaseErrorCode.CLIENT_ERROR);
        } else {
            //同视频操作
            LiveCount liveCount = liveCountMapper.getLiveCountById(contentId);
            if (liveCount != null) {
                liveCount.setLiveFollows(liveCount.getLiveFollows() + x);
                liveCountMapper.updateLiveCount(liveCount.getId(), liveCount.getLiveLikes());
                return Math.toIntExact(liveCount.getLiveFollows());
            }
            throw new ServiceException("直播间不存在", BaseErrorCode.CLIENT_ERROR);
        }
    }

    @Override
    public boolean isCollected(Long userId, Long videoId) {
        String userCollectionKey = "user:collection:video:" + userId;

        // 优先查 Redis
        if (redisUtil.sIsMember(userCollectionKey, videoId.toString())) {
            return true;
        }

        // Redis 未命中，查数据库
        QueryWrapper<Collection> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId)
               .eq("content_id", videoId)
               .eq("content_type", "video");

        Collection collection = collectionMapper.selectOne(wrapper);

        // 如果数据库有记录，回写 Redis
        if (collection != null) {
            redisUtil.sAdd(userCollectionKey, videoId.toString());
            return true;
        }

        return false;
    }
}