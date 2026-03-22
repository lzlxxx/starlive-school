<template>
  <div class="profile-container">
    <div class="profile-header">
      <div class="avatar-section">
        <el-avatar :src="userInfo.avatarUrl" :size="120" />
        <el-upload
          class="avatar-uploader"
          :show-file-list="false"
          :http-request="uploadAvatar"
          accept="image/jpeg,image/jpg,image/png"
        >
          <el-button size="small">更换头像</el-button>
        </el-upload>
      </div>
      
      <div class="user-info">
        <div class="username-section">
          <h2>{{ userInfo.userName }}</h2>
          <el-button text @click="showEditName = true">
            <el-icon><Edit /></el-icon>
            编辑
          </el-button>
        </div>
        <p class="user-bio">{{ userInfo.bio || '这个人很懒，什么都没留下' }}</p>
        <div class="user-stats">
          <div class="stat-item">
            <span class="stat-value">{{ workInfo.worknum || 0 }}</span>
            <span class="stat-label">作品</span>
          </div>
          <div class="stat-item">
            <span class="stat-value stat-clickable" @click="openFollowDialog('followers')">{{ followStats.followersCount || 0 }}</span>
            <span class="stat-label">粉丝</span>
          </div>
          <div class="stat-item">
            <span class="stat-value stat-clickable" @click="openFollowDialog('following')">{{ followStats.followingCount || 0 }}</span>
            <span class="stat-label">关注</span>
          </div>
        </div>
      </div>
    </div>
    
    <el-tabs v-model="activeTab">
      <el-tab-pane label="我的作品" name="works">
        <div class="works-grid">
          <div
            v-for="work in workInfo.workInfoList"
            :key="work.id"
            class="work-item"
          >
            <img :src="work.thumbnail_path || '/default-cover.jpg'" />
            <el-button
              text
              type="danger"
              size="small"
              @click.stop="deleteVideo(work.id)"
              class="delete-btn"
            >
              <el-icon><Delete /></el-icon>
              删除
            </el-button>
            <div class="work-overlay">
              <div class="play-icon" @click="playVideo(work.id)">
                <el-icon :size="40"><VideoPlay /></el-icon>
              </div>
              <div class="work-tags" v-if="work.tags">
                <el-tag size="small">{{ work.tags }}</el-tag>
              </div>
              <div class="work-stats">
                <span><el-icon><Star /></el-icon> {{ work.likes }}</span>
                <span><el-icon><Collection /></el-icon> {{ work.total_collections }}</span>
              </div>
            </div>
          </div>
        </div>
      </el-tab-pane>
      
      <el-tab-pane label="我的收藏" name="collections">
        <div class="collection-folders">
          <div
            v-for="folder in collectionFolders"
            :key="folder.collectionFolderId"
            class="folder-card"
            @click="goToCollection(folder.collectionFolderId)"
          >
            <el-icon :size="40"><Folder /></el-icon>
            <h3>{{ folder.collectionFolderName }}</h3>
            <p>{{ folder.collectionCount }} 个视频</p>
          </div>
        </div>
      </el-tab-pane>
      
      <el-tab-pane label="我的点赞" name="likes">
        <div class="likes-grid">
          <div
            v-for="video in likesList"
            :key="video.id"
            class="like-item"
            @click="playVideo(video.id)"
          >
            <img :src="video.thumbnailPath" />
            <div class="like-overlay">
              <el-icon :size="40"><VideoPlay /></el-icon>
            </div>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>
    
    <!-- 编辑用户名对话框 -->
    <el-dialog v-model="showEditName" title="修改用户名" width="400px">
      <el-input v-model="newUsername" placeholder="请输入新用户名" />
      <template #footer>
        <el-button @click="showEditName = false">取消</el-button>
        <el-button type="primary" @click="handleUpdateName">确定</el-button>
      </template>
    </el-dialog>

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
import { ref, onMounted, computed, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import axios from 'axios'
import { changeUserName, uploadAvatar as uploadUserAvatar, getUserInfo } from '../api/user'
import { getCollectionFolders } from '../api/function'
import { getUserLikes } from '../api/video'

const router = useRouter()

const userInfo = ref({})

const loadUserInfo = () => {
  const user = localStorage.getItem('userInfo')
  userInfo.value = user ? JSON.parse(user) : {}
  console.log('loadUserInfo:', userInfo.value)
}

const activeTab = ref('works')
const showEditName = ref(false)
const newUsername = ref('')
const workInfo = ref({ worknum: 0, workInfoList: [] })
const followStats = ref({ followersCount: 0, followingCount: 0 })
const followDialogVisible = ref(false)
const followDialogType = ref('followers')
const followList = ref([])
const collectionFolders = ref([])
const likesList = ref([])

const followDialogTitle = computed(() => (followDialogType.value === 'following' ? '关注列表' : '粉丝列表'))

const openFollowDialog = async (type) => {
  if (!userInfo.value.userId) {
    ElMessage.warning('请先登录')
    return
  }
  followDialogType.value = type
  followDialogVisible.value = true
  followList.value = []
  await loadFollowList()
}

const loadFollowList = async () => {
  try {
    if (!userInfo.value.userId) {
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

const goToUser = (userId) => {
  followDialogVisible.value = false
  router.push(`/user/${userId}`)
}

const loadFollowStats = async () => {
  try {
    if (!userInfo.value.userId) return
    const res = await axios.get('/api/function/getFollowStats', {
      params: { userId: userInfo.value.userId }
    })

    if (res.data.code === '0') {
      followStats.value = {
        followersCount: res.data.result?.followersCount || 0,
        followingCount: res.data.result?.followingCount || 0
      }
    }
  } catch (error) {
    console.error('加载关注数据失败:', error)
  }
}

const loadMyWorks = async () => {
  try {
    if (!userInfo.value.userId) return
    const res = await axios.get('/api/video/user/works', {
      params: { userId: userInfo.value.userId, pageNum: 1, pageSize: 200 }
    })
    if (res.data.code === '0') {
      const list = res.data.result?.list || []
      workInfo.value = {
        worknum: res.data.result?.total ?? list.length,
        workInfoList: list.map(v => ({
          id: v.id,
          thumbnail_path: v.thumbnailPath,
          likes: v.likes,
          total_collections: v.totalCollections,
          tags: v.tags
        }))
      }
    }
  } catch (error) {
    console.error('加载作品失败:', error)
  }
}

// 上传头像
const uploadAvatar = async ({ file }) => {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('userId', userInfo.value.userId)

  try {
    const res = await uploadUserAvatar(formData)
    if (res.code === '0') {
      localStorage.setItem('userInfo', JSON.stringify({ ...res.result, phone: userInfo.value.phone }))
      loadUserInfo()
      ElMessage.success('头像更换成功')
    }
  } catch (error) {
    ElMessage.error('上传失败')
  }
}

// 修改用户名
const handleUpdateName = async () => {
  if (!newUsername.value.trim()) {
    ElMessage.warning('请输入用户名')
    return
  }

  try {
    const res = await changeUserName(userInfo.value.userId, newUsername.value)
    if (res.code === '0') {
      localStorage.setItem('userInfo', JSON.stringify({ ...res.result, phone: userInfo.value.phone }))
      loadUserInfo()
      ElMessage.success('修改成功')
      showEditName.value = false
    }
  } catch (error) {
    ElMessage.error('修改失败')
  }
}

// 跳转到收藏夹
const goToCollection = (folderId) => {
  router.push(`/collection/detail?folderId=${folderId}`)
}

const playVideo = (videoId) => {
  const video = workInfo.value.workInfoList.find(v => v.id === videoId)
  if (video) {
    localStorage.setItem('currentVideo', JSON.stringify(video))
  }
  router.push(`/video/${videoId}`)
}

const deleteVideo = async (videoId) => {
  ElMessageBox.confirm(
    '确定要删除此视频吗？删除后将清空该视频的所有数据（评论、点赞、收藏等）',
    '警告',
    {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(async () => {
    try {
      const res = await axios.delete('/api/video/delete', {
        params: {
          videoId: videoId,
          userId: userInfo.value.userId
        }
      })

      if (res.data.code === '0') {
        ElMessage.success('删除成功')
        await loadMyWorks()
      } else {
        ElMessage.error(res.data.message || '删除失败')
      }
    } catch (error) {
      console.error('删除视频失败:', error)
      ElMessage.error('删除失败，请重试')
    }
  }).catch(() => {
    ElMessage.info('已取消删除')
  })
}

onMounted(async () => {
  loadUserInfo()

  if (!userInfo.value.userId) {
    ElMessage.warning('请先登录')
    return
  }

  // 从后端获取最新用户信息
  if (userInfo.value.phone) {
    const infoRes = await getUserInfo(userInfo.value.phone)
    if (infoRes.code === '0') {
      const updatedUser = { ...infoRes.result, phone: userInfo.value.phone }
      localStorage.setItem('userInfo', JSON.stringify(updatedUser))
      loadUserInfo()
    }
  }
  
  try {
    await loadMyWorks()
    await loadFollowStats()
    
    const foldersRes = await getCollectionFolders(userInfo.value.userId)
    console.log('收藏夹数据:', foldersRes)
    if (foldersRes.code === '0') {
      collectionFolders.value = foldersRes.result || []
      console.log('收藏夹列表:', collectionFolders.value)
    }
    
    const likesRes = await getUserLikes(userInfo.value.userId, 1)
    if (likesRes.code === '0') {
      likesList.value = likesRes.result || []
    }
  } catch (error) {
    console.error('加载数据失败', error)
  }
})
</script>

<style scoped>
.profile-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
}

.profile-header {
  background: #fff;
  padding: 30px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
  display: flex;
  gap: 30px;
  margin-bottom: 20px;
}

.avatar-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 15px;
}

.user-info {
  flex: 1;
}

.username-section {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

.username-section h2 {
  margin: 0;
}

.user-bio {
  color: #666;
  margin: 10px 0 20px 0;
}

.user-stats {
  display: flex;
  gap: 40px;
}

.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.stat-value {
  font-size: 24px;
  font-weight: 600;
  color: #333;
}

.stat-label {
  font-size: 14px;
  color: #999;
  margin-top: 5px;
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

.works-grid, .likes-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 15px;
}

.work-item, .like-item {
  position: relative;
  padding-top: 133%;
  overflow: hidden;
  border-radius: 8px;
  cursor: pointer;
  transition: transform 0.2s;
}

.work-item:hover, .like-item:hover {
  transform: scale(1.05);
}

.work-item img, .like-item img {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.work-overlay {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 10px;
  background: linear-gradient(transparent, rgba(0,0,0,0.7));
  color: #fff;
}

.work-tags {
  margin-bottom: 8px;
}

.work-stats {
  display: flex;
  gap: 15px;
  font-size: 14px;
}

.work-stats span {
  display: flex;
  align-items: center;
  gap: 5px;
}

.collection-folders {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 20px;
}

.folder-card {
  background: #fff;
  padding: 30px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
  text-align: center;
  cursor: pointer;
  transition: transform 0.3s;
}

.folder-card:hover {
  transform: translateY(-5px);
}

.folder-card h3 {
  margin: 15px 0 5px 0;
}

.folder-card p {
  color: #999;
  margin: 0;
}

.likes-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 20px;
}

.like-item {
  position: relative;
  cursor: pointer;
  border-radius: 8px;
  overflow: hidden;
  aspect-ratio: 16/9;
}

.like-item img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.like-overlay {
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

.like-item:hover .like-overlay {
  opacity: 1;
}

.like-overlay .el-icon {
  color: #fff;
}

.work-item {
  position: relative;
  cursor: pointer;
  border-radius: 8px;
  overflow: hidden;
  aspect-ratio: 16/9;
  background: #f5f5f5;
}

.work-item img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.work-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0, 0, 0, 0.4);
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: 10px;
  opacity: 0;
  transition: opacity 0.3s;
}

.work-item:hover .work-overlay {
  opacity: 1;
}

.play-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  flex: 1;
  color: #fff;
}

.work-tags {
  display: flex;
  gap: 5px;
}

.work-stats {
  display: flex;
  gap: 10px;
  color: #fff;
  font-size: 12px;
}

.delete-btn {
  position: absolute;
  top: 8px;
  right: 8px;
  z-index: 3;
  background: rgba(0, 0, 0, 0.35);
}
</style>

