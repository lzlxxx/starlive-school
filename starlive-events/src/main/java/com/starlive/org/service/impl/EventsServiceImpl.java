package com.starlive.org.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.starlive.org.dto.EventRequest;
import com.starlive.org.dto.EventRewardDto;
import com.starlive.org.elasticrepository.EventDocumentRepository;
import com.starlive.org.exception.ServiceException;
import com.starlive.org.mapper.*;
import com.starlive.org.pojo.*;
import com.starlive.org.service.EventsService;
import com.starlive.org.vo.EventDocument;
import com.starlive.org.vo.EventResult;
import com.starlive.org.vo.EventRewardsVo;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
* @author nan
* @description 针对表【events】的数据库操作Service实现
* @createDate 2024-11-09 00:36:04
*/
@Service
public class EventsServiceImpl extends ServiceImpl<EventsMapper, Events> implements EventsService {


    @Autowired
    private EventsMapper eventMapper;

    @Autowired
    private EventOrganizersMapper eventOrganizerMapper;

    @Autowired
    private EventStatusLogsMapper eventStatusLogMapper;

    @Autowired
    private EventRewardsMapper eventRewardMapper;

    @Autowired
    private EventDocumentRepository eventDocumentRepository;

    // 创建活动
    @Transactional
    public EventResult createEvent(EventRequest eventDto) {
        try {
            System.out.println(eventDto);
            // 1. 创建活动
            Events event = createEventEntity(eventDto);
            eventMapper.insertEvent(event);

            // 2. 添加组织者信息
            EventOrganizers organizer = createOrganizer(eventDto, event.getId());
            eventOrganizerMapper.insertOrganizer(organizer);

            // 3. 记录活动状态
            logEventStatus(eventDto, event);

            // 4. 处理奖励信息
            List<EventRewards> eventRewards = handleEventRewards(eventDto, event);

            // 5. 保存到 Elasticsearch
            saveEventToElasticSearch(event, eventDto,eventRewards);

            // 返回结果
            return new EventResult(event.getId(), organizer.getId());
        } catch (Exception e) {
            throw new ServiceException("创建活动失败");
        }
    }

    // 创建活动实体
    private Events createEventEntity(EventRequest eventDto) {
        Events event = new Events();
        BeanUtils.copyProperties(eventDto, event);
        event.setStatus("draft");
        System.out.println(event);
        return event;
    }

    // 创建活动组织者
    private EventOrganizers createOrganizer(EventRequest eventDto, Long eventId) {
        EventOrganizers organizer = new EventOrganizers();
        organizer.setEventId(eventId);
        organizer.setOrganizerId(eventDto.getOrganizerId());
        organizer.setRole("host");
        System.out.println(organizer);
        return organizer;
    }

    // 记录活动状态
    private void logEventStatus(EventRequest eventDto, Events event) {
        EventStatusLogs statusLog = new EventStatusLogs();
        statusLog.setEventId(event.getId());
        statusLog.setOldStatus("draft");
        statusLog.setNewStatus("draft");
        statusLog.setChangedBy(eventDto.getOrganizerId());
        eventStatusLogMapper.insertStatusLog(statusLog);
        System.out.println(statusLog);
    }

    // 处理活动奖励
    private  List<EventRewards> handleEventRewards(EventRequest eventDto, Events event) {
        List<EventRewardDto> eventRewards = eventDto.getRewards();
        if (eventRewards != null && !eventRewards.isEmpty()) {
            List<EventRewards> rewards = eventRewards.stream()
                    .map(rewardDto -> createEventReward(rewardDto, event))
                    .collect(Collectors.toList());
            rewards.forEach(reward -> eventRewardMapper.insertReward(reward));
            return rewards;
        }
        return null;
    }

    // 创建单个活动奖励
    private EventRewards createEventReward(EventRewardDto rewardDto, Events event) {
        EventRewards reward = new EventRewards();
        reward.setEventId(event.getId());
        reward.setRewardName(rewardDto.getRewardName());
        reward.setDescription(rewardDto.getDescription());
        reward.setQuantity(rewardDto.getQuantity());
        System.out.println(reward);
        return reward;
    }

    // 保存活动到 Elasticsearch
    private void saveEventToElasticSearch(Events event, EventRequest eventDto,List<EventRewards> eventRewards) {
        EventDocument eventDocument = new EventDocument();
        BeanUtils.copyProperties(event, eventDocument);
        eventDocument.setOrganizerName(eventDto.getUsername());
        // 确保 rewards 字段始终是非 null 的列表
        List<EventRewardsVo> eventRewardsVoList = new ArrayList<>();
        if (eventRewards != null && !eventRewards.isEmpty()) {
            for (EventRewards eventReward : eventRewards) {
                EventRewardsVo eventRewardsVo = new EventRewardsVo();
                BeanUtils.copyProperties(eventReward, eventRewardsVo);
                eventRewardsVoList.add(eventRewardsVo);
            }
        }
        eventDocument.setRewards(eventRewardsVoList); // 直接设置为空列表，避免传递 null
        eventDocument.setSchedule(new ArrayList<>());
        eventDocument.setDelFlag(0);
        System.out.println(eventDocument);
        eventDocumentRepository.save(eventDocument);
    }

    // 根据关键字获取活动
    @Override
    public Page<EventDocument> findEvent(String keyword, int page, int size) {
        try {
            Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Order.asc("id")));
            if(keyword==null||keyword.isEmpty()){
                return eventDocumentRepository.findAll(pageable);
            }
            return eventDocumentRepository.searchByDescriptionOrOrganizer(keyword,pageable);
        } catch (Exception e) {
            return null;
        }
    }
}

