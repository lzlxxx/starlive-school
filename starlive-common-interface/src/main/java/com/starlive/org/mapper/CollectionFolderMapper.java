package com.starlive.org.mapper;

import com.starlive.org.Dto.CollectionFolderInfo;
import com.starlive.org.Pojo.CollectionFolder;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
* @author nan
* @description 针对表【collection_folder】的数据库操作Mapper
* @createDate 2024-10-15 11:31:17
* @Entity com.starlive.org.Pojo.CollectionFolder
*/
@Mapper
public interface CollectionFolderMapper extends BaseMapper<CollectionFolder> {
   @Select("select folder_id,folder_name,collection_count from collection_folder where user_id = #{userId}")
   public List<CollectionFolderInfo>getCollectionFolderById(Long userId);
}




