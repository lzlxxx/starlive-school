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

