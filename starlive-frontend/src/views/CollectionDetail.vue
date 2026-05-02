<template>
  <div class="collection-detail">
    <div class="header">
      <el-button @click="goBack" text>
        <el-icon><ArrowLeft /></el-icon>
        返回
      </el-button>
      <h2>{{ folderName }}</h2>
      <p>共 {{ totalCount }} 个视频</p>
    </div>

    <div class="video-grid">
      <div
        v-for="video in videoList"
        :key="video.id"
        class="video-card"
        @click="playVideo(video.id)"
      >
        <img :src="video.thumbnailPath" class="thumbnail" />
        <div class="video-info">
          <h3>{{ video.title }}</h3>
          <div class="stats">
            <span><el-icon><View /></el-icon> {{ video.views }}</span>
            <span><el-icon><Star /></el-icon> {{ video.likes }}</span>
          </div>
        </div>
      </div>
    </div>

    <el-pagination
      v-if="totalCount > 10"
      v-model:current-page="currentPage"
      :page-size="10"
      :total="totalCount"
      @current-change="loadVideos"
      layout="prev, pager, next"
    />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getCollectionDetail } from '../api/function'

const route = useRoute()
const router = useRouter()

const folderId = ref(route.query.folderId)
const folderName = ref('收藏夹')
const videoList = ref([])
const currentPage = ref(1)
const totalCount = ref(0)

const loadVideos = async () => {
  try {
    const res = await getCollectionDetail(folderId.value, currentPage.value)
    console.log('收藏夹详情:', res)
    if (res.code === '0') {
      videoList.value = res.result || []
      totalCount.value = videoList.value.length
    }
  } catch (error) {
    console.error('加载失败:', error)
    ElMessage.error('加载失败')
  }
}

const playVideo = (videoId) => {
  router.push(`/video/${videoId}`)
}

const goBack = () => {
  router.back()
}

onMounted(() => {
  loadVideos()
})
</script>

<style scoped>
.collection-detail {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
}

.header {
  margin-bottom: 30px;
}

.header h2 {
  margin: 10px 0;
}

.header p {
  color: #999;
}

.video-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 20px;
  margin-bottom: 30px;
}

.video-card {
  cursor: pointer;
  border-radius: 8px;
  overflow: hidden;
  transition: transform 0.3s;
  background: #fff;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
}

.video-card:hover {
  transform: translateY(-5px);
}

.thumbnail {
  width: 100%;
  height: 160px;
  object-fit: cover;
}

.video-info {
  padding: 15px;
}

.video-info h3 {
  margin: 0 0 10px 0;
  font-size: 16px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.stats {
  display: flex;
  gap: 15px;
  color: #999;
  font-size: 14px;
}

.stats span {
  display: flex;
  align-items: center;
  gap: 5px;
}

.el-pagination {
  display: flex;
  justify-content: center;
}
</style>

