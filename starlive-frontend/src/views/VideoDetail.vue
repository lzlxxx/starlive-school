<template>
  <div class="video-detail-container">
    <el-row :gutter="20">
      <!-- 左侧视频播放区 -->
      <el-col :span="16">
        <div class="video-player-wrapper">
          <video 
            ref="videoPlayer"
            class="video-player"
            :src="videoInfo.filePath"
            controls
            autoplay
          ></video>
        </div>
        
        <div class="video-info-card">
          <h1 class="video-title">{{ videoInfo.title }}</h1>
          <div class="video-stats">
            <span><el-icon><View /></el-icon> {{ formatNumber(videoInfo.views) }} 播放</span>
            <span>{{ formatDate(videoInfo.uploadTime) }}</span>
          </div>
          
          <div class="video-actions">
            <el-button 
              :type="isLiked ? 'primary' : 'default'"
              @click="handleLike"
            >
              <el-icon><Star /></el-icon>
              {{ isLiked ? '已点赞' : '点赞' }} {{ formatNumber(videoInfo.likes) }}
            </el-button>
            
            <el-button @click="showCollectionDialog = true">
              <el-icon><FolderAdd /></el-icon>
              收藏 {{ formatNumber(videoInfo.totalCollections) }}
            </el-button>
            
            <el-button>
              <el-icon><Share /></el-icon>
              分享
            </el-button>
          </div>
          
          <el-divider />
          
          <div class="author-info">
            <el-avatar :src="authorInfo.avatarUrl" :size="50" />
            <div class="author-detail">
              <div class="author-name">{{ authorInfo.username }}</div>
              <div class="author-bio">{{ authorInfo.bio }}</div>
            </div>
            <el-button 
              :type="isFollowed ? 'default' : 'primary'"
              @click="handleFollow"
            >
              {{ isFollowed ? '已关注' : '+ 关注' }}
            </el-button>
          </div>
          
          <div class="video-description">
            <p>{{ videoInfo.description }}</p>
            <div class="video-tags">
              <el-tag 
                v-for="tag in videoTags" 
                :key="tag"
                type="info"
              >
                #{{ tag }}
              </el-tag>
            </div>
          </div>
        </div>
        
        <!-- 评论区 -->
        <div class="comment-section">
          <h3>评论 {{ videoInfo.comments }}</h3>
          
          <div class="comment-input">
            <el-avatar :src="currentUser?.avatarUrl" :size="40" />
            <el-input
              v-model="commentText"
              type="textarea"
              :rows="3"
              placeholder="发表你的评论..."
              maxlength="500"
              show-word-limit
            />
            <el-button type="primary" @click="submitComment">发表</el-button>
          </div>
          
          <div class="comment-list">
            <div 
              v-for="comment in commentList" 
              :key="comment.commentId"
              class="comment-item"
            >
              <el-avatar :src="comment.avatarUrl" :size="40" />
              <div class="comment-content">
                <div class="comment-header">
                  <span class="comment-username">{{ comment.username }}</span>
                  <span class="comment-location">{{ comment.userLocation }}</span>
                </div>
                <p class="comment-text">{{ comment.comment }}</p>
                <div class="comment-actions">
                  <span class="comment-time">{{ formatDate(comment.createTime) }}</span>
                  <el-button text @click="handleCommentLike(comment)">
                    <el-icon><Star /></el-icon>
                    {{ comment.likeCount }}
                  </el-button>
                  <el-button text @click="showReplyInput(comment)">
                    <el-icon><ChatDotRound /></el-icon>
                    回复 {{ comment.repliesCount }}
                  </el-button>
                </div>
                
                <!-- 回复列表 -->
                <div v-if="comment.showReplies" class="reply-list">
                  <div 
                    v-for="reply in comment.replies" 
                    :key="reply.commentId"
                    class="reply-item"
                  >
                    <el-avatar :src="reply.avatarUrl" :size="32" />
                    <div class="reply-content">
                      <span class="reply-username">{{ reply.username }}</span>
                      <span class="reply-to">回复 @{{ reply.toUsername }}</span>
                      <p>{{ reply.comment }}</p>
                    </div>
                  </div>
                </div>
                
                <!-- 回复输入框 -->
                <div v-if="comment.showReplyInput" class="reply-input">
                  <el-input
                    v-model="comment.replyText"
                    placeholder="写下你的回复..."
                    @keyup.enter="submitReply(comment)"
                  >
                    <template #append>
                      <el-button @click="submitReply(comment)">回复</el-button>
                    </template>
                  </el-input>
                </div>
              </div>
            </div>
          </div>
          
          <div v-if="hasMoreComments" class="load-more">
            <el-button @click="loadMoreComments">加载更多评论</el-button>
          </div>
        </div>
      </el-col>
      
      <!-- 右侧推荐视频 -->
      <el-col :span="8">
        <div class="recommend-section">
          <h3>相关推荐</h3>
          <div class="recommend-list">
            <div 
              v-for="video in recommendList" 
              :key="video.id"
              class="recommend-item"
              @click="goToVideo(video.id)"
            >
              <img :src="video.thumbnailPath" class="recommend-thumb" />
              <div class="recommend-info">
                <h4>{{ video.title }}</h4>
                <p>{{ video.author }}</p>
                <span>{{ formatNumber(video.views) }} 播放</span>
              </div>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>
    
    <!-- 收藏对话框 -->
    <el-dialog v-model="showCollectionDialog" title="收藏到" width="500px">
      <div class="collection-folders">
        <div 
          v-for="folder in collectionFolders" 
          :key="folder.id"
          class="folder-item"
          @click="collectToFolder(folder.id)"
        >
          <el-icon><Folder /></el-icon>
          <span>{{ folder.name }}</span>
          <span class="folder-count">{{ folder.count }}</span>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { likeContent, followUser, favoriteContent, getCollectionFolders } from '../api/function'

const route = useRoute()
const router = useRouter()

const videoInfo = ref({
  id: null,
  title: '',
  description: '',
  filePath: '',
  thumbnailPath: '',
  views: 0,
  likes: 0,
  totalCollections: 0,
  comments: 0,
  uploadTime: new Date()
})

const authorInfo = ref({
  userId: null,
  username: '',
  avatarUrl: '',
  bio: ''
})

const currentUser = computed(() => {
  const user = localStorage.getItem('userInfo')
  return user ? JSON.parse(user) : null
})

const isLiked = ref(false)
const isFollowed = ref(false)
const videoTags = ref([])
const commentText = ref('')
const commentList = ref([])
const hasMoreComments = ref(true)
const recommendList = ref([])
const showCollectionDialog = ref(false)
const collectionFolders = ref([])

// 格式化数字
const formatNumber = (num) => {
  if (num >= 10000) return (num / 10000).toFixed(1) + 'w'
  return num
}

// 格式化日期
const formatDate = (date) => {
  if (!date) return ''
  const d = new Date(date)
  const now = new Date()
  const diff = now - d
  const minute = 60 * 1000
  const hour = 60 * minute
  const day = 24 * hour

  if (diff < minute) return '刚刚'
  if (diff < hour) return Math.floor(diff / minute) + '分钟前'
  if (diff < day) return Math.floor(diff / hour) + '小时前'
  if (diff < 7 * day) return Math.floor(diff / day) + '天前'

  return d.toLocaleDateString()
}

// 点赞
const handleLike = async () => {
  if (!currentUser.value) {
    ElMessage.warning('请先登录')
    return
  }

  try {
    await likeContent({
      userId: currentUser.value.userId.toString(),
      contentId: videoInfo.value.id.toString(),
      isCancel: isLiked.value ? 0 : 1,
      num: 1,
      type: 'video'
    })
    isLiked.value = !isLiked.value
    videoInfo.value.likes += isLiked.value ? 1 : -1
    ElMessage.success(isLiked.value ? '点赞成功' : '取消点赞')
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

// 关注
const handleFollow = async () => {
  if (!currentUser.value) {
    ElMessage.warning('请先登录')
    return
  }

  try {
    await followUser({
      userId: currentUser.value.userId.toString(),
      followedId: authorInfo.value.userId.toString(),
      action: isFollowed.value ? 0 : 1
    })
    isFollowed.value = !isFollowed.value
    ElMessage.success(isFollowed.value ? '关注成功' : '取消关注')
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

// 收藏到文件夹
const collectToFolder = async (folderId) => {
  try {
    await favoriteContent({
      userId: currentUser.value.userId.toString(),
      contentId: videoInfo.value.id.toString(),
      type: 'video',
      action: 1,
      folderId: folderId.toString()
    })
    videoInfo.value.totalCollections++
    showCollectionDialog.value = false
    ElMessage.success('收藏成功')
  } catch (error) {
    ElMessage.error('收藏失败')
  }
}

// 发表评论
const submitComment = () => {
  if (!commentText.value.trim()) {
    ElMessage.warning('请输入评论内容')
    return
  }

  ElMessage.success('评论发表成功')
  commentText.value = ''
}

// 显示回复输入框
const showReplyInput = (comment) => {
  comment.showReplyInput = !comment.showReplyInput
}

// 提交回复
const submitReply = (comment) => {
  if (!comment.replyText?.trim()) return
  ElMessage.success('回复成功')
  comment.replyText = ''
  comment.showReplyInput = false
}

// 评论点赞
const handleCommentLike = (comment) => {
  comment.likeCount++
  ElMessage.success('点赞成功')
}

// 加载更多评论
const loadMoreComments = () => {
  ElMessage.info('加载更多评论')
}

// 跳转到其他视频
const goToVideo = (id) => {
  router.push(`/video/${id}`)
}

onMounted(async () => {
  const videoId = route.params.id
  // 这里应该调用API获取视频详情
  // 暂时使用模拟数据
  videoInfo.value = {
    id: videoId,
    title: '精彩短视频标题',
    description: '这是一个精彩的短视频描述...',
    filePath: 'https://example.com/video.mp4',
    thumbnailPath: 'https://via.placeholder.com/800x450',
    views: 12345,
    likes: 888,
    totalCollections: 123,
    comments: 56,
    uploadTime: new Date()
  }

  if (currentUser.value) {
    const res = await getCollectionFolders(currentUser.value.userId)
    if (res.code === '0') {
      collectionFolders.value = res.result || []
    }
  }
})
</script>

<style scoped>
.video-detail-container {
  max-width: 1400px;
  margin: 0 auto;
  padding: 20px;
}

.video-player-wrapper {
  background: #000;
  border-radius: 8px;
  overflow: hidden;
}

.video-player {
  width: 100%;
  height: auto;
  max-height: 600px;
}

.video-info-card {
  background: #fff;
  padding: 20px;
  margin-top: 20px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
}

.video-title {
  font-size: 24px;
  font-weight: 600;
  margin: 0 0 10px 0;
}

.video-stats {
  display: flex;
  gap: 20px;
  color: #999;
  font-size: 14px;
  margin-bottom: 15px;
}

.video-stats span {
  display: flex;
  align-items: center;
  gap: 5px;
}

.video-actions {
  display: flex;
  gap: 10px;
  margin-bottom: 20px;
}

.author-info {
  display: flex;
  align-items: center;
  gap: 15px;
  margin: 20px 0;
}

.author-detail {
  flex: 1;
}

.author-name {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 5px;
}

.author-bio {
  font-size: 14px;
  color: #666;
}

.video-description {
  margin-top: 20px;
}

.video-tags {
  display: flex;
  gap: 10px;
  margin-top: 10px;
}

.comment-section {
  background: #fff;
  padding: 20px;
  margin-top: 20px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
}

.comment-input {
  display: flex;
  gap: 15px;
  margin: 20px 0;
  align-items: flex-start;
}

.comment-input .el-textarea {
  flex: 1;
}

.comment-list {
  margin-top: 20px;
}

.comment-item {
  display: flex;
  gap: 15px;
  padding: 15px 0;
  border-bottom: 1px solid #f0f0f0;
}

.comment-content {
  flex: 1;
}

.comment-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
}

.comment-username {
  font-weight: 600;
  color: #333;
}

.comment-location {
  font-size: 12px;
  color: #999;
}

.comment-text {
  margin: 8px 0;
  line-height: 1.6;
}

.comment-actions {
  display: flex;
  gap: 15px;
  align-items: center;
  font-size: 13px;
  color: #999;
}

.reply-list {
  margin-top: 10px;
  padding-left: 20px;
  border-left: 2px solid #f0f0f0;
}

.reply-item {
  display: flex;
  gap: 10px;
  padding: 10px 0;
}

.reply-content {
  flex: 1;
}

.reply-username {
  font-weight: 600;
  color: #409eff;
  margin-right: 5px;
}

.reply-to {
  color: #999;
  margin-right: 5px;
}

.reply-input {
  margin-top: 10px;
}

.load-more {
  text-align: center;
  margin-top: 20px;
}

.recommend-section {
  background: #fff;
  padding: 20px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
}

.recommend-list {
  margin-top: 15px;
}

.recommend-item {
  display: flex;
  gap: 10px;
  padding: 10px;
  cursor: pointer;
  border-radius: 4px;
  transition: background 0.3s;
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

.recommend-info h4 {
  font-size: 14px;
  margin: 0 0 5px 0;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.recommend-info p {
  font-size: 12px;
  color: #666;
  margin: 0 0 5px 0;
}

.recommend-info span {
  font-size: 12px;
  color: #999;
}

.collection-folders {
  max-height: 400px;
  overflow-y: auto;
}

.folder-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 15px;
  cursor: pointer;
  border-radius: 4px;
  transition: background 0.3s;
}

.folder-item:hover {
  background: #f5f5f5;
}

.folder-count {
  margin-left: auto;
  color: #999;
}
</style>

