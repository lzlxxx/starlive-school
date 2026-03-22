<template>
  <div class="event-list-container">
    <div class="header">
      <h1>活动广场</h1>
      <div class="header-actions">
        <el-input v-model="searchTag" placeholder="搜索标签..." style="width: 300px; margin-right: 10px" @keyup.enter="searchByTag">
          <template #append>
            <el-button @click="searchByTag"><el-icon><Search /></el-icon></el-button>
          </template>
        </el-input>
        <el-button type="primary" @click="goToCreate">
          <el-icon><Plus /></el-icon>
          创建活动
        </el-button>
      </div>
    </div>

    <el-tabs v-model="activeTab" @tab-change="handleTabChange">
      <el-tab-pane label="全部活动" name="all"></el-tab-pane>
      <el-tab-pane label="进行中" name="ongoing"></el-tab-pane>
      <el-tab-pane label="即将开始" name="published"></el-tab-pane>
      <el-tab-pane label="已结束" name="finished"></el-tab-pane>
      <el-tab-pane label="我的活动" name="my"></el-tab-pane>
    </el-tabs>

    <div v-if="events.length === 0" class="empty-state">
      <el-empty :description="getEmptyText()" />
    </div>

    <div v-else class="event-grid">
      <div v-for="event in events" :key="event.id" class="event-card" @click="goToDetail(event.id)">
        <div class="event-badge" v-if="activeTab === 'my'">
          <el-tag type="success" size="small">已报名</el-tag>
        </div>
        <img :src="event.posterUrl || '/default-event.jpg'" class="event-poster" />
        <div class="event-info">
          <h3>{{ event.title }}</h3>
          <p class="event-desc">{{ event.description }}</p>
          <div class="event-meta">
            <span><el-icon><Location /></el-icon> {{ event.location }}</span>
            <span><el-icon><Clock /></el-icon> {{ formatDate(event.startTime) }}</span>
          </div>
          <div class="event-tags" v-if="event.tags">
            <el-tag v-for="tag in event.tags.split(',')" :key="tag" size="small">{{ tag }}</el-tag>
          </div>
        </div>
      </div>
    </div>

    <el-pagination
      v-if="total > pageSize"
      :current-page="currentPage"
      :page-size="pageSize"
      :total="total"
      layout="prev, pager, next"
      @current-change="handlePageChange"
    />
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import axios from 'axios'

const router = useRouter()
const events = ref([])
const activeTab = ref('all')
const searchTag = ref('')
const currentPage = ref(1)
const pageSize = ref(12)
const total = ref(0)
const userInfo = computed(() => JSON.parse(localStorage.getItem('userInfo') || '{}'))

const loadEvents = async () => {
  try {
    // 如果是"我的活动"标签页
    if (activeTab.value === 'my') {
      if (!userInfo.value.userId) {
        ElMessage.warning('请先登录')
        events.value = []
        return
      }

      const res = await axios.get('/event/myEvents', {
        params: { userId: userInfo.value.userId }
      })

      if (res.data.code === '0') {
        events.value = res.data.result || []
        total.value = events.value.length
      }
      return
    }

    // 其他标签页
    const status = activeTab.value === 'all' ? '' : activeTab.value
    console.log('请求参数:', { status, page: currentPage.value, size: pageSize.value })

    const res = await axios.get('/event/list', {
      params: {
        status,
        page: currentPage.value,
        size: pageSize.value
      }
    })

    console.log('活动列表响应:', res.data)

    if (res.data.code === '0') {
      events.value = res.data.result || []
      total.value = events.value.length
      console.log('加载的活动数量:', events.value.length)
    } else {
      ElMessage.error(res.data.message || '加载失败')
    }
  } catch (error) {
    console.error('加载活动失败:', error)
    ElMessage.error('加载活动失败')
  }
}

const searchByTag = async () => {
  try {
    console.log('搜索标签:', searchTag.value)

    const res = await axios.get('/event/recommend', {
      params: {
        tags: searchTag.value,
        limit: 20
      }
    })

    console.log('搜索结果:', res.data)

    if (res.data.code === '0') {
      events.value = res.data.result || []
      console.log('搜索到的活动数量:', events.value.length)
      if (events.value.length === 0) {
        ElMessage.info('未找到相关活动')
      }
    }
  } catch (error) {
    console.error('搜索失败:', error)
    ElMessage.error('搜索失败')
  }
}

const handleTabChange = () => {
  currentPage.value = 1
  loadEvents()
}

const handlePageChange = (page) => {
  currentPage.value = page
  loadEvents()
}

const goToDetail = (eventId) => {
  router.push(`/event/${eventId}`)
}

const goToCreate = () => {
  router.push('/event/create')
}

const formatDate = (dateStr) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return date.toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' })
}

const getEmptyText = () => {
  const textMap = {
    'all': '暂无活动',
    'ongoing': '暂无进行中的活动',
    'published': '暂无即将开始的活动',
    'finished': '暂无已结束的活动',
    'my': '您还没有报名任何活动'
  }
  return textMap[activeTab.value] || '暂无活动'
}

onMounted(loadEvents)
</script>

<style scoped>
.event-list-container { padding: 20px; max-width: 1400px; margin: 0 auto; }
.header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.header-actions { display: flex; align-items: center; }
.empty-state { padding: 60px 0; text-align: center; }
.event-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(300px, 1fr)); gap: 20px; margin: 20px 0; }
.event-card { position: relative; background: #fff; border-radius: 8px; overflow: hidden; cursor: pointer; transition: transform 0.3s, box-shadow 0.3s; }
.event-card:hover { transform: translateY(-5px); box-shadow: 0 4px 12px rgba(0,0,0,0.15); }
.event-badge { position: absolute; top: 10px; right: 10px; z-index: 10; }
.event-poster { width: 100%; height: 200px; object-fit: cover; }
.event-info { padding: 15px; }
.event-info h3 { margin: 0 0 10px 0; font-size: 18px; }
.event-desc { color: #666; font-size: 14px; margin: 10px 0; overflow: hidden; text-overflow: ellipsis; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; }
.event-meta { display: flex; gap: 15px; color: #999; font-size: 12px; margin: 10px 0; }
.event-tags { display: flex; gap: 5px; flex-wrap: wrap; margin-top: 10px; }
</style>

