<template>
  <div class="collection-container">
    <h2>我的收藏</h2>
    
    <div class="collection-content">
      <div class="folder-sidebar">
        <div 
          v-for="folder in folders" 
          :key="folder.id"
          class="folder-item"
          :class="{ active: currentFolderId === folder.id }"
          @click="selectFolder(folder.id)"
        >
          <el-icon><Folder /></el-icon>
          <span>{{ folder.name }}</span>
          <span class="count">{{ folder.count }}</span>
        </div>
      </div>
      
      <div class="videos-content">
        <div class="videos-grid">
          <div v-for="video in videos" :key="video.id" class="video-item">
            <img :src="video.thumbnailPath" />
            <div class="video-info">
              <h4>{{ video.title }}</h4>
              <span>{{ video.author }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { getCollectionFolders, getCollectionDetail } from '../api/function'

const route = useRoute()
const folders = ref([])
const videos = ref([])
const currentFolderId = ref(null)

const selectFolder = async (folderId) => {
  currentFolderId.value = folderId
  const res = await getCollectionDetail(folderId, 1)
  if (res.code === '0') {
    videos.value = res.result || []
  }
}

onMounted(async () => {
  const userInfo = JSON.parse(localStorage.getItem('userInfo'))
  const res = await getCollectionFolders(userInfo.userId)
  if (res.code === '0') {
    folders.value = res.result || []
    if (folders.value.length > 0) {
      selectFolder(folders.value[0].id)
    }
  }
})
</script>

<style scoped>
.collection-container {
  max-width: 1400px;
  margin: 0 auto;
  padding: 20px;
}

.collection-content {
  display: flex;
  gap: 20px;
  margin-top: 20px;
}

.folder-sidebar {
  width: 250px;
  background: #fff;
  border-radius: 8px;
  padding: 15px;
}

.folder-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px;
  cursor: pointer;
  border-radius: 4px;
  transition: background 0.3s;
}

.folder-item:hover,
.folder-item.active {
  background: #f5f5f5;
}

.folder-item .count {
  margin-left: auto;
  color: #999;
}

.videos-content {
  flex: 1;
}

.videos-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 15px;
}

.video-item {
  cursor: pointer;
}

.video-item img {
  width: 100%;
  height: 112px;
  object-fit: cover;
  border-radius: 4px;
}

.video-info h4 {
  margin: 8px 0 4px 0;
  font-size: 14px;
}

.video-info span {
  font-size: 12px;
  color: #999;
}
</style>

