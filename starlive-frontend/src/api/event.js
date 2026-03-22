import request from '../utils/request'

// 创建活动
export const createEvent = (data) => {
  return request({
    url: '/event/addEvent',
    method: 'post',
    data
  })
}

// 获取活动详情
export const getEventById = (eventId) => {
  return request({
    url: '/event/getEventById',
    method: 'get',
    params: { eventId }
  })
}

// 删除活动
export const deleteEvent = (eventId) => {
  return request({
    url: '/event/deleteEvent',
    method: 'delete',
    params: { eventId }
  })
}

// 获取活动视频
export const getEventVideos = (eventId) => {
  return request({
    url: '/event/getEventVideo',
    method: 'get',
    params: { eventId }
  })
}

// 搜索活动
export const searchEvents = (params) => {
  return request({
    url: '/event/search',
    method: 'get',
    params
  })
}

