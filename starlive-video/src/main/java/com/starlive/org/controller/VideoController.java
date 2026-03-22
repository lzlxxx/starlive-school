package com.starlive.org.controller;

import com.starlive.org.dto.VideoPublishDTO;
import com.starlive.org.result.WebResult;
import com.starlive.org.service.IVideoService;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/video")
@Api(value = "视频接口", tags = "视频接口")
@Slf4j
public class VideoController {

    @Resource
    private IVideoService videoService;

    @PostMapping("/publish")
    @Operation(summary = "发布视频")
    public WebResult<?> publishVideo(@RequestBody VideoPublishDTO dto) {
        return videoService.publishVideo(dto);
    }

    @GetMapping("/detail")
    @Operation(summary = "获取视频详情")
    public WebResult<?> getVideoDetail(@RequestParam("videoId") Integer videoId) {
        return videoService.getVideoDetail(videoId);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除视频")
    public WebResult<?> deleteVideo(@RequestParam("videoId") Integer videoId, @RequestParam("userId") Integer userId) {
        return videoService.deleteVideo(videoId, userId);
    }

    @GetMapping("/user/works")
    @Operation(summary = "获取用户作品列表")
    public WebResult<?> getUserWorks(@RequestParam("userId") Integer userId,
                                  @RequestParam(value = "pageNum", required = false) Integer pageNum,
                                  @RequestParam(value = "pageSize", required = false) Integer pageSize) {
        return videoService.getUserWorks(userId, pageNum, pageSize);
    }
}
