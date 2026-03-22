package com.starlive.org.controller;

import com.starlive.org.dto.*;
import com.starlive.org.exception.ServiceException;
import com.starlive.org.mapper.FollowersMapper;
import com.starlive.org.mapper.VideoMapper;
import com.starlive.org.pojo.Video;
import com.starlive.org.result.WebResult;
import com.starlive.org.result.WebResultUtil;
import com.starlive.org.service.*;
import com.starlive.org.service.impl.LikeServiceImpl;
import com.starlive.org.util.RedisUtil;
import com.starlive.org.vo.CollectionFolderInfo;
import com.starlive.org.vo.FavoriteResult;
import com.starlive.org.vo.FollowUserInfoVo;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/function")
@Api(value = "公用模块接口", tags = "公用模块接口")
@Validated
public class FunctionController {
    @Value("${minio.endpoint:}")
    private String minioEndpoint;

    @Autowired
    private RedisUtil redisUtil;

    @Autowired
    private VideoMapper videoMapper;

    @Autowired
    public LiveCountService liveCountService;
    @Autowired
    public FollowersService followService;

    @Autowired
    private FollowersMapper followersMapper;
    @Autowired
    public CollectionService collectionService;
    @Autowired
    public CollectionFolderService collectionFolderService;
    @Autowired
    public LikeServiceImpl likeService;
    @PostMapping("/like")
    @Operation(summary = "点赞")
    public WebResult<Object> like(@RequestBody LikeRequest likeRequest) {
        likeService.Likes(likeRequest);
        return WebResultUtil.success();
    }

    @GetMapping("/collection/folder/list")
    @Operation(summary = "获取收藏夹列表")
    public WebResult<Object> getCollectionFolders(@RequestParam("userId") Long userId) {
        return WebResultUtil.success(collectionFolderService.getCollectionFolderList(userId));
    }
    @PostMapping("/follow")
    @Operation(summary = "关注")
    public WebResult<Long>  follow(@RequestBody FollowRequest followRequest) {
        return WebResultUtil.success(followService.follow(followRequest));
    }

    private String normalizeMinioUrl(String url) {
        if (url == null || url.trim().isEmpty()) {
            return url;
        }
        if (minioEndpoint == null || minioEndpoint.trim().isEmpty()) {
            return url;
        }

        String endpoint = minioEndpoint.trim();
        if (endpoint.endsWith("/")) {
            endpoint = endpoint.substring(0, endpoint.length() - 1);
        }

        String trimmed = url.trim();

        // relative path
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            if (!trimmed.startsWith("/")) {
                trimmed = "/" + trimmed;
            }
            return endpoint + trimmed;
        }

        // absolute url -> replace host with endpoint
        try {
            URI uri = new URI(trimmed);
            String path = uri.getRawPath();
            String query = uri.getRawQuery();
            String fragment = uri.getRawFragment();

            StringBuilder sb = new StringBuilder(endpoint);
            if (path != null && !path.isEmpty()) {
                if (!path.startsWith("/")) {
                    sb.append('/');
                }
                sb.append(path);
            }
            if (query != null && !query.isEmpty()) {
                sb.append('?').append(query);
            }
            if (fragment != null && !fragment.isEmpty()) {
                sb.append('#').append(fragment);
            }
            return sb.toString();
        } catch (URISyntaxException e) {
            return url;
        }
    }

    @GetMapping("/isFollowed")
    @Operation(summary = "查询是否关注")
    public WebResult<Boolean> isFollowed(@RequestParam("userId") Long userId,
                                         @RequestParam(value = "followedId", required = false) Long followedId,
                                         @RequestParam(value = "authorId", required = false) Long authorId) {
        Long targetId = followedId != null ? followedId : authorId;
        if (targetId == null) {
            return WebResultUtil.failure("400", "followedId is required");
        }
        com.starlive.org.pojo.Followers data = followersMapper.findByDoubleId(userId, targetId);
        return WebResultUtil.success(data != null && data.getStatus() != null && data.getStatus() == 1);
    }

    @GetMapping("/getFollowStats")
    @Operation(summary = "获取关注/粉丝统计")
    public WebResult<Map<String, Object>> getFollowStats(@RequestParam("userId") Long userId) {
        Long followersCount = followersMapper.countFollowers(userId);
        Long followingCount = followersMapper.countFollowing(userId);
        Map<String, Object> result = new HashMap<>();
        result.put("followersCount", followersCount == null ? 0L : followersCount);
        result.put("followingCount", followingCount == null ? 0L : followingCount);
        return WebResultUtil.success(result);
    }

    @GetMapping("/following/list")
    @Operation(summary = "获取关注列表")
    public WebResult<Map<String, Object>> getFollowingList(@RequestParam("userId") Long userId,
                                                           @RequestParam(value = "pageNum", required = false) Integer pageNum,
                                                           @RequestParam(value = "pageSize", required = false) Integer pageSize) {
        if (userId == null) {
            return WebResultUtil.failure("400", "userId is required");
        }
        int safePageNum = (pageNum == null || pageNum < 1) ? 1 : pageNum;
        int safePageSize = (pageSize == null || pageSize < 1) ? 20 : pageSize;
        int offset = (safePageNum - 1) * safePageSize;

        Long total = followersMapper.countFollowing(userId);
        List<FollowUserInfoVo> list = followersMapper.listFollowingUsers(userId, offset, safePageSize);
        if (list != null) {
            for (FollowUserInfoVo u : list) {
                if (u != null) {
                    u.setAvatarUrl(normalizeMinioUrl(u.getAvatarUrl()));
                }
            }
        }
        Map<String, Object> result = new HashMap<>();
        result.put("list", list);
        result.put("total", total == null ? 0L : total);
        result.put("pageNum", safePageNum);
        result.put("pageSize", safePageSize);
        return WebResultUtil.success(result);
    }

    @GetMapping("/followers/list")
    @Operation(summary = "获取粉丝列表")
    public WebResult<Map<String, Object>> getFollowersList(@RequestParam("userId") Long userId,
                                                           @RequestParam(value = "pageNum", required = false) Integer pageNum,
                                                           @RequestParam(value = "pageSize", required = false) Integer pageSize) {
        if (userId == null) {
            return WebResultUtil.failure("400", "userId is required");
        }
        int safePageNum = (pageNum == null || pageNum < 1) ? 1 : pageNum;
        int safePageSize = (pageSize == null || pageSize < 1) ? 20 : pageSize;
        int offset = (safePageNum - 1) * safePageSize;

        Long total = followersMapper.countFollowers(userId);
        List<FollowUserInfoVo> list = followersMapper.listFollowerUsers(userId, offset, safePageSize);
        if (list != null) {
            for (FollowUserInfoVo u : list) {
                if (u != null) {
                    u.setAvatarUrl(normalizeMinioUrl(u.getAvatarUrl()));
                }
            }
        }
        Map<String, Object> result = new HashMap<>();
        result.put("list", list);
        result.put("total", total == null ? 0L : total);
        result.put("pageNum", safePageNum);
        result.put("pageSize", safePageSize);
        return WebResultUtil.success(result);
    }
    @PostMapping("/favorite")
    @Operation(summary = "收藏")
    public WebResult<FavoriteResult> favorite(@RequestBody FavoriteRequest favoriteRequest){
        try {
            FavoriteResult favoriteResult = collectionService.Collection(favoriteRequest);
            return WebResultUtil.success(favoriteResult);
        } catch (ServiceException e) {
            e.printStackTrace();
            return WebResultUtil.failure(e);
        } catch (Exception e) {
            e.printStackTrace();
            return WebResultUtil.failure("500", "收藏失败: " + e.getMessage());
        }
    }
    @GetMapping("/getList")
    @Operation(summary = "关注列表")
    public WebResult<List<CollectionFolderInfo>> getCollectionFolderList(@RequestParam(value = "userId",required = true) String userId){
       return  WebResultUtil.success(collectionFolderService.getCollectionFolderList(Long.parseLong(userId.trim())));
    }

    @GetMapping("/collection/isCollected")
    @Operation(summary = "查询收藏状态")
    public WebResult<Boolean> isCollected(@RequestParam Long userId, @RequestParam Long videoId) {
        return WebResultUtil.success(collectionService.isCollected(userId, videoId));
    }

    @GetMapping("/collection/folder/detail")
    @Operation(summary = "获取收藏夹详情")
    public WebResult getCollectionDetail(@RequestParam Long folderId, @RequestParam Integer pageNum) {
        return WebResultUtil.success(collectionFolderService.getCollectionDetail(folderId, pageNum));
    }

    /**
     * 查询用户是否点赞过某视频
     */
    @GetMapping("/video/isLiked")
    public WebResult<Boolean> isLiked(@RequestParam Long userId, @RequestParam Long videoId) {
        String userLikeKey = "user:like:video:" + userId;
        boolean liked = redisUtil.sIsMember(userLikeKey, videoId.toString());
        return WebResultUtil.success(liked);
    }

    /**
     * 获取视频点赞数（优先Redis，缓存穿透时查DB）
     */
    @GetMapping("/video/likesCount")
    public WebResult<Integer> getLikesCount(@RequestParam Long videoId) {
        String videoLikesKey = "video:" + videoId + ":likes";
        Object count = redisUtil.get(videoLikesKey);

        if (count != null) {
            return WebResultUtil.success(Integer.parseInt(count.toString()));
        }

        // 缓存未命中，查数据库
        Video video = videoMapper.selectById(videoId.intValue());
        if (video != null) {
            // 回写缓存
            redisUtil.set(videoLikesKey, video.getLikes());
            return WebResultUtil.success(video.getLikes());
        }

        return WebResultUtil.success(0);
    }
}
