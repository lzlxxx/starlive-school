package com.starlive.org.controller;

import com.starlive.org.result.WebResult;
import com.starlive.org.result.WebResultUtil;
import com.starlive.org.service.NoticeService;
import com.starlive.org.vo.NoticeVo;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/function/notice")
@Api(value = "通知接口", tags = "通知接口")
@Validated
public class NoticeController {

    @Value("${minio.endpoint:}")
    private String minioEndpoint;

    @Autowired
    private NoticeService noticeService;

    @GetMapping("/list")
    @Operation(summary = "通知列表")
    public WebResult<Map<String, Object>> list(@RequestHeader(value = "userId", required = false) Long headerUserId,
                                               @RequestParam(value = "userId", required = false) Long userId,
                                               @RequestParam(value = "category", required = false) String category,
                                               @RequestParam(value = "pageNum", required = false) Integer pageNum,
                                               @RequestParam(value = "pageSize", required = false) Integer pageSize) {
        if (headerUserId == null) {
            return WebResultUtil.failure("401", "未登录");
        }
        if (userId != null && !userId.equals(headerUserId)) {
            return WebResultUtil.failure("403", "无权限查看其他用户通知");
        }

        Long targetUserId = headerUserId;
        Map<String, Object> result = noticeService.listNotices(targetUserId, category, pageNum, pageSize);
        Object listObj = result.get("list");
        if (listObj instanceof List) {
            List<?> list = (List<?>) listObj;
            for (Object item : list) {
                if (item instanceof NoticeVo) {
                    NoticeVo vo = (NoticeVo) item;
                    vo.setActorAvatarUrl(normalizeMinioUrl(vo.getActorAvatarUrl()));
                }
            }
        }
        return WebResultUtil.success(result);
    }

    @GetMapping("/unreadCount")
    @Operation(summary = "未读通知数量")
    public WebResult<Long> unreadCount(@RequestHeader(value = "userId", required = false) Long headerUserId,
                                       @RequestParam(value = "userId", required = false) Long userId,
                                       @RequestParam(value = "category", required = false) String category) {
        if (headerUserId == null) {
            return WebResultUtil.failure("401", "未登录");
        }
        if (userId != null && !userId.equals(headerUserId)) {
            return WebResultUtil.failure("403", "无权限查看其他用户通知");
        }
        return WebResultUtil.success(noticeService.unreadCount(headerUserId, category));
    }

    @PostMapping("/readAll")
    @Operation(summary = "全部已读")
    public WebResult<Object> readAll(@RequestHeader(value = "userId", required = false) Long headerUserId,
                                     @RequestParam(value = "userId", required = false) Long userId,
                                     @RequestParam(value = "category", required = false) String category) {
        if (headerUserId == null) {
            return WebResultUtil.failure("401", "未登录");
        }
        if (userId != null && !userId.equals(headerUserId)) {
            return WebResultUtil.failure("403", "无权限操作其他用户通知");
        }
        noticeService.readAll(headerUserId, category);
        return WebResultUtil.success();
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

        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            if (!trimmed.startsWith("/")) {
                trimmed = "/" + trimmed;
            }
            return endpoint + trimmed;
        }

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
}
