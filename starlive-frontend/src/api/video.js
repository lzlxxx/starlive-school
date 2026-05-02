import request from '../utils/request'

export const initVideoUpload = (data) => {
  return request({
    url: '/files/init',
    method: 'post',
    data
  })
}

export const mergeVideoParts = (md5) => {
  return request({
    url: `/files/merge/${md5}`,
    method: 'post'
  })
}

export const publishVideo = (data) => {
  return request({
    url: '/video/publish',
    method: 'post',
    data
  })
}

export const getVideoDetail = (videoId) => {
  return request({
    url: '/video/detail',
    method: 'get',
    params: { videoId }
  })
}

export const getUserLikes = (userId, pageNum) => {
  return request({
    url: '/video/likes/get',
    method: 'get',
    params: { id: userId, pageNum }
  })
}

export const getRecommendVideos = (lastId, lastTime) => {
  return request({
    url: '/star-live/video/list',
    method: 'get',
    params: lastId && lastTime ? { lastId, lastTime } : {}
  })
}

export const getReviewVideoList = (reviewerId, status = 'pending', pageNum = 1, pageSize = 10) => {
  return request({
    url: '/video/admin/reviews',
    method: 'get',
    params: { reviewerId, status, pageNum, pageSize }
  })
}

export const getReviewVideoDetail = (videoId, reviewerId) => {
  return request({
    url: `/video/admin/reviews/${videoId}`,
    method: 'get',
    params: { reviewerId }
  })
}

export const approveReviewVideo = (videoId, reviewerId, reason = '审核通过') => {
  return request({
    url: `/video/admin/reviews/${videoId}/approve`,
    method: 'post',
    data: { reviewerId, reason }
  })
}

export const rejectReviewVideo = (videoId, reviewerId, reason) => {
  return request({
    url: `/video/admin/reviews/${videoId}/reject`,
    method: 'post',
    data: { reviewerId, reason }
  })
}
