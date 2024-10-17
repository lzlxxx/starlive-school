package com.starlive.org.Controller;

import com.starlive.org.Dto.*;
import com.starlive.org.Service.*;

import com.starlive.org.Service.Impl.LikeServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/function")
@Validated
public class FunctionController {

    @Autowired
    public VideoService videoService;
    @Autowired
    public LiveCountService liveCountService;
    @Autowired
    public FollowersService followService;
    @Autowired
    public CollectionService collectionService;
    @Autowired
    public CollectionFolderService collectionFolderService;
    @Autowired
    public LikeServiceImpl likeService;
   @PostMapping("/like")
    public Result<LikeAndFollowResult> like(@RequestBody LikeRequest likeRequest) {
       String userId = likeRequest.getUserId();
       String contentId = likeRequest.getContentId();
       int isCancel = likeRequest.getIsCancel();
       int num = likeRequest.getNum();
       String type = likeRequest.getType();
       return likeService.Likes(Long.parseLong(userId),contentId, num, isCancel,type);
    }
    @PostMapping("/follow")
   public Result<LikeAndFollowResult> follow(@RequestBody FollowRequest followRequest) {
       String userId = followRequest.getUserId();
       String authorId = followRequest.getAuthorId();
       return followService.follow(userId, authorId);
    }
    @PostMapping("/favorite")
    public Result<FavoriteResult> favorite(@RequestBody FavoriteRequest favoriteRequest){
       return collectionService.Collection(favoriteRequest);
    }
    @PostMapping("/getList")
    public Result<List<CollectionFolderInfo>> getCollectionFolderList(String userId){
       return collectionFolderService.getCollectionFolderList(Long.parseLong(userId.trim()));
    }
}
