<template>
  <div class="discover-container">
    <div class="search-bar">
      <el-input
        v-model="searchKeyword"
        placeholder="搜索活动..."
        size="large"
        @keyup.enter="handleSearch"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
        <template #append>
          <el-button @click="handleSearch">搜索</el-button>
        </template>
      </el-input>
      
      <el-button type="primary" size="large" @click="showCreateDialog = true">
        <el-icon><Plus /></el-icon>
        创建活动
      </el-button>
    </div>
    
    <el-tabs v-model="activeTab" @tab-change="handleTabChange">
      <el-tab-pane label="推荐活动" name="recommend"></el-tab-pane>
      <el-tab-pane label="附近活动" name="nearby"></el-tab-pane>
      <el-tab-pane label="我的活动" name="mine"></el-tab-pane>
    </el-tabs>
    
    <div class="event-list">
      <el-row :gutter="20">
        <el-col 
          v-for="event in eventList" 
          :key="event.id"
          :xs="24" :sm="12" :md="8" :lg="6"
        >
          <div class="event-card" @click="goToEventDetail(event.id)">
            <div class="event-poster">
              <img :src="event.posterUrl" />
              <div class="event-status" :class="event.status">
                {{ getStatusText(event.status) }}
              </div>
            </div>
            <div class="event-info">
              <h3 class="event-title">{{ event.title }}</h3>
              <div class="event-meta">
                <div class="meta-item">
                  <el-icon><Calendar /></el-icon>
                  <span>{{ formatDate(event.startTime) }}</span>
                </div>
                <div class="meta-item">
                  <el-icon><Location /></el-icon>
                  <span>{{ event.location }}</span>
                </div>
                <div class="meta-item">
                  <el-icon><User /></el-icon>
                  <span>{{ event.organizerName }}</span>
                </div>
              </div>
              <div class="event-rewards" v-if="event.rewards && event.rewards.length > 0">
                <el-tag 
                  v-for="reward in event.rewards.slice(0, 2)" 
                  :key="reward.id"
                  size="small"
                  type="warning"
                >
                  {{ reward.name }}
                </el-tag>
              </div>
            </div>
          </div>
        </el-col>
      </el-row>
    </div>
    
    <div v-if="loading" class="loading-more">
      <el-icon class="is-loading"><Loading /></el-icon>
      <span>加载中...</span>
    </div>
    
    <el-empty v-if="eventList.length === 0 && !loading" description="暂无活动" />
    
    <!-- 创建活动对话框 -->
    <el-dialog 
      v-model="showCreateDialog" 
      title="创建活动" 
      width="700px"
      :close-on-click-modal="false"
    >
      <el-form :model="eventForm" label-width="100px">
        <el-form-item label="活动标题" required>
          <el-input v-model="eventForm.title" placeholder="请输入活动标题" />
        </el-form-item>
        
        <el-form-item label="活动描述">
          <el-input 
            v-model="eventForm.description" 
            type="textarea" 
            :rows="4"
            placeholder="请输入活动描述"
            maxlength="500"
            show-word-limit
          />
        </el-form-item>
        
        <el-form-item label="活动时间" required>
          <el-date-picker
            v-model="eventForm.timeRange"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            format="YYYY-MM-DD HH:mm"
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </el-form-item>
        
        <el-form-item label="活动地点" required>
          <el-input v-model="eventForm.location" placeholder="请输入活动地点" />
        </el-form-item>
        
        <el-form-item label="活动封面">
          <el-upload
            class="poster-uploader"
            :show-file-list="false"
            :on-success="handlePosterSuccess"
            action="/api/upload"
          >
            <img v-if="eventForm.posterUrl" :src="eventForm.posterUrl" class="poster-preview" />
            <el-icon v-else class="poster-uploader-icon"><Plus /></el-icon>
          </el-upload>
        </el-form-item>
        
        <el-form-item label="活动奖励">
          <div class="rewards-list">
            <div 
              v-for="(reward, index) in eventForm.rewards" 
              :key="index"
              class="reward-item"
            >
              <el-input v-model="reward.name" placeholder="奖励名称" style="width: 200px" />
              <el-input v-model="reward.description" placeholder="奖励描述" style="width: 300px" />
              <el-button type="danger" text @click="removeReward(index)">
                <el-icon><Delete /></el-icon>
              </el-button>
            </div>
            <el-button type="primary" text @click="addReward">
              <el-icon><Plus /></el-icon>
              添加奖励
            </el-button>
          </div>
        </el-form-item>
      </el-form>
      
      <template #footer>
        <el-button @click="showCreateDialog = false">取消</el-button>
        <el-button type="primary" @click="handleCreateEvent" :loading="createLoading">
          创建
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createEvent, searchEvents } from '../api/event'

const router = useRouter()

const searchKeyword = ref('')
const activeTab = ref('recommend')
const eventList = ref([])
const loading = ref(false)
const showCreateDialog = ref(false)
const createLoading = ref(false)

const eventForm = ref({
  title: '',
  description: '',
  timeRange: [],
  location: '',
  posterUrl: '',
  rewards: []
})

// 搜索活动
const handleSearch = async () => {
  loading.value = true
  try {
    const res = await searchEvents({ keyword: searchKeyword.value })
    if (res.code === '0') {
      eventList.value = res.result || []
    }
  } catch (error) {
    ElMessage.error('搜索失败')
  } finally {
    loading.value = false
  }
}

// 切换标签
const handleTabChange = (tab) => {
  loadEvents()
}

// 加载活动列表
const loadEvents = async () => {
  loading.value = true
  try {
    // 这里应该根据 activeTab 调用不同的API
    // 暂时使用模拟数据
    eventList.value = [
      {
        id: 1,
        title: '春季音乐节',
        description: '精彩的音乐盛宴',
        posterUrl: 'https://via.placeholder.com/300x400',
        startTime: new Date(),
        location: '北京朝阳公园',
        organizerName: '音乐协会',
        status: 'ongoing',
        rewards: [
          { id: 1, name: '一等奖', description: '奖金5000元' }
        ]
      }
    ]
  } catch (error) {
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

// 格式化日期
const formatDate = (date) => {
  if (!date) return ''
  const d = new Date(date)
  return `${d.getMonth() + 1}月${d.getDate()}日`
}

// 获取状态文本
const getStatusText = (status) => {
  const statusMap = {
    'upcoming': '即将开始',
    'ongoing': '进行中',
    'ended': '已结束'
  }
  return statusMap[status] || '未知'
}

// 跳转到活动详情
const goToEventDetail = (id) => {
  router.push(`/event/${id}`)
}

// 上传封面成功
const handlePosterSuccess = (response) => {
  eventForm.value.posterUrl = response.url
  ElMessage.success('上传成功')
}

// 添加奖励
const addReward = () => {
  eventForm.value.rewards.push({
    name: '',
    description: ''
  })
}

// 删除奖励
const removeReward = (index) => {
  eventForm.value.rewards.splice(index, 1)
}

// 创建活动
const handleCreateEvent = async () => {
  if (!eventForm.value.title) {
    ElMessage.warning('请输入活动标题')
    return
  }

  if (!eventForm.value.timeRange || eventForm.value.timeRange.length !== 2) {
    ElMessage.warning('请选择活动时间')
    return
  }

  if (!eventForm.value.location) {
    ElMessage.warning('请输入活动地点')
    return
  }

  createLoading.value = true
  try {
    const userInfo = JSON.parse(localStorage.getItem('userInfo'))
    const data = {
      title: eventForm.value.title,
      description: eventForm.value.description,
      startTime: eventForm.value.timeRange[0],
      endTime: eventForm.value.timeRange[1],
      location: eventForm.value.location,
      posterUrl: eventForm.value.posterUrl,
      organizerId: userInfo.userId,
      organizerName: userInfo.userName,
      rewards: eventForm.value.rewards,
      locationPoint: {
        lat: 39.9042,
        lon: 116.4074
      }
    }

    await createEvent(data)
    ElMessage.success('创建成功')
    showCreateDialog.value = false
    loadEvents()
  } catch (error) {
    ElMessage.error('创建失败')
  } finally {
    createLoading.value = false
  }
}

onMounted(() => {
  loadEvents()
})
</script>

<style scoped>
.discover-container {
  max-width: 1400px;
  margin: 0 auto;
  padding: 20px;
}

.search-bar {
  display: flex;
  gap: 15px;
  margin-bottom: 20px;
}

.search-bar .el-input {
  flex: 1;
}

.event-list {
  margin-top: 20px;
}

.event-card {
  background: #fff;
  border-radius: 8px;
  overflow: hidden;
  cursor: pointer;
  transition: transform 0.3s, box-shadow 0.3s;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
  margin-bottom: 20px;
}

.event-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 4px 16px rgba(0,0,0,0.15);
}

.event-poster {
  position: relative;
  width: 100%;
  padding-top: 133%;
  overflow: hidden;
  background: #f5f5f5;
}

.event-poster img {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.event-status {
  position: absolute;
  top: 10px;
  right: 10px;
  padding: 5px 10px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 600;
  color: #fff;
}

.event-status.upcoming {
  background: #409eff;
}

.event-status.ongoing {
  background: #67c23a;
}

.event-status.ended {
  background: #909399;
}

.event-info {
  padding: 15px;
}

.event-title {
  font-size: 16px;
  font-weight: 600;
  margin: 0 0 10px 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.event-meta {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 10px;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 13px;
  color: #666;
}

.event-rewards {
  display: flex;
  gap: 5px;
  flex-wrap: wrap;
}

.loading-more {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 10px;
  padding: 30px;
  color: #999;
}

.poster-uploader {
  width: 200px;
  height: 266px;
  border: 1px dashed #d9d9d9;
  border-radius: 6px;
  cursor: pointer;
  overflow: hidden;
}

.poster-preview {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.poster-uploader-icon {
  font-size: 28px;
  color: #8c939d;
  width: 200px;
  height: 266px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.rewards-list {
  width: 100%;
}

.reward-item {
  display: flex;
  gap: 10px;
  margin-bottom: 10px;
  align-items: center;
}
</style>

