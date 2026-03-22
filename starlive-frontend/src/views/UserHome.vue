<template>
  <div class="user-home-container">
    <div class="user-header">
      <el-avatar :src="userInfo.avatarUrl || '/default-avatar.png'" :size="100" />
      <div class="user-info">
        <h2>{{ userInfo.userName || userInfo.username }}</h2>
        <p>{{ userInfo.bio }}</p>
        <div class="user-stats">
          <span>{{ worksTotal }} 作品</span>
          <span>{{ followersCount }} 粉丝</span>
          <span>{{ followingCount }} 关注</span>
        </div>
        <el-button v-if="!isCurrentUser && isMutualFollow" type="success" @click="goToChat">私信</el-button>
        <el-button v-if="!isCurrentUser" :type="isFollowed ? 'default' : 'primary'" @click="handleFollow">
          {{ isFollowed ? '已关注' : '+ 关注' }}
        </el-button>
      </div>
    </div>
    
    <div class="user-works">
      <h3>TA的作品</h3>
      <div v-if="worksList.length === 0" class="empty-works">
        <el-empty description="暂无作品" />
      </div>
      <div v-else class="works-grid">
        <div v-for="work in worksList" :key="work.id" class="work-item" @click="goToVideo(work.id)">
          <img :src="work.thumbnailPath" />
          <div class="work-info">
            <p class="work-title">{{ work.title }}</p>
          </div>
        </div>
      </div>
    </div>

    <el-dialog v-model="followDialogVisible" :title="followDialogTitle" width="520px">
      <div v-if="followList.length === 0">
        <el-empty description="暂无数据" />
      </div>
      <div v-else class="follow-list">
        <div
          v-for="u in followList"
          :key="u.userId"
          class="follow-item"
          @click="goToUser(u.userId)"
        >
          <el-avatar :src="u.avatarUrl || '/default-avatar.png'" :size="44" />
          <div class="follow-item-info">
            <div class="follow-item-name">{{ u.userName || u.username }}</div>
            <div class="follow-item-bio">{{ u.bio }}</div>
          </div>
        </div>
      </div>

      <template #footer>
        <el-button @click="followDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import axios from 'axios'
import { getUserByUserId } from '../api/user'

const router = useRouter()

const route = useRoute()
const userInfo = ref({})
const worksList = ref([])
const worksTotal = ref(0)
const isFollowed = ref(false)
const isMutualFollow = ref(false)
const followersCount = ref(0)
const followingCount = ref(0)

const followDialogVisible = ref(false)
const followDialogType = ref('followers')
const followList = ref([])

const currentUser = computed(() => JSON.parse(localStorage.getItem('userInfo') || '{}'))
const getNumericUserId = (u) => {
  if (!u) return null
  const raw = u.userId ?? u.id ?? u.user_id ?? u.userID ?? u.uid
  const n = Number(raw)
  return Number.isFinite(n) ? n : null
}

const routeUserId = computed(() => {
  const n = Number(route.params.id)
  return Number.isFinite(n) ? n : null
})

const currentUserId = computed(() => getNumericUserId(currentUser.value))
const homeUserId = computed(() => getNumericUserId(userInfo.value))

const isCurrentUser = computed(() => {
  if (routeUserId.value != null && currentUserId.value != null) {
    return routeUserId.value === currentUserId.value
  }
  if (homeUserId.value != null && currentUserId.value != null) {
    return homeUserId.value === currentUserId.value
  }
  return false
})

const followDialogTitle = computed(() => (followDialogType.value === 'following' ? '关注列表' : '粉丝列表'))

const loadUserInfo = async () => {
  try {
    const userId = route.params.id
    console.log('加载用户信息，userId:', userId)

    const res = await getUserByUserId(userId)
    console.log('用户信息响应:', res)

    if (res.code === '0') {
      userInfo.value = res.result
      console.log('用户信息:', userInfo.value)

      loadUserWorks()
      loadFollowStats()
      if (!isCurrentUser.value) {
        refreshFollowState()
      }
    }
  } catch (error) {
    console.error('加载用户信息失败:', error)
    ElMessage.error('加载用户信息失败')
  }
}

const loadUserWorks = async () => {
  try {
    console.log('加载用户作品，userId:', userInfo.value.userId)

    const res = await axios.get('/api/video/user/works', {
      params: { userId: userInfo.value.userId, pageNum: 1, pageSize: 24 }
    })

    console.log('作品列表响应:', res.data)

    if (res.data.code === '0') {
      worksList.value = res.data.result?.list || []
      worksTotal.value = res.data.result?.total ?? 0
      console.log('作品列表:', worksList.value)
    }
  } catch (error) {
    console.error('加载作品失败:', error)
  }
}

const loadFollowStats = async () => {
  try {
    const res = await axios.get('/api/function/getFollowStats', {
      params: { userId: userInfo.value.userId }
    })

    if (res.data.code === '0') {
      followersCount.value = res.data.result.followersCount || 0
      followingCount.value = res.data.result.followingCount || 0
    }
  } catch (error) {
    console.error('加载关注数据失败:', error)
  }
}

const refreshFollowState = async () => {
  if (!currentUser.value.userId) {
    isMutualFollow.value = false
    isFollowed.value = false
    return
  }
  if (!userInfo.value.userId) {
    isMutualFollow.value = false
    isFollowed.value = false
    return
  }

  try {
    const [forward, reverse] = await Promise.all([
      axios.get('/api/function/isFollowed', {
        params: {
          userId: currentUser.value.userId,
          followedId: userInfo.value.userId
        }
      }),
      axios.get('/api/function/isFollowed', {
        params: {
          userId: userInfo.value.userId,
          followedId: currentUser.value.userId
        }
      })
    ])

    if (forward.data.code === '0') {
      isFollowed.value = Boolean(forward.data.result)
    }
    if (forward.data.code === '0' && reverse.data.code === '0') {
      isMutualFollow.value = Boolean(forward.data.result && reverse.data.result)
    } else {
      isMutualFollow.value = false
    }
  } catch (error) {
    console.error('检查互关状态失败:', error)
  }
}

const handleFollow = async () => {
  if (!currentUser.value.userId) {
    ElMessage.warning('请先登录')
    return
  }

  try {
    const res = await axios.post('/api/function/follow', {
      userId: currentUser.value.userId,
      followedId: userInfo.value.userId
    })

    if (res.data.code === '0') {
      isFollowed.value = !isFollowed.value
      await refreshFollowState()
      ElMessage.success(isFollowed.value ? '关注成功' : '取消关注成功')
      loadFollowStats()
    } else {
      ElMessage.error(res.data.message || '操作失败')
    }
  } catch (error) {
    console.error('关注操作失败:', error)
    ElMessage.error('操作失败')
  }
}

const goToVideo = (videoId) => {
  router.push(`/video/${videoId}`)
}

const goToChat = () => {
  if (!userInfo.value.userId) {
    return
  }
  router.push(`/chat/${userInfo.value.userId}`)
}

const goToUser = (userId) => {
  followDialogVisible.value = false
  router.push(`/user/${userId}`)
}

const openFollowDialog = async (type) => {
  ElMessage.warning('关注/粉丝列表仅可在个人中心查看')
  return
  if (!userInfo.value.userId) {
    ElMessage.warning('用户信息未加载完成')
    return
  }
  followDialogType.value = type
  followDialogVisible.value = true
  followList.value = []
  await loadFollowList()
}

const loadFollowList = async () => {
  try {
    if (!isCurrentUser.value) {
      return
    }
    const api = followDialogType.value === 'following' ? '/api/function/following/list' : '/api/function/followers/list'
    const res = await axios.get(api, {
      params: { userId: userInfo.value.userId, pageNum: 1, pageSize: 50 }
    })
    if (res.data.code === '0') {
      followList.value = res.data.result?.list || []
    }
  } catch (e) {
    console.error('加载关注/粉丝列表失败:', e)
  }
}

watch(
  () => route.params.id,
  () => {
    loadUserInfo()
  }
)

onMounted(() => {
  loadUserInfo()
})
</script>

<style scoped>
.user-home-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
}

.user-header {
  background: #fff;
  padding: 30px;
  border-radius: 8px;
  display: flex;
  gap: 30px;
  margin-bottom: 20px;
}

.user-info {
  flex: 1;
}

.user-stats {
  display: flex;
  gap: 20px;
  margin: 15px 0;
}

.stat-clickable {
  cursor: pointer;
}

.follow-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.follow-item {
  display: flex;
  gap: 12px;
  padding: 8px;
  border-radius: 6px;
  cursor: pointer;
}

.follow-item:hover {
  background: #f5f7fa;
}

.follow-item-info {
  flex: 1;
  overflow: hidden;
}

.follow-item-name {
  font-weight: 600;
}

.follow-item-bio {
  font-size: 12px;
  color: #909399;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.user-works h3 {
  margin-bottom: 20px;
}

.works-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 15px;
}

.work-item {
  position: relative;
  padding-top: 133%;
  overflow: hidden;
  border-radius: 8px;
}

.work-item img {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}
</style>

