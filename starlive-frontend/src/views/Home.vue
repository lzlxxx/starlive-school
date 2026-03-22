<template>
  <div class="home-container">
    <div class="video-list">
      <div 
        v-for="video in videoList" 
        :key="video.id" 
        class="video-item"
        @click="goToDetail(video.id)"
      >
        <div class="video-wrapper">
          <img :src="video.thumbnailPath" class="video-thumbnail" />
          <div class="video-overlay">
            <el-icon class="play-icon" :size="60"><VideoPlay /></el-icon>
          </div>
        </div>
        <div class="video-info">
          <h3 class="video-title">{{ video.title }}</h3>
          <p class="video-desc">{{ video.description }}</p>
          <div class="video-meta">
            <span class="author">@{{ video.author }}</span>
            <div class="stats">
              <span><el-icon><View /></el-icon> {{ formatNumber(video.views) }}</span>
              <span><el-icon><Star /></el-icon> {{ formatNumber(video.likes) }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
    
    <el-empty v-if="videoList.length === 0 && !loading" description="暂无视频" />

    <div ref="loadMoreTrigger" class="load-trigger"></div>

    <div v-if="loading" class="loading-more">
      <el-icon class="is-loading"><Loading /></el-icon>
      <span>加载中...</span>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { getRecommendVideos } from '../api/video'
import { ElMessage } from 'element-plus'

const router = useRouter()
const videoList = ref([])
const loading = ref(false)
const loadMoreTrigger = ref(null)
const lastId = ref(null)
const lastTime = ref(null)

const loadVideos = async () => {
  if (loading.value) return
  loading.value = true

  try {
    const res = await getRecommendVideos(lastId.value, lastTime.value)
    if (res.code === '0' && res.result && res.result.length > 0) {
      videoList.value.push(...res.result)
      const last = res.result[res.result.length - 1]
      lastId.value = last.id
      lastTime.value = last.uploadTimeStamp
    }
  } catch (error) {
    ElMessage.error('加载失败')
  }

  loading.value = false
}

// 格式化数字
const formatNumber = (num) => {
  if (num >= 10000) {
    return (num / 10000).toFixed(1) + 'w'
  }
  return num
}

// 跳转到视频详情
const goToDetail = (id) => {
  router.push(`/video/${id}`)
}

onMounted(() => {
  loadVideos()

  // 使用 IntersectionObserver 监听触发器
  const observer = new IntersectionObserver((entries) => {
    if (entries[0].isIntersecting && !loading.value) {
      loadVideos()
    }
  }, { threshold: 0.1 })

  if (loadMoreTrigger.value) {
    observer.observe(loadMoreTrigger.value)
  }

  onUnmounted(() => {
    observer.disconnect()
  })
})
</script>

<style scoped>
.home-container {
  max-width: 1400px;
  margin: 0 auto;
  padding: 20px;
}

.video-list {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
}

.video-item {
  cursor: pointer;
  border-radius: 8px;
  overflow: hidden;
  background: #fff;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
  transition: transform 0.3s, box-shadow 0.3s;
}

.video-item:hover {
  transform: translateY(-5px);
  box-shadow: 0 4px 16px rgba(0,0,0,0.15);
}

.video-wrapper {
  position: relative;
  width: 100%;
  padding-top: 56.25%;
  overflow: hidden;
  background: #000;
}

.video-thumbnail {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.video-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(0,0,0,0.3);
  opacity: 0;
  transition: opacity 0.3s;
}

.video-item:hover .video-overlay {
  opacity: 1;
}

.play-icon {
  color: #fff;
}

.video-info {
  padding: 15px;
}

.video-title {
  font-size: 16px;
  font-weight: 600;
  margin: 0 0 8px 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.video-desc {
  font-size: 14px;
  color: #666;
  margin: 0 0 10px 0;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.video-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 13px;
  color: #999;
}

.author {
  color: #409eff;
}

.stats {
  display: flex;
  gap: 15px;
}

.stats span {
  display: flex;
  align-items: center;
  gap: 4px;
}

.load-trigger {
  height: 1px;
  margin: 20px 0;
}

.loading-more {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 10px;
  padding: 30px;
  color: #999;
}

</style>

