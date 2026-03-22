<template>
  <div class="event-detail-container">
    <div class="event-header">
      <img :src="event.posterUrl || '/default-event.jpg'" class="event-banner" />
      <div class="event-overlay">
        <h1>{{ event.title }}</h1>
        <div class="status-section">
          <el-tag :type="getStatusType(event.status)">{{ getStatusText(event.status) }}</el-tag>
          <el-dropdown v-if="isOrganizer" @command="handleStatusChange" style="margin-left: 10px">
            <el-button size="small" type="primary">
              修改状态 <el-icon><ArrowDown /></el-icon>
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="published">即将开始</el-dropdown-item>
                <el-dropdown-item command="ongoing">进行中</el-dropdown-item>
                <el-dropdown-item command="finished">已结束</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </div>

    <div class="event-content">
      <el-row :gutter="20">
        <el-col :span="16">
          <el-card>
            <h2>活动详情</h2>
            <p class="description">{{ event.description }}</p>
            
            <div class="info-section">
              <h3>活动信息</h3>
              <div class="info-item"><el-icon><Clock /></el-icon><span>开始：{{ formatDateTime(event.startTime) }}</span></div>
              <div class="info-item"><el-icon><Clock /></el-icon><span>结束：{{ formatDateTime(event.endTime) }}</span></div>
              <div class="info-item"><el-icon><Location /></el-icon><span>地点：{{ event.location }}</span></div>
            </div>

            <div class="tags-section" v-if="event.tags">
              <h3>活动标签</h3>
              <el-tag v-for="tag in event.tags.split(',')" :key="tag" style="margin-right: 10px">{{ tag }}</el-tag>
            </div>
          </el-card>
        </el-col>

        <el-col :span="8">
          <el-card>
            <h3>活动组织者</h3>
            <div class="organizer-section" @click="goToUserHome(organizerInfo.userId)">
              <el-avatar :src="organizerInfo.avatarUrl || '/default-avatar.png'" :size="60" />
              <div class="organizer-info">
                <p class="organizer-name">{{ organizerInfo.userName || organizerInfo.username }}</p>
                <p class="organizer-bio">{{ organizerInfo.bio || '暂无简介' }}</p>
              </div>
            </div>
            <el-button
              v-if="!isOrganizer"
              :type="isFollowed ? 'default' : 'primary'"
              style="width: 100%; margin-top: 15px"
              @click.stop="handleFollow"
            >
              {{ isFollowed ? '已关注' : '关注' }}
            </el-button>
          </el-card>

          <el-card style="margin-top: 20px">
            <h3>参与活动</h3>
            <el-button
              :type="isJoined ? 'success' : 'primary'"
              size="large"
              style="width: 100%"
              @click="joinEvent"
              :disabled="!canJoin || isJoined"
            >
              <el-icon v-if="isJoined"><Check /></el-icon>
              {{ getJoinButtonText() }}
            </el-button>
          </el-card>

          <el-card style="margin-top: 20px">
            <h3>推荐活动</h3>
            <div v-if="recommendEvents.length === 0" class="no-recommend">
              <el-empty description="暂无推荐活动" :image-size="80" />
            </div>
            <div v-else>
              <div v-for="item in recommendEvents" :key="item.id" class="recommend-item" @click="goToEvent(item.id)">
                <img :src="item.posterUrl || '/default-event.jpg'" />
                <div class="recommend-info">
                  <p class="recommend-title">{{ item.title }}</p>
                  <p class="recommend-time">{{ formatDate(item.startTime) }}</p>
                  <div class="recommend-tags" v-if="item.tags">
                    <el-tag v-for="tag in item.tags.split(',').slice(0, 2)" :key="tag" size="small">{{ tag }}</el-tag>
                  </div>
                </div>
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import axios from 'axios'
import { getUserByUserId } from '../api/user'

const route = useRoute()
const router = useRouter()
const eventId = ref(route.params.id)
const event = ref({})
const recommendEvents = ref([])
const isJoined = ref(false)
const organizerInfo = ref({})
const isFollowed = ref(false)
const userInfo = computed(() => JSON.parse(localStorage.getItem('userInfo') || '{}'))
const canJoin = computed(() => {
  if (isJoined.value) return false
  return event.value.status === 'published' || event.value.status === 'ongoing'
})
const isOrganizer = computed(() => userInfo.value.userId === event.value.organizerId)

const loadEventDetail = async () => {
  try {
    const res = await axios.get(`/event/detail/${eventId.value}`)
    console.log('活动详情响应:', res.data)

    if (res.data.code === '0') {
      event.value = res.data.result.event || res.data.result
      console.log('活动信息:', event.value)
      console.log('组织者ID:', event.value.organizerId)

      loadRecommendEvents()
      checkJoinedStatus()
      loadOrganizerInfo()
    }
  } catch (error) {
    console.error('加载活动详情失败:', error)
    ElMessage.error('加载活动详情失败')
  }
}

const loadOrganizerInfo = async () => {
  try {
    console.log('正在加载组织者信息，ID:', event.value.organizerId)
    const res = await getUserByUserId(event.value.organizerId)
    console.log('组织者信息响应:', res)

    if (res.code === '0') {
      organizerInfo.value = res.result
      console.log('组织者信息:', organizerInfo.value)
      checkFollowStatus()
    }
  } catch (error) {
    console.error('加载组织者信息失败:', error)
  }
}

const checkFollowStatus = async () => {
  if (!userInfo.value.userId) {
    isFollowed.value = false
    return
  }

  try {
    const res = await axios.get('/api/function/isFollowed', {
      params: {
        userId: userInfo.value.userId,
        followedId: event.value.organizerId
      }
    })

    if (res.data.code === '0') {
      isFollowed.value = res.data.result
    }
  } catch (error) {
    console.error('检查关注状态失败:', error)
  }
}

const checkJoinedStatus = async () => {
  if (!userInfo.value.userId) {
    isJoined.value = false
    return
  }

  try {
    const res = await axios.get('/event/checkJoined', {
      params: {
        eventId: eventId.value,
        userId: userInfo.value.userId
      }
    })

    if (res.data.code === '0') {
      isJoined.value = res.data.result
    }
  } catch (error) {
    console.error('检查报名状态失败:', error)
  }
}

const loadRecommendEvents = async () => {
  try {
    console.log('当前活动标签:', event.value.tags)
    const res = await axios.get('/event/recommend', {
      params: {
        tags: event.value.tags || '',
        limit: 6
      }
    })

    console.log('推荐活动响应:', res.data)

    if (res.data.code === '0') {
      // 过滤掉当前活动
      recommendEvents.value = (res.data.result || []).filter(e => e.id !== event.value.id).slice(0, 5)
      console.log('推荐活动数量:', recommendEvents.value.length)
    }
  } catch (error) {
    console.error('加载推荐活动失败:', error)
  }
}

const joinEvent = async () => {
  if (!userInfo.value.userId) {
    ElMessage.warning('请先登录')
    return
  }

  try {
    const res = await axios.post('/event/join', null, {
      params: {
        eventId: eventId.value,
        userId: userInfo.value.userId
      }
    })

    if (res.data.code === '0') {
      ElMessage.success('报名成功！')
      isJoined.value = true
    } else {
      ElMessage.error(res.data.message || '报名失败')
    }
  } catch (error) {
    console.error('报名失败:', error)
    ElMessage.error(error.response?.data?.message || '报名失败')
  }
}

const handleStatusChange = async (status) => {
  try {
    const res = await axios.post('/event/updateStatus', null, {
      params: {
        eventId: eventId.value,
        status: status,
        userId: userInfo.value.userId
      }
    })

    if (res.data.code === '0') {
      event.value.status = status
      ElMessage.success('状态更新成功')
    } else {
      ElMessage.error(res.data.message || '更新失败')
    }
  } catch (error) {
    console.error('更新状态失败:', error)
    ElMessage.error('更新失败')
  }
}

const goToEvent = (id) => {
  router.push(`/event/${id}`)
  eventId.value = id
  loadEventDetail()
}

const goToUserHome = (userId) => {
  if (userId) {
    router.push(`/user/${userId}`)
  }
}

const handleFollow = async () => {
  if (!userInfo.value.userId) {
    ElMessage.warning('请先登录')
    return
  }

  try {
    const res = await axios.post('/api/function/follow', {
      userId: userInfo.value.userId,
      followedId: event.value.organizerId
    })

    if (res.data.code === '0') {
      isFollowed.value = !isFollowed.value
      ElMessage.success(isFollowed.value ? '关注成功' : '取消关注成功')

      try {
        const statsRes = await axios.get('/api/function/getFollowStats', {
          params: { userId: userInfo.value.userId }
        })
        if (statsRes.data.code === '0') {
          const saved = localStorage.getItem('userInfo')
          const parsed = saved ? JSON.parse(saved) : {}
          const updated = {
            ...parsed,
            followingCount: statsRes.data.result?.followingCount || 0,
            followersCount: statsRes.data.result?.followersCount || 0
          }
          localStorage.setItem('userInfo', JSON.stringify(updated))
        }
      } catch (e) {
        // ignore
      }
    } else {
      ElMessage.error(res.data.message || '操作失败')
    }
  } catch (error) {
    console.error('关注操作失败:', error)
    ElMessage.error('操作失败')
  }
}

const getStatusType = (status) => {
  const map = { draft: 'info', published: 'success', ongoing: 'warning', finished: 'info', cancelled: 'danger' }
  return map[status] || 'info'
}

const getStatusText = (status) => {
  const map = { draft: '草稿', published: '即将开始', ongoing: '进行中', finished: '已结束', cancelled: '已取消' }
  return map[status] || status
}

const getJoinButtonText = () => {
  if (isJoined.value) return '已报名'
  if (!canJoin.value) return '活动已结束'
  return event.value.status === 'ongoing' ? '正在进行' : '立即报名'
}

const formatDateTime = (dateStr) => {
  if (!dateStr) return ''
  return new Date(dateStr).toLocaleString('zh-CN')
}

const formatDate = (dateStr) => {
  if (!dateStr) return ''
  return new Date(dateStr).toLocaleDateString('zh-CN')
}

onMounted(loadEventDetail)
</script>

<style scoped>
.event-detail-container { min-height: 100vh; background: #f5f5f5; }
.event-header { position: relative; height: 400px; overflow: hidden; }
.event-banner { width: 100%; height: 100%; object-fit: cover; }
.event-overlay { position: absolute; bottom: 0; left: 0; right: 0; padding: 40px; background: linear-gradient(transparent, rgba(0,0,0,0.8)); color: #fff; }
.event-overlay h1 { margin: 0 0 10px 0; font-size: 36px; }
.status-section { display: flex; align-items: center; }
.event-content { max-width: 1400px; margin: -50px auto 0; padding: 0 20px 40px; }
.description { line-height: 1.8; color: #333; font-size: 16px; }
.info-section, .tags-section { margin-top: 30px; }
.info-item { display: flex; align-items: center; gap: 10px; margin: 15px 0; color: #666; }
.organizer-section {
  display: flex;
  align-items: center;
  gap: 15px;
  padding: 15px;
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.3s;
}
.organizer-section:hover { background: #f5f5f5; }
.organizer-info { flex: 1; }
.organizer-name { font-weight: bold; font-size: 16px; margin: 0 0 5px 0; }
.organizer-bio { color: #999; font-size: 12px; margin: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.no-recommend { padding: 20px 0; }
.recommend-item {
  display: flex;
  gap: 10px;
  margin: 15px 0;
  padding: 10px;
  cursor: pointer;
  border-radius: 8px;
  transition: background 0.3s;
}
.recommend-item:hover { background: #f5f5f5; }
.recommend-item img { width: 100px; height: 75px; object-fit: cover; border-radius: 6px; }
.recommend-info { flex: 1; display: flex; flex-direction: column; justify-content: space-between; }
.recommend-title {
  font-weight: bold;
  margin: 0 0 5px 0;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.recommend-time { color: #999; font-size: 12px; margin: 5px 0; }
.recommend-tags { display: flex; gap: 5px; margin-top: 5px; }
</style>

