package com.starlive.org.service;

import java.util.Map;

public interface NoticeService {
    Map<String, Object> listNotices(Long userId, String category, Integer pageNum, Integer pageSize);

    Long unreadCount(Long userId, String category);

    void readAll(Long userId, String category);
}
