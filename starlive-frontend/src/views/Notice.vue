<template>
  <div class="notice-container">
    <div class="notice-header">
      <div class="title">
        <h2>通知</h2>
        <el-tag v-if="unreadTotal > 0" type="danger">未读 {{ unreadTotal }}</el-tag>
        <el-tag v-else type="success">全部已读</el-tag>
      </div>
      <div class="actions">
        <el-button size="small" @click="handleRefresh" :loading="loading">刷新</el-button>
        <el-button size="small" type="primary" @click="handleReadAll" :disabled="activeUnreadCount === 0">全部已读</el-button>
      </div>
    </div>

    <el-tabs v-model="activeTab" @tab-change="handleTabChange">
      <el-tab-pane :label="followTabLabel" name="FOLLOW" />
      <el-tab-pane :label="chatTabLabel" name="PRIVATE_CHAT" />
    </el-tabs>

    <el-empty v-if="!loading && notices.length === 0" description="暂无通知" />

    <div v-else class="notice-list">
      <el-card v-for="item in notices" :key="item.id" class="notice-item" shadow="hover">
        <div class="item-left">
          <el-avatar :src="item.actorAvatarUrl || '/default-avatar.png'" class="clickable" @click="handleItemClick(item)" />
        </div>
        <div class="item-content">
          <div class="item-text">
            <span class="actor clickable" @click="handleItemClick(item)">{{ item.actorName || item.actorId }}</span>
            <span class="msg">{{ formatType(item.type) }}</span>
            <el-tag v-if="item.readFlag === 0" size="small" type="danger">未读</el-tag>
          </div>
          <div class="time">{{ formatTime(item.createTime) }}</div>
        </div>
      </el-card>

      <div class="pager">
        <el-pagination
          background
          layout="prev, pager, next"
          :current-page="pageNum"
          :page-size="pageSize"
          :total="total"
          @current-change="handlePageChange"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getNoticeListByCategory, getUnreadNoticeCountByCategory, readAllNoticesByCategory } from '../api/notice'

const router = useRouter()

const loading = ref(false)
const notices = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(20)
const activeTab = ref('FOLLOW')
const unreadFollowCount = ref(0)
const unreadChatCount = ref(0)

const unreadTotal = computed(() => (unreadFollowCount.value || 0) + (unreadChatCount.value || 0))
const activeUnreadCount = computed(() => {
  return activeTab.value === 'PRIVATE_CHAT' ? (unreadChatCount.value || 0) : (unreadFollowCount.value || 0)
})

const followTabLabel = computed(() => {
  const c = unreadFollowCount.value || 0
  return c > 0 ? `关注(${c})` : '关注'
})

const chatTabLabel = computed(() => {
  const c = unreadChatCount.value || 0
  return c > 0 ? `私信(${c})` : '私信'
})

const goToUser = (userId) => {
  if (!userId) return
  router.push(`/user/${userId}`)
}

const goToChat = (userId) => {
  if (!userId) return
  router.push(`/chat/${userId}`)
}

const handleItemClick = (item) => {
  if (!item || !item.actorId) return
  if (item.type === 'PRIVATE_CHAT') {
    goToChat(item.actorId)
  } else {
    goToUser(item.actorId)
  }
}

const getUserId = () => {
  const saved = localStorage.getItem('userInfo')
  if (!saved) return null
  try {
    const parsed = JSON.parse(saved)
    return parsed.userId
  } catch (e) {
    return null
  }
}

const formatType = (type) => {
  if (type === 'MUTUAL_FOLLOW') return '回关了你'
  if (type === 'FOLLOW') return '关注了你'
  if (type === 'PRIVATE_CHAT') return '发来私信'
  return '触发了通知'
}

const formatTime = (t) => {
  if (!t) return ''
  const d = new Date(t)
  if (Number.isNaN(d.getTime())) return String(t)
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

const fetchUnread = async () => {
  const userId = getUserId()
  if (!userId) {
    unreadFollowCount.value = 0
    unreadChatCount.value = 0
    return
  }
  const [followRes, chatRes] = await Promise.all([
    getUnreadNoticeCountByCategory('FOLLOW'),
    getUnreadNoticeCountByCategory('PRIVATE_CHAT')
  ])
  unreadFollowCount.value = followRes.result || 0
  unreadChatCount.value = chatRes.result || 0
}

const fetchList = async () => {
  const userId = getUserId()
  if (!userId) {
    notices.value = []
    total.value = 0
    unreadFollowCount.value = 0
    unreadChatCount.value = 0
    return
  }

  loading.value = true
  try {
    const res = await getNoticeListByCategory(activeTab.value, pageNum.value, pageSize.value)
    const result = res.result || {}
    notices.value = result.list || []
    total.value = result.total || 0
  } finally {
    loading.value = false
  }
}

const handleRefresh = async () => {
  await Promise.all([fetchList(), fetchUnread()])
}

const handleReadAll = async () => {
  const userId = getUserId()
  if (!userId) return
  try {
    await readAllNoticesByCategory(activeTab.value)
    ElMessage.success('已全部标记为已读')
    await handleRefresh()
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

const handlePageChange = async (p) => {
  pageNum.value = p
  await fetchList()
}

const handleTabChange = async () => {
  pageNum.value = 1
  await handleRefresh()
}

onMounted(async () => {
  await handleRefresh()
})
</script>

<style scoped>
.notice-container {
  padding: 20px;
}

.notice-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.title {
  display: flex;
  align-items: center;
  gap: 10px;
}

.notice-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.notice-item {
  cursor: default;
}

.notice-item :deep(.el-card__body) {
  display: flex;
  gap: 12px;
  align-items: center;
}

.item-content {
  flex: 1;
}

.item-text {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
}

.actor {
  font-weight: 600;
}

.clickable {
  cursor: pointer;
}

.actor.clickable:hover {
  text-decoration: underline;
}

.time {
  margin-top: 6px;
  color: #999;
  font-size: 12px;
}

.pager {
  display: flex;
  justify-content: center;
  padding: 16px 0;
}
</style>
