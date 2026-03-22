package com.starlive.org.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.starlive.org.dto.EventRequest;
import com.starlive.org.dto.EventScheduleDto;
import com.starlive.org.errcode.BaseErrorCode;
import com.starlive.org.pojo.Events;
import com.starlive.org.result.WebResult;
import com.starlive.org.result.WebResultUtil;
import com.starlive.org.service.EventScheduleService;
import com.starlive.org.service.EventsService;
import com.starlive.org.vo.EventDocument;
import com.starlive.org.vo.EventResult;
import com.starlive.org.vo.EventVideoVo;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/event")
@Api(value = "活动接口", tags = "活动接口")
public class EventController {
    @Autowired
    private EventsService eventService;

    @Autowired
    private MinioClient minioClient;

    @Value("${minio.endpoint}")
    private String minioEndpoint;

    @Value("${minio.bucketName}")
    private String eventCoverBucket;
    @Autowired
    private EventScheduleService eventScheduleService;
    @PostMapping("/addEvent")
    @ApiOperation("增加活动")
    public WebResult<EventResult> addEvent(@RequestBody @Validated EventRequest eventRequest){
        EventResult eventResult = eventService.createEvent(eventRequest);
        return WebResultUtil.success(eventResult);
    }

    @PostMapping("/create")
    @Operation(summary = "创建活动")
    public WebResult<EventResult> createEvent(@RequestBody @Validated EventRequest eventRequest){
        EventResult eventResult = eventService.createEvent(eventRequest);
        return WebResultUtil.success(eventResult);
    }
    @GetMapping("/getEvent")
    @ApiOperation("获取活动详情")
    public WebResult<Page<EventDocument>> getEvent(@Validated @RequestParam(value = "keyword",required = false) String keyword,@RequestParam("page") int page,@RequestParam("size") int size){
        Page<EventDocument> event = eventService.findEvent(keyword,page,size);
        return WebResultUtil.success(event);
    }
    @PostMapping("/addSchedule/{id}")
    @ApiOperation("增加活动日程")
    public WebResult<Void> addSchedule(@Validated @PathVariable("id") Long event_id,@RequestBody List<EventScheduleDto> eventScheduleDto) throws IOException {
        eventScheduleService.addEventSchedule(event_id,eventScheduleDto);
        return WebResultUtil.success();
    }

    @GetMapping("/bind")
    @Operation(summary = "视频活动绑定")
    public WebResult<String> bind(
            @RequestParam(value = "eventId",required = true) Long eventId,
            @RequestParam(value = "videoId",required = true) int videoId){

        String code=eventService.bindVideo(eventId,videoId);
        if(code.equals(BaseErrorCode.EVENT_NOT_ERROR.code())){
            return WebResultUtil.failure(BaseErrorCode.EVENT_NOT_ERROR.code(),BaseErrorCode.EVENT_NOT_ERROR.message());
        }else if(code.equals(BaseErrorCode.VIDEO_NOT_ERROR.code())){
            return WebResultUtil.failure(BaseErrorCode.VIDEO_NOT_ERROR.code(),BaseErrorCode.VIDEO_NOT_ERROR.message());
        }else return WebResultUtil.success();
    }


    @GetMapping("/list")
    @Operation(summary = "获取活动列表")
    public WebResult<List<Events>> getEventList(
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size) {
        try {
            List<Events> events = eventService.getEventList(status, page, size);
            return WebResultUtil.success(events);
        } catch (Exception e) {
            return WebResultUtil.failure();
        }
    }

    @GetMapping("/detail/{eventId}")
    @Operation(summary = "获取活动详情")
    public WebResult<Map<String, Object>> getEventDetail(@PathVariable Long eventId) {
        try {
            Events event = eventService.getEventById(eventId);
            if (event != null) {
                Map<String, Object> result = new HashMap<>();
                result.put("event", event);
                result.put("organizerId", event.getOrganizerId());
                return WebResultUtil.success(result);
            }
            return WebResultUtil.failure(BaseErrorCode.EVENT_NOT_ERROR.code(), "活动不存在");
        } catch (Exception e) {
            return WebResultUtil.failure();
        }
    }

    @GetMapping("/recommend")
    @Operation(summary = "推荐活动（基于标签）")
    public WebResult<List<Events>> recommendEvents(
            @RequestParam(value = "tags", required = false) String tags,
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        try {
            List<Events> events = eventService.recommendEventsByTags(tags, limit);
            return WebResultUtil.success(events);
        } catch (Exception e) {
            return WebResultUtil.failure();
        }
    }

    @PostMapping("/upload/poster")
    @Operation(summary = "上传活动海报")
    public WebResult<Map<String, String>> uploadPoster(@RequestParam("file") MultipartFile file) {
        try {
            String fileName = UUID.randomUUID().toString() + "_" + file.getOriginalFilename();

            minioClient.putObject(
                PutObjectArgs.builder()
                    .bucket(eventCoverBucket)
                    .object(fileName)
                    .stream(file.getInputStream(), file.getSize(), -1)
                    .contentType(file.getContentType())
                    .build()
            );

            String posterUrl = minioEndpoint + "/" + eventCoverBucket + "/" + fileName;
            Map<String, String> result = new HashMap<>();
            result.put("posterUrl", posterUrl);

            return WebResultUtil.success(result);
        } catch (Exception e) {
            return WebResultUtil.failure("500", "上传失败: " + e.getMessage());
        }
    }

    @PostMapping("/updateStatus")
    @Operation(summary = "更新活动状态")
    public WebResult<Void> updateEventStatus(@RequestParam("eventId") Long eventId,
                                              @RequestParam("status") String status,
                                              @RequestParam("userId") Long userId) {
        try {
            eventService.updateEventStatus(eventId, status, userId);
            return WebResultUtil.success();
        } catch (Exception e) {
            return WebResultUtil.failure("500", e.getMessage());
        }
    }

    @PostMapping("/join")
    @Operation(summary = "报名活动")
    public WebResult<Void> joinEvent(@RequestParam("eventId") Long eventId, @RequestParam("userId") Long userId) {
        try {
            eventService.joinEvent(eventId, userId);
            return WebResultUtil.success();
        } catch (Exception e) {
            return WebResultUtil.failure("500", e.getMessage());
        }
    }

    @GetMapping("/myEvents")
    @Operation(summary = "我的活动")
    public WebResult<List<Events>> getMyEvents(@RequestParam("userId") Long userId) {
        try {
            List<Events> events = eventService.getMyEvents(userId);
            return WebResultUtil.success(events);
        } catch (Exception e) {
            return WebResultUtil.failure("500", e.getMessage());
        }
    }

    @GetMapping("/checkJoined")
    @Operation(summary = "检查是否已报名")
    public WebResult<Boolean> checkJoined(@RequestParam("eventId") Long eventId, @RequestParam("userId") Long userId) {
        try {
            boolean joined = eventService.checkJoined(eventId, userId);
            return WebResultUtil.success(joined);
        } catch (Exception e) {
            return WebResultUtil.failure("500", e.getMessage());
        }
    }
}
