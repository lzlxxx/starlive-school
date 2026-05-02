<template>
  <div class="video-player-container">
    <div class="left-content">
      <div class="video-section">
        <video
          v-if="videoInfo.filePath"
          ref="videoRef"
          :src="videoInfo.filePath"
          controls
          autoplay
          class="video-player"
        />
        <div v-else class="loading">加载中...</div>
      </div>

      <div class="video-info">
        <h2>{{ videoInfo.title }}</h2>
        <p class="description">{{ videoInfo.description }}</p>
        
        <div class="video-stats">
          <span><el-icon><View /></el-icon> {{ videoInfo.views }}</span>
          <span><el-icon><Star /></el-icon> {{ videoInfo.likes }}</span>
          <span><el-icon><ChatDotRound /></el-icon> {{ videoInfo.comments }}</span>
        </div>
        
        <div class="video-actions">
          <el-button @click="handleLike" :type="isLiked ? 'primary' : ''">
            <el-icon><Star /></el-icon> {{ isLiked ? '已点赞' : '点赞' }}
          </el-button>
          <el-button @click="handleCollect" :type="isCollectedStatus ? 'primary' : ''">
            <el-icon><Collection /></el-icon> {{ isCollectedStatus ? '已收藏' : '收藏' }}
          </el-button>
        </div>
      </div>

      <div class="uploader-info">
        <el-avatar :src="uploaderInfo.avatarUrl" :size="50" />
        <div class="uploader-details">
          <h3>{{ uploaderInfo.userName }}</h3>
          <p>{{ uploaderInfo.bio }}</p>
        </div>
        <el-button
          :type="isSelfUploader || isFollowed ? 'default' : 'primary'"
          :disabled="isSelfUploader"
          @click="handleFollow"
        >
          {{ isSelfUploader || isFollowed ? '已关注' : '关注' }}
        </el-button>
      </div>

      <!-- 评论区 -->
      <Comments :video-id="String(videoId)" :uploader-id="videoInfo.uploaderId" />
    </div>

    <div class="recommend-section">
      <h3>相关推荐</h3>
      <div class="recommend-list">
        <div
          v-for="item in recommendList"
          :key="item.Id || item.id"
          class="recommend-item"
          @click="goToVideo(item.Id || item.id)"
        >
          <img :src="item.thumbnailPath" class="recommend-thumb" />
          <div class="recommend-info">
            <p class="recommend-title">{{ item.title }}</p>
            <p class="recommend-desc">{{ item.description }}</p>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, watch, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getVideoDetail } from '../api/video'
import { getUserByUserId } from '../api/user'
import { likeContent, followUser, favoriteContent, getCollectionFolders, isCollected, isFollowed as queryIsFollowed } from '../api/function'
import Comments from '../components/Comments.vue'
import axios from 'axios'

const route = useRoute()
const router = useRouter()
const videoId = ref(route.params.id)
const recommendList = ref([])

const videoRef = ref(null)
const videoInfo = ref({})
const uploaderInfo = ref({})
const isLiked = ref(false)
const isFollowed = ref(false)
const isCollectedStatus = ref(false)

const currentUser = computed(() => {
  const raw = localStorage.getItem('userInfo')
  return raw ? JSON.parse(raw) : null
})

const isSelfUploader = computed(() => {
  const me = currentUser.value?.userId
  const uploaderId = uploaderInfo.value?.userId
  return me != null && uploaderId != null && String(me) === String(uploaderId)
})

const handleLike = async () => {
  try {
    if (!currentUser.value) {
      ElMessage.warning('请先登录')
      return
    }
    const userInfo = currentUser.value
    await likeContent({
      userId: String(userInfo.userId),
      contentId: String(videoId.value),
      isCancel: isLiked.value ? 0 : 1,
      num: 1,
      type: 'video'
    })
    isLiked.value = !isLiked.value
    videoInfo.value.likes += isLiked.value ? 1 : -1
    ElMessage.success(isLiked.value ? '点赞成功' : '取消点赞')
  } catch (error) {
    console.error('点赞失败:', error)
    ElMessage.error('操作失败')
  }
}

const handleCollect = async () => {
  if (!currentUser.value) {
    ElMessage.warning('请先登录')
    return
  }
  const userInfo = currentUser.value

  if (isCollectedStatus.value) {
    // 取消收藏
    await favoriteContent({
      userId: String(userInfo.userId),
      contentId: String(videoId.value),
      type: 'video',
      action: 0
    })
    isCollectedStatus.value = false
    ElMessage.success('取消收藏')
  } else {
    // 收藏 - 弹窗输入收藏夹名称
    ElMessageBox.prompt('请输入收藏夹名称', '收藏', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      inputValue: '默认收藏夹'
    }).then(async ({ value }) => {
      await favoriteContent({
        userId: String(userInfo.userId),
        contentId: String(videoId.value),
        type: 'video',
        action: 1,
        folderName: value || '默认收藏夹'
      })
      isCollectedStatus.value = true
      ElMessage.success('收藏成功')
    }).catch(() => {})
  }
}

const handleFollow = async () => {
  try {
    if (!currentUser.value) {
      ElMessage.warning('请先登录')
      return
    }
    if (isSelfUploader.value) {
      return
    }

    const userInfo = currentUser.value
    await followUser({
      userId: String(userInfo.userId),
      authorId: String(uploaderInfo.value.userId)
    })
    isFollowed.value = !isFollowed.value
    ElMessage.success(isFollowed.value ? '关注成功' : '取消关注')
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

const loadVideo = async (id) => {
  try {
    const userInfo = currentUser.value

    const res = await getVideoDetail(id)
    if (res.code === '0') {
      videoInfo.value = res.result

      const userRes = await getUserByUserId(res.result.uploaderId)
      if (userRes.code === '0') {
        uploaderInfo.value = {
          userId: userRes.result.userId,
          userName: userRes.result.username,
          avatarUrl: userRes.result.avatarUrl,
          bio: userRes.result.bio
        }
      }
    }

    // 查询关注状态（自己视频：展示已关注但禁用；他人视频：按实际关注状态展示）
    if (currentUser.value && uploaderInfo.value?.userId != null) {
      if (String(currentUser.value.userId) === String(uploaderInfo.value.userId)) {
        isFollowed.value = true
      } else {
        const followRes = await queryIsFollowed(currentUser.value.userId, uploaderInfo.value.userId)
        if (followRes.code === '0') {
          isFollowed.value = !!followRes.result
        }
      }
    } else {
      isFollowed.value = false
    }

    // 查询点赞状态
    if (userInfo?.userId != null) {
      const likeRes = await axios.get(`/api/function/video/isLiked?userId=${userInfo.userId}&videoId=${id}`)
      console.log('点赞状态查询:', likeRes.data)
      if (likeRes.data.code === '0') {
        isLiked.value = likeRes.data.result
        console.log('isLiked 设置为:', isLiked.value)
      }
    } else {
      isLiked.value = false
    }

    // 查询收藏状态
    if (userInfo?.userId != null) {
      const collectRes = await isCollected(userInfo.userId, id)
      console.log('收藏状态查询:', collectRes)
      if (collectRes.code === '0') {
        isCollectedStatus.value = collectRes.result
        console.log('isCollected 设置为:', isCollectedStatus.value)
      }
    } else {
      isCollectedStatus.value = false
    }

    // 加载推荐
    const recRes = await axios.get(`/api/star-live/video/recommend?videoId=${id}`)
    console.log('推荐视频:', recRes.data)
    if (recRes.data.code === '0') {
      recommendList.value = recRes.data.result
      console.log('推荐列表:', recommendList.value)
    }
  } catch (error) {
    ElMessage.error('加载失败')
  }
}

const goToVideo = (id) => {
  router.push(`/video/${id}`)
}

watch(() => route.params.id, (newId) => {
  if (newId) {
    videoId.value = newId
    loadVideo(newId)
  }
})

onMounted(() => {
  loadVideo(videoId.value)
})
</script>

<style scoped>
.video-player-container {
  display: flex;
  gap: 20px;
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
}

.left-content {
  flex: 1;
}

.video-player {
  width: 100%;
  max-height: 70vh;
  background: #000;
  border-radius: 8px;
}

.video-info {
  margin-top: 20px;
}

.video-info h2 {
  margin: 0 0 10px 0;
}

.description {
  color: #666;
  margin: 10px 0;
}

.video-stats {
  display: flex;
  gap: 20px;
  margin: 15px 0;
  color: #666;
}

.video-stats span {
  display: flex;
  align-items: center;
  gap: 5px;
}

.video-actions {
  display: flex;
  gap: 10px;
  margin: 20px 0;
}

.uploader-info {
  display: flex;
  align-items: center;
  gap: 15px;
  padding: 20px;
  background: #f5f5f5;
  border-radius: 8px;
  margin-top: 20px;
}

.uploader-details {
  flex: 1;
}

.uploader-details h3 {
  margin: 0 0 5px 0;
}

.uploader-details p {
  margin: 0;
  color: #666;
  font-size: 14px;
}

.recommend-section {
  width: 350px;
  flex-shrink: 0;
}

.recommend-section h3 {
  margin: 0 0 15px 0;
  font-size: 18px;
}

.recommend-list {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.recommend-item {
  display: flex;
  gap: 10px;
  cursor: pointer;
  padding: 10px;
  border-radius: 8px;
  transition: background 0.2s;
}

.recommend-item:hover {
  background: #f5f5f5;
}

.recommend-thumb {
  width: 120px;
  height: 68px;
  object-fit: cover;
  border-radius: 4px;
}

.recommend-info {
  flex: 1;
}

.recommend-title {
  margin: 0 0 5px 0;
  font-size: 14px;
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.recommend-desc {
  margin: 0;
  font-size: 12px;
  color: #999;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>

