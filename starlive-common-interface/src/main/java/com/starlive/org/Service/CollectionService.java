package com.starlive.org.Service;

import com.starlive.org.Dto.FavoriteRequest;
import com.starlive.org.Dto.FavoriteResult;
import com.starlive.org.Dto.Result;
import com.starlive.org.Pojo.Collection;
import com.baomidou.mybatisplus.extension.service.IService;

/**
* @author nan
* @description 针对表【collection】的数据库操作Service
* @createDate 2024-10-15 09:20:24
*/
public interface CollectionService extends IService<Collection> {
    public Result<FavoriteResult> Collection(FavoriteRequest favoriteRequest);


}
