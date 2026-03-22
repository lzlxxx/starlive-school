package com.starlive.org.service.impl;

import com.starlive.org.mapper.NoticeMapper;
import com.starlive.org.service.NoticeService;
import com.starlive.org.vo.NoticeVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class NoticeServiceImpl implements NoticeService {
    @Autowired
    private NoticeMapper noticeMapper;

    @Override
    public Map<String, Object> listNotices(Long userId, String category, Integer pageNum, Integer pageSize) {
        int safePageNum = (pageNum == null || pageNum < 1) ? 1 : pageNum;
        int safePageSize = (pageSize == null || pageSize < 1) ? 20 : pageSize;
        int offset = (safePageNum - 1) * safePageSize;

        Long total = noticeMapper.countByUserId(userId, category);
        List<NoticeVo> list = noticeMapper.listByUserId(userId, category, offset, safePageSize);

        Map<String, Object> result = new HashMap<>();
        result.put("list", list);
        result.put("total", total == null ? 0L : total);
        result.put("pageNum", safePageNum);
        result.put("pageSize", safePageSize);
        return result;
    }

    @Override
    public Long unreadCount(Long userId, String category) {
        Long count = noticeMapper.countUnread(userId, category);
        return count == null ? 0L : count;
    }

    @Override
    public void readAll(Long userId, String category) {
        noticeMapper.readAll(userId, category);
    }
}
