<template>
  <div class="create-event-container">
    <el-card>
      <h2>创建活动</h2>
      <el-form :model="form" :rules="rules" ref="formRef" label-width="100px">
        <el-form-item label="活动名称" prop="title">
          <el-input v-model="form.title" placeholder="请输入活动名称" />
        </el-form-item>

        <el-form-item label="活动描述" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="4" placeholder="请输入活动描述" />
        </el-form-item>

        <el-form-item label="活动地点" prop="location">
          <el-input v-model="form.location" placeholder="请输入活动地点" />
        </el-form-item>

        <el-form-item label="开始时间" prop="startTime">
          <el-date-picker v-model="form.startTime" type="datetime" placeholder="选择开始时间" style="width: 100%" />
        </el-form-item>

        <el-form-item label="结束时间" prop="endTime">
          <el-date-picker v-model="form.endTime" type="datetime" placeholder="选择结束时间" style="width: 100%" />
        </el-form-item>

        <el-form-item label="活动标签" prop="tags">
          <el-select v-model="selectedTags" multiple placeholder="选择活动标签" style="width: 100%">
            <el-option v-for="tag in tagOptions" :key="tag" :label="tag" :value="tag" />
          </el-select>
          <el-input v-model="customTag" placeholder="或输入自定义标签" style="margin-top: 10px">
            <template #append>
              <el-button @click="addCustomTag">添加</el-button>
            </template>
          </el-input>
          <div class="selected-tags" v-if="selectedTags.length">
            <el-tag v-for="tag in selectedTags" :key="tag" closable @close="removeTag(tag)" style="margin: 5px">
              {{ tag }}
            </el-tag>
          </div>
        </el-form-item>

        <el-form-item label="活动海报" prop="posterUrl">
          <el-upload
            class="poster-uploader"
            :show-file-list="false"
            :http-request="uploadPoster"
            accept="image/*"
          >
            <img v-if="form.posterUrl" :src="form.posterUrl" class="poster-preview" />
            <el-icon v-else class="poster-uploader-icon"><Plus /></el-icon>
          </el-upload>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="submitForm">创建活动</el-button>
          <el-button @click="resetForm">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import axios from 'axios'

const router = useRouter()
const formRef = ref()
const form = ref({
  title: '',
  description: '',
  location: '',
  startTime: '',
  endTime: '',
  posterUrl: ''
})

const selectedTags = ref([])
const customTag = ref('')

const tagOptions = [
  '音乐', '运动', '科技', '艺术', '美食',
  '旅游', '教育', '公益', '游戏', '电影',
  '读书', '摄影', '舞蹈', '户外', '聚会'
]

const rules = {
  title: [{ required: true, message: '请输入活动名称', trigger: 'blur' }],
  description: [{ required: true, message: '请输入活动描述', trigger: 'blur' }],
  location: [{ required: true, message: '请输入活动地点', trigger: 'blur' }],
  startTime: [{ required: true, message: '请选择开始时间', trigger: 'change' }],
  endTime: [{ required: true, message: '请选择结束时间', trigger: 'change' }]
}

const userInfo = computed(() => JSON.parse(localStorage.getItem('userInfo') || '{}'))

const addCustomTag = () => {
  if (customTag.value && !selectedTags.value.includes(customTag.value)) {
    selectedTags.value.push(customTag.value)
    customTag.value = ''
  }
}

const removeTag = (tag) => {
  selectedTags.value = selectedTags.value.filter(t => t !== tag)
}

const uploadPoster = async (options) => {
  const formData = new FormData()
  formData.append('file', options.file)

  try {
    const res = await axios.post('/event/upload/poster', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })

    if (res.data.code === '0') {
      form.value.posterUrl = res.data.result.posterUrl
      ElMessage.success('海报上传成功')
    } else {
      ElMessage.error('上传失败')
    }
  } catch (error) {
    console.error('上传失败:', error)
    ElMessage.error('上传失败')
  }
}

const submitForm = async () => {
  if (!userInfo.value.userId) {
    ElMessage.warning('请先登录')
    return
  }

  await formRef.value.validate(async (valid) => {
    if (valid) {
      try {
        const eventData = {
          ...form.value,
          tags: selectedTags.value.join(','),
          organizerId: userInfo.value.userId,
          organizerName: userInfo.value.userName,
          status: 'published'
        }

        console.log('提交的活动数据:', eventData)

        const res = await axios.post('/event/create', eventData)

        if (res.data.code === '0') {
          ElMessage.success('活动创建成功')
          router.push('/events')
        } else {
          ElMessage.error(res.data.message || '创建失败')
        }
      } catch (error) {
        console.error('创建失败:', error)
        ElMessage.error('创建失败: ' + (error.response?.data?.message || error.message))
      }
    }
  })
}

const resetForm = () => {
  formRef.value.resetFields()
  selectedTags.value = []
  form.value.posterUrl = ''
}
</script>

<style scoped>
.create-event-container { max-width: 800px; margin: 40px auto; padding: 20px; }
.selected-tags { margin-top: 10px; }
.poster-uploader { width: 200px; height: 200px; border: 1px dashed #d9d9d9; border-radius: 6px; cursor: pointer; overflow: hidden; }
.poster-uploader:hover { border-color: #409eff; }
.poster-uploader-icon { font-size: 28px; color: #8c939d; width: 200px; height: 200px; display: flex; align-items: center; justify-content: center; }
.poster-preview { width: 200px; height: 200px; object-fit: cover; }
</style>

