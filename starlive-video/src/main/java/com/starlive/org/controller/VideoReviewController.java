package com.starlive.org.controller;

import com.starlive.org.dto.VideoReviewActionDTO;
import com.starlive.org.result.WebResult;
import com.starlive.org.service.IVideoService;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/video/admin/reviews")
@Api(value = "视频审核接口", tags = "视频审核接口")
public class VideoReviewController {

    @Resource
    private IVideoService videoService;

    @GetMapping
    @Operation(summary = "获取视频审核列表")
    public WebResult<?> listReviewVideos(@RequestParam("reviewerId") Long reviewerId,
                                         @RequestParam(value = "status", required = false) String status,
                                         @RequestParam(value = "pageNum", required = false) Integer pageNum,
                                         @RequestParam(value = "pageSize", required = false) Integer pageSize) {
        return videoService.listReviewVideos(reviewerId, status, pageNum, pageSize);
    }

    @GetMapping("/{videoId}")
    @Operation(summary = "获取视频审核详情")
    public WebResult<?> getReviewVideoDetail(@PathVariable("videoId") Integer videoId,
                                             @RequestParam("reviewerId") Long reviewerId) {
        return videoService.getReviewVideoDetail(videoId, reviewerId);
    }

    @PostMapping("/{videoId}/approve")
    @Operation(summary = "审核通过视频")
    public WebResult<?> approveVideo(@PathVariable("videoId") Integer videoId,
                                     @RequestBody VideoReviewActionDTO actionDTO) {
        return videoService.approveVideo(videoId, actionDTO);
    }

    @PostMapping("/{videoId}/reject")
    @Operation(summary = "审核驳回视频")
    public WebResult<?> rejectVideo(@PathVariable("videoId") Integer videoId,
                                    @RequestBody VideoReviewActionDTO actionDTO) {
        return videoService.rejectVideo(videoId, actionDTO);
    }
}
