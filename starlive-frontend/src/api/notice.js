import request from '../utils/request'

export const getNoticeList = (userId, pageNum = 1, pageSize = 20) => {
  return request({
    url: '/function/notice/list',
    method: 'get',
    params: { pageNum, pageSize, ...(userId ? { userId } : {}) }
  })
}

export const getUnreadNoticeCount = (userId) => {
  return request({
    url: '/function/notice/unreadCount',
    method: 'get',
    params: { ...(userId ? { userId } : {}) }
  })
}

export const readAllNotices = (userId) => {
  return request({
    url: '/function/notice/readAll',
    method: 'post',
    params: { ...(userId ? { userId } : {}) }
  })
}

export const getNoticeListByCategory = (category, pageNum = 1, pageSize = 20) => {
  return request({
    url: '/function/notice/list',
    method: 'get',
    params: { category, pageNum, pageSize }
  })
}

export const getUnreadNoticeCountByCategory = (category) => {
  return request({
    url: '/function/notice/unreadCount',
    method: 'get',
    params: { category }
  })
}

export const readAllNoticesByCategory = (category) => {
  return request({
    url: '/function/notice/readAll',
    method: 'post',
    params: { category }
  })
}
