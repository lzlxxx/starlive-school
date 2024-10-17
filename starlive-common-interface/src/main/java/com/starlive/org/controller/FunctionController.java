package com.starlive.org.controller;

import com.starlive.org.dto.*;
import com.starlive.org.result.WebResult;
import com.starlive.org.result.WebResultUtil;
import com.starlive.org.service.*;

import com.starlive.org.service.impl.LikeServiceImpl;
import com.starlive.org.vo.CollectionFolderInfo;
import com.starlive.org.vo.FavoriteResult;
import com.starlive.org.vo.LikeAndFollowResult;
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
    public WebResult<LikeAndFollowResult> like(@RequestBody LikeRequest likeRequest) {

       return WebResultUtil.success(likeService.Likes(likeRequest));
    }
    @PostMapping("/follow")
   public WebResult<LikeAndFollowResult>  follow(@RequestBody FollowRequest followRequest) {
       return WebResultUtil.success(followService.follow(followRequest));
    }
    @PostMapping("/favorite")
    public WebResult<FavoriteResult> favorite(@RequestBody FavoriteRequest favoriteRequest){
       return WebResultUtil.success(collectionService.Collection(favoriteRequest));
    }
    @GetMapping("/getList")
    public WebResult<List<CollectionFolderInfo>> getCollectionFolderList(@RequestParam(value = "userId",required = false)   String userId){
       return  WebResultUtil.success(collectionFolderService.getCollectionFolderList(Long.parseLong(userId.trim())));
    }
}
