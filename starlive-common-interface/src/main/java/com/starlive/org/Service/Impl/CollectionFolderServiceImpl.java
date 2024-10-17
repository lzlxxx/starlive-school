package com.starlive.org.Service.Impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.starlive.org.Dto.CollectionFolderInfo;
import com.starlive.org.Dto.Result;
import com.starlive.org.Pojo.CollectionFolder;

import com.starlive.org.Service.CollectionFolderService;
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
    @Override
    public Result<List<CollectionFolderInfo>> getCollectionFolderList(Long userId) {
        System.out.println("返回收藏夹列表ing");
        List<CollectionFolderInfo> collectionFolderById = collectionFolderMapper.getCollectionFolderById(userId);
        if(collectionFolderById.isEmpty()){
            return new Result<>(null,"没有收藏夹", "200");
        }
        return new Result<>(collectionFolderMapper.getCollectionFolderById(userId),"成功返回收藏夹列表", "200");
    }
}




