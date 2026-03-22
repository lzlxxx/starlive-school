import request from '../utils/request'

// 点赞
export const likeContent = (data) => {
  return request({
    url: '/function/like',
    method: 'post',
    data
  })
}

// 关注
export const followUser = (data) => {
  return request({
    url: '/function/follow',
    method: 'post',
    data
  })
}

// 查询关注状态
export const isFollowed = (userId, followedId) => {
  return request({
    url: '/function/isFollowed',
    method: 'get',
    params: { userId, followedId }
  })
}

// 收藏
export const favoriteContent = (data) => {
  return request({
    url: '/function/favorite',
    method: 'post',
    data
  })
}

// 获取收藏夹列表
export const getCollectionFolders = (userId) => {
  return request({
    url: '/function/getList',
    method: 'get',
    params: { userId }
  })
}

// 获取收藏夹详情
export const getCollectionDetail = (folderId, pageNum) => {
  return request({
    url: '/function/collection/folder/detail',
    method: 'get',
    params: { folderId, pageNum }
  })
}

// 查询收藏状态
export const isCollected = (userId, videoId) => {
  return request({
    url: '/function/collection/isCollected',
    method: 'get',
    params: { userId, videoId }
  })
}

