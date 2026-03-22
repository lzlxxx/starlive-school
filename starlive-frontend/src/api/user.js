import request from '../utils/request'

// 检查手机号是否存在
export const checkPhoneExist = (phone) => {
  return request({
    url: '/user/exist',
    method: 'get',
    params: { tel: phone }
  })
}

export const registerByPhonePassword = (phone, password) => {
  return request({
    url: '/user/register',
    method: 'post',
    data: { tel: phone, password }
  })
}

export const loginByPhonePassword = (phone, password) => {
  return request({
    url: '/user/login',
    method: 'post',
    data: { tel: phone, password }
  })
}

// 获取用户信息
export const getUserInfo = (phone) => {
  return request({
    url: '/user/info',
    method: 'get',
    params: { tel: phone }
  })
}

// 修改用户名
export const changeUserName = (userId, newName) => {
  return request({
    url: '/user/change/name',
    method: 'get',
    params: { userId, newName }
  })
}

// 上传头像
export const uploadAvatar = (formData) => {
  return request({
    url: '/user/upload',
    method: 'post',
    data: formData,
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}

// 获取用户作品信息
export const getUserWorks = (userId) => {
  return request({
    url: '/user/info/id',
    method: 'get',
    params: { userId }
  })
}

// 根据userId获取用户信息
export const getUserByUserId = (userId) => {
  return request({
    url: '/user/info/userId',
    method: 'get',
    params: { userId }
  })
}

