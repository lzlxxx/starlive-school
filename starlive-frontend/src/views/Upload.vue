<template>
  <div class="upload-container">
    <el-card class="upload-card">
      <h2>上传视频</h2>
      
      <el-form :model="videoForm" label-width="100px">
        <el-form-item label="视频文件" required>
          <el-upload
            class="video-uploader"
            drag
            :auto-upload="false"
            :on-change="handleVideoChange"
            :limit="1"
            accept="video/*"
          >
            <el-icon class="el-icon--upload"><upload-filled /></el-icon>
            <div class="el-upload__text">
              将视频拖到此处，或<em>点击上传</em>
            </div>
            <template #tip>
              <div class="el-upload__tip">
                支持 MP4、AVI、MOV 格式，文件大小不超过 500MB
              </div>
            </template>
          </el-upload>
          
          <el-progress 
            v-if="uploadProgress > 0"
            :percentage="uploadProgress"
            :status="uploadProgress === 100 ? 'success' : ''"
          />
        </el-form-item>
        
        <el-form-item label="视频标题" required>
          <el-input 
            v-model="videoForm.title" 
            placeholder="请输入视频标题"
            maxlength="50"
            show-word-limit
          />
        </el-form-item>
        
        <el-form-item label="视频描述">
          <el-input 
            v-model="videoForm.description" 
            type="textarea"
            :rows="4"
            placeholder="请输入视频描述"
            maxlength="500"
            show-word-limit
          />
        </el-form-item>
        
        
        
        <el-form-item label="视频标签">
          <el-select
            v-model="videoForm.tags"
            multiple
            placeholder="选择标签（可多选）"
            style="width: 100%"
          >
            <el-option label="帅气" value="帅气" />
            <el-option label="搞笑" value="搞笑" />
            <el-option label="音乐" value="音乐" />
            <el-option label="舞蹈" value="舞蹈" />
            <el-option label="游戏" value="游戏" />
            <el-option label="美食" value="美食" />
            <el-option label="旅游" value="旅游" />
            <el-option label="运动" value="运动" />
            <el-option label="才艺" value="才艺" />
            <el-option label="萌宠" value="萌宠" />
            <el-option label="知识" value="知识" />
            <el-option label="日常" value="日常" />
            <el-option label="Vlog" value="Vlog" />
            <el-option label="教程" value="教程" />
          </el-select>
        </el-form-item>
        
        <el-form-item label="视频分类">
          <el-select v-model="videoForm.category" placeholder="请选择分类">
            <el-option label="生活" value="life" />
            <el-option label="美食" value="food" />
            <el-option label="旅游" value="travel" />
            <el-option label="音乐" value="music" />
            <el-option label="舞蹈" value="dance" />
            <el-option label="游戏" value="game" />
            <el-option label="其他" value="other" />
          </el-select>
        </el-form-item>
        
        <el-form-item label="隐私设置">
          <el-radio-group v-model="videoForm.privacy">
            <el-radio label="public">公开</el-radio>
            <el-radio label="private">私密</el-radio>
          </el-radio-group>
        </el-form-item>
        
        <el-form-item>
          <el-button type="primary" @click="handleUpload" :loading="uploading">
            {{ uploading ? '上传中...' : '发布视频' }}
          </el-button>
          <el-button @click="resetForm">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { initVideoUpload, mergeVideoParts, publishVideo } from '../api/video'
import { VideoUploader } from '../utils/videoUpload'

const router = useRouter()

const videoForm = ref({
  title: '',
  description: '',
  tags: [],
  category: '',
  privacy: 'public'
})

const videoFile = ref(null)
const uploadProgress = ref(0)
const uploading = ref(false)
const inputVisible = ref(false)
const inputValue = ref('')
const inputRef = ref(null)

// 视频文件改变
const handleVideoChange = (file) => {
  videoFile.value = file.raw
  ElMessage.success('视频已选择')
}

// 显示标签输入框
const showInput = () => {
  inputVisible.value = true
  nextTick(() => {
    inputRef.value?.focus()
  })
}

// 确认添加标签
const handleInputConfirm = () => {
  if (inputValue.value && !videoForm.value.tags.includes(inputValue.value)) {
    videoForm.value.tags.push(inputValue.value)
  }
  inputVisible.value = false
  inputValue.value = ''
}

// 删除标签
const removeTag = (tag) => {
  videoForm.value.tags = videoForm.value.tags.filter(t => t !== tag)
}

// 上传视频
const handleUpload = async () => {
  if (!videoFile.value) {
    ElMessage.warning('请选择视频文件')
    return
  }

  if (!videoForm.value.title) {
    ElMessage.warning('请输入视频标题')
    return
  }

  const userInfo = localStorage.getItem('userInfo')
  if (!userInfo) {
    ElMessage.warning('请先登录')
    return
  }
  const user = JSON.parse(userInfo)

  uploading.value = true
  uploadProgress.value = 0

  try {
    // 创建上传器实例
    const uploader = new VideoUploader(videoFile.value, {
      onProgress: (progress) => {
        uploadProgress.value = progress
      }
    })

    // 开始上传文件
    await uploader.start(
      async (fileInfo) => {
        const res = await initVideoUpload(fileInfo)
        if (res.code === '0') {
          return res.result
        }
        throw new Error(res.message || '初始化失败')
      },
      async (md5) => {
        const res = await mergeVideoParts(md5)
        if (res.code === '0') {
          return res.result
        }
        throw new Error(res.message || '合并失败')
      },
      user.userId
    )

    ElMessage.success('视频上传成功！')

    // 发布视频信息（封面已自动生成）
    uploadProgress.value = 95
    await publishVideo({
      md5: uploader.md5,
      userId: user.userId,
      title: videoForm.value.title,
      description: videoForm.value.description,
      tags: videoForm.value.tags.join(','),
      category: videoForm.value.category,
      privacy: videoForm.value.privacy
    })

    uploadProgress.value = 100
    ElMessage.success('视频发布成功！')

    // 跳转到个人中心
    setTimeout(() => {
      router.push('/profile')
    }, 1000)

  } catch (error) {
    console.error('上传失败:', error)
    ElMessage.error(error.message || '上传失败，请重试')
    uploadProgress.value = 0
  } finally {
    uploading.value = false
  }
}

// 重置表单
const resetForm = () => {
  videoForm.value = {
    title: '',
    description: '',
    tags: [],
    category: '',
    privacy: 'public'
  }
  videoFile.value = null
  uploadProgress.value = 0
}
</script>

<style scoped>
.upload-container {
  max-width: 800px;
  margin: 0 auto;
  padding: 20px;
}

.upload-card {
  padding: 20px;
}

.upload-card h2 {
  margin: 0 0 30px 0;
  text-align: center;
}

.video-uploader {
  width: 100%;
}

.cover-uploader {
  width: 200px;
  height: 112px;
  border: 1px dashed #d9d9d9;
  border-radius: 6px;
  cursor: pointer;
  overflow: hidden;
}

.cover-preview {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-uploader-icon {
  font-size: 28px;
  color: #8c939d;
  width: 200px;
  height: 112px;
  display: flex;
  align-items: center;
  justify-content: center;
}
</style>

