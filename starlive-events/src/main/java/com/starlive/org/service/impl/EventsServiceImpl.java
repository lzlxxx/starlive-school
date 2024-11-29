package com.starlive.org.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.starlive.org.dto.EventRequest;
import com.starlive.org.dto.EventRewardDto;
import com.starlive.org.elasticrepository.EventDocumentRepository;
import com.starlive.org.errcode.BaseErrorCode;
import com.starlive.org.exception.ServiceException;
import com.starlive.org.mapper.*;
import com.starlive.org.pojo.*;
import com.starlive.org.service.EventsService;
import com.starlive.org.util.RedisUtil;
import com.starlive.org.vo.EventDocument;
import com.starlive.org.vo.EventResult;
import com.starlive.org.vo.EventRewardsVo;
import com.starlive.org.vo.EventVideoVo;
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
import java.util.UUID;
import java.util.concurrent.TimeUnit;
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


    private static final int Time=60;

    @Autowired
    private VideoMapper videoMapper;

    @Autowired
    private RedisUtil redisUtil;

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
        System.out.println("+++++++++++++++++"+event);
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


    @Override
    public List<Events> findEventsNearby(double latitude, double longitude, int radius, int page, int size) throws JsonProcessingException {
        //es分页检索附件活动
        String cacheKey="EventsNearby:lat:"+latitude+",long:"+longitude+",radius:"+radius;
        ObjectMapper objectMapper = new ObjectMapper();
        List<Events> eventsList = null;
        //1.从缓存获取
        String ListEventsJson= (String) redisUtil.get(cacheKey);
        if(ListEventsJson!=null){
            eventsList=objectMapper.readValue(ListEventsJson,new TypeReference<List<Events>>(){});
            if(!eventsList.isEmpty()){
                return eventsList;
            }
        }else {
            String lockKey="lat:"+latitude+",long:"+longitude+",radius:"+radius;
            String lockValue= UUID.randomUUID().toString();
            try{
                Boolean isLockAcquired=redisUtil.setIfAbsent(lockKey,lockValue,10, TimeUnit.SECONDS);
                if(Boolean.TRUE.equals(isLockAcquired)){
                    ListEventsJson= (String) redisUtil.get(cacheKey);
                    if(ListEventsJson!=null){
                        eventsList=objectMapper.readValue(ListEventsJson, new TypeReference<List<Events>>() {});
                        if(!eventsList.isEmpty()){
                            return eventsList;
                        }
                    }else {
                        //从es获取
                        PageRequest pageRequest = PageRequest.of(page, size);
                        eventsList=eventDocumentRepository.findEventsByGeoLocation(latitude,longitude,radius,pageRequest);
                        if(!eventsList.isEmpty()){
                            ListEventsJson= objectMapper.writeValueAsString(eventsList);
                            redisUtil.set(cacheKey,ListEventsJson,Time,TimeUnit.SECONDS);

                        }
                    }
                }else {
                    for (int i=0;i<5;i++) {
                        Thread.sleep(1000);
                        ListEventsJson = (String) redisUtil.get(cacheKey);
                        if (ListEventsJson != null) {
                            eventsList=objectMapper.readValue(ListEventsJson, new TypeReference<List<Events>>() {});
                            return eventsList;
                        }
                    }
                }
            }catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (JsonProcessingException e) {
                throw new RuntimeException(e);
            } finally {
                // Lua 脚本
                String luaScript = "if redis.call('get', KEYS[1]) == ARGV[1] then " +
                        "return redis.call('del', KEYS[1]) " +
                        "else return 0 end";
                // 执行 Lua 脚本
                redisUtil.executeLuaScript(luaScript,lockKey,lockValue);
            }

        }
        return eventsList;
    }


    @Override
    public List<EventVideoVo> getVedios(double latitude, double longitude, int radius,int page,int size) throws JsonProcessingException {

//        for (Events event : eventsList) {
//            List<Video> videos=videoMapper.selectVideoList(event.getId());
//            EventVideoVo eventVideoVo=new EventVideoVo();
//            eventVideoVo.setVideoList(videos);
//            eventVideoVo.setEvnet(event);
//
//        }
        List<EventVideoVo> videoVoList = null;
        String cacheKey = "getVedios:lat:" + latitude + ",long:" + longitude + ",radius:" + radius;
        ObjectMapper objectMapper = new ObjectMapper();
        String ListEventVedioJson = (String) redisUtil.get(cacheKey);
        //1.从缓存获取
        if (ListEventVedioJson != null) {
            videoVoList = objectMapper.readValue(ListEventVedioJson, new TypeReference<List<EventVideoVo>>() {
            });
            if (!videoVoList.isEmpty()) {
                return videoVoList;
            }
        } else {
            String lockKey = "getVedios:lat:" + latitude + ",long:" + longitude + ",radius:" + radius;
            String lockValue = UUID.randomUUID().toString();
            try {
                Boolean isLockAcquired = redisUtil.setIfAbsent(lockKey, lockValue, 10, TimeUnit.SECONDS);
                if (Boolean.TRUE.equals(isLockAcquired)) {
                    ListEventVedioJson = (String) redisUtil.get(cacheKey);
                    if (ListEventVedioJson != null) {
                        videoVoList = objectMapper.readValue(ListEventVedioJson, new TypeReference<List<EventVideoVo>>() {
                        });
                        if (!videoVoList.isEmpty()) {
                            return videoVoList;
                        }
                    } else {
                        //从es获取
                        //1.通过es分页查询附件活动
                        List<Events> eventsList = this.findEventsNearby(latitude, longitude, radius, page, size);
                        //2.Stream流将video和event重新封装成集合EventVideoVo
                        videoVoList = eventsList.stream().map(events -> {
                            List<Video> videos = videoMapper.selectVideoList(events.getId());
                            return new EventVideoVo(videos,events);
                        }).collect(Collectors.toList());
                        if (!videoVoList.isEmpty()) {
                            ListEventVedioJson = objectMapper.writeValueAsString(videoVoList);
                            redisUtil.set(cacheKey, ListEventVedioJson, Time, TimeUnit.SECONDS);

                        }
                    }
                } else {
                    for (int i = 0; i < 5; i++) {
                        Thread.sleep(1000);
                        ListEventVedioJson = (String) redisUtil.get(cacheKey);
                        if (ListEventVedioJson != null) {
                            videoVoList = objectMapper.readValue(ListEventVedioJson, new TypeReference<List<EventVideoVo>>() {
                            });
                            return videoVoList;
                        }
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (JsonProcessingException e) {
                throw new RuntimeException(e);
            } finally {
                // Lua 脚本
                String luaScript = "if redis.call('get', KEYS[1]) == ARGV[1] then " +
                        "return redis.call('del', KEYS[1]) " +
                        "else return 0 end";
                // 执行 Lua 脚本
                redisUtil.executeLuaScript(luaScript, lockKey, lockValue);
            }
        }
        return videoVoList;

    }

    @Transactional
    @Override
    public String bindVedio(Long eventId, int vedioId) {
        Events event=eventMapper.selectEvent(eventId);
        if (event==null){
            return BaseErrorCode.EVENT_NOT_ERROR.code() ;
        }
        Video video=videoMapper.selectVideo(vedioId);
        if(video==null){
            return BaseErrorCode.VIDEO_NOT_ERROR.code() ;
        }
        video.setEventId(eventId);
        //将活动ID绑定到视频表
        videoMapper.updateEventId(eventId,video.getVideoId());
        return "200";
    }
}

