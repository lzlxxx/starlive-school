# 视频上传完整指南

##  上传流程图

```
用户选择视频
    ↓
前端：计算文件 MD5
    ↓
前端：计算 chunkCount = Math.ceil(fileSize / 5MB)
    ↓
前端：调用 /files/init (传 md5, chunkCount)
    ↓
后端：检查 Redis（秒传/断点续传）
    ↓
后端：根据 chunkCount 生成预签名 URL
    ↓
前端：上传完整文件到 urls[0]
    ↓
MinIO：自动处理分片存储
    ↓
前端：调用 /files/merge/{md5}
    ↓
后端：调用 MinIO 合并 API
    ↓
后端：保存到 MySQL
    ↓
完成
```

##  职责划分

### 前端负责
1. ✅ 计算文件 MD5
2. ✅ 计算 chunkCount（告诉后端需要几片）
3. ✅ 上传**完整文件**到 MinIO
4. ✅ 通知后端合并
5. ✅ 显示上传进度

### 后端负责
1. ✅ 根据 chunkCount 生成对应数量的预签名 URL
2. ✅ Redis 缓存（秒传/断点续传）
3. ✅ 调用 MinIO API 合并分片
4. ✅ 存储文件信息到数据库

### MinIO 负责
1. ✅ 接收文件上传
2. ✅ 自动分片存储
3. ✅ 提供合并 API

---

##  后端接口说明

### 1. 初始化上传 `/files/init` (POST)

**请求参数 (FileUploadInfo):**
```json
{
  "md5": "文件MD5值",
  "userId": 123,
  "fileName": "video.mp4",
  "size": 10485760,
  "chunkSize": 5242880,
  "chunkCount": 2,
  "contentType": "video/mp4"
}
```

**后端处理逻辑:**
```java
// 1. 检查 Redis 缓存，判断是否已上传（秒传）
// 2. 根据文件大小判断是否需要分片
if (chunkCount == 1) {
    // 单文件：生成一个预签名URL
    return UrlVo(uploadId, [url])
} else {
    // 分片：生成多个预签名URL（每个分片一个）
    return UrlVo(uploadId, [url1, url2, ...])
}
// 3. 将文件信息存入 Redis（12小时）
```

**响应数据 (UrlVo):**
```json
{
  "code": "0",
  "result": {
    "uploadId": "xxx-upload-id",
    "urls": [
      "https://minio.example.com/bucket/file?uploadId=xxx&partNumber=1"
    ]
  }
}
```

### 2. 合并分片 `/files/merge/{md5}` (POST)

**请求参数:**
- 路径参数: `md5` - 文件的 MD5 值

**后端处理逻辑:**
```java
// 1. 从 Redis 获取文件信息
// 2. 如果是单文件，直接保存到数据库
// 3. 如果是分片，调用 MinIO API 合并分片
// 4. 删除 Redis 缓存
// 5. 保存文件信息到数据库
```

**响应数据:**
```json
{
  "code": "0",
  "message": "文件合并成功！"
}
```

---

##  前端实现（极简版）

### 核心代码

```javascript
export class VideoUploader {
  async start(initUploadFn, mergeUploadFn, userId) {
    // 1. 计算 MD5
    await this.calculateMD5()

    // 2. 初始化上传
    const { urls } = await initUploadFn({
      md5: this.md5,
      userId,
      fileName: this.file.name,
      size: this.file.size,
      chunkCount: Math.ceil(this.file.size / (5 * 1024 * 1024)),
      chunkSize: 5 * 1024 * 1024
    })

    // 3. 上传完整文件
    await axios.put(urls[0], this.file)

    // 4. 合并
    await mergeUploadFn(this.md5)
  }
}
```

### 使用示例

```javascript
const uploader = new VideoUploader(file, {
  onProgress: (progress) => {
    console.log(`${progress}%`)
  }
})

await uploader.start(
  async (fileInfo) => {
    const res = await initVideoUpload(fileInfo)
    return res.result
  },
  async (md5) => {
    const res = await mergeVideoParts(md5)
    return res.result
  },
  userId
)
```

### 关键点

1. **前端不切分文件** - 只上传完整文件
2. **chunkCount 只是数字** - 告诉后端需要几片
3. **上传到 urls[0]** - 只用第一个 URL
4. **MinIO 自动分片** - 不需要前端处理

---

##  核心流程详解

### 1. 前端计算 chunkCount

```javascript
// 文件大小 15MB
const fileSize = 15 * 1024 * 1024

// 每片 5MB
const chunkSize = 5 * 1024 * 1024

// 需要 3 片
const chunkCount = Math.ceil(fileSize / chunkSize) // = 3
```

### 2. 后端根据 chunkCount 生成 URL

```java
if (chunkCount == 1) {
    // 小文件：1 个 URL
    return new UrlVo(uploadId, ["http://minio/upload"])
} else {
    // 大文件：3 个 URL
    return new UrlVo(uploadId, [
        "http://minio/upload?uploadId=xxx&partNumber=1",
        "http://minio/upload?uploadId=xxx&partNumber=2",
        "http://minio/upload?uploadId=xxx&partNumber=3"
    ])
}
```

### 3. 前端上传完整文件

```javascript
// 前端只用第一个 URL
await axios.put(urls[0], file)

// 上传的是完整文件，不是分片！
// MinIO 看到 URL 带 uploadId 和 partNumber，自动分片存储
```

### 4. 后端合并分片

```java
// 获取 MinIO 中的所有分片
List<Part> parts = getParts(fileName, uploadId)

// 调用 MinIO API 合并
minioAsyncClient.mergeMultipartUpload(bucket, fileName, uploadId, parts)
```

---

##  关键理解

### ❌ 错误理解
- 前端切分文件 → **错！前端不切分**
- 前端逐个上传分片 → **错！前端上传完整文件**
- chunkCount 是已分好的片数 → **错！只是告诉后端需要几片**

### ✅ 正确理解
- 前端只上传完整文件
- chunkCount 只是个数字
- MinIO 自动处理分片
- 后端调用 MinIO API 合并

---

##  完整上传流程示例

### 在 Upload.vue 中使用

```vue
<template>
  <el-upload
    drag
    :auto-upload="false"
    :on-change="handleVideoChange"
    accept="video/*"
  >
    <el-icon><upload-filled /></el-icon>
    <div>将视频拖到此处，或点击上传</div>
  </el-upload>

  <el-progress
    v-if="uploadProgress > 0"
    :percentage="uploadProgress"
    :status="uploadProgress === 100 ? 'success' : ''"
  >
    <template #default="{ percentage }">
      <span v-if="percentage < 30">计算MD5: {{ percentage }}%</span>
      <span v-else-if="percentage < 90">上传中: {{ percentage }}%</span>
      <span v-else>合并中: {{ percentage }}%</span>
    </template>
  </el-progress>

  <el-button @click="handleUpload">开始上传</el-button>
</template>

<script setup>
import { ref } from 'vue'
import { VideoUploader } from '@/utils/videoUpload'
import { initVideoUpload, mergeVideoParts } from '@/api/video'

const videoFile = ref(null)
const uploadProgress = ref(0)

const handleVideoChange = (file) => {
  videoFile.value = file.raw
}

const handleUpload = async () => {
  const userInfo = JSON.parse(localStorage.getItem('userInfo'))

  const uploader = new VideoUploader(videoFile.value, {
    onProgress: (progress) => {
      uploadProgress.value = progress
    },
    onSuccess: () => {
      ElMessage.success('上传成功！')
    },
    onError: (error) => {
      ElMessage.error('上传失败：' + error.message)
    }
  })

  await uploader.start(
    async (fileInfo) => {
      const res = await initVideoUpload(fileInfo)
      return res.result
    },
    async (md5) => {
      const res = await mergeVideoParts(md5)
      return res.result
    },
    userInfo.userId
  )
}
</script>
```

---

##  常见问题

### 1. 为什么要计算 MD5？

- **秒传**: Redis 中有 MD5 记录 → 直接返回
- **去重**: 避免重复上传相同文件
- **断点续传**: Redis 保存上传进度

### 2. chunkCount 是什么？

```javascript
// 只是告诉后端需要几片
chunkCount = Math.ceil(fileSize / 5MB)

// 15MB 文件 → chunkCount = 3
// 3MB 文件 → chunkCount = 1
```

### 3. 前端上传什么？

**上传完整文件！**
```javascript
// 不是这样（错误）
for (let chunk of chunks) {
  await upload(chunk)
}

// 是这样（正确）
await axios.put(urls[0], file)
```

### 4. 为什么只用 urls[0]？

后端返回多个 URL，但前端只用第一个：
```javascript
// 后端返回
urls: [
  "http://minio/upload?partNumber=1",
  "http://minio/upload?partNumber=2",
  "http://minio/upload?partNumber=3"
]

// 前端只用第一个
await axios.put(urls[0], file)
```

MinIO 看到 URL 带 `uploadId` 和 `partNumber`，自动分片存储。

### 5. 断点续传怎么实现？

```java
// 后端检查 Redis
FileUploadInfo cache = redis.get(md5)
if (cache != null) {
    // 返回之前的 uploadId
    // 继续之前的上传
}
```

---

##  性能优化建议

### 1. MD5 计算优化

```javascript
// 使用 Web Worker 计算 MD5，避免阻塞主线程
const worker = new Worker('md5-worker.js')
worker.postMessage({ file })
worker.onmessage = (e) => {
  const md5 = e.data.md5
}
```

### 2. 上传进度优化

```javascript
// 精确计算上传进度
onUploadProgress: (progressEvent) => {
  const loaded = progressEvent.loaded
  const total = progressEvent.total
  const progress = Math.round((loaded / total) * 60) + 30 // 30-90%
  this.onProgress(progress)
}
```

### 3. 错误重试机制

```javascript
async uploadWithRetry(url, file, maxRetries = 3) {
  for (let i = 0; i < maxRetries; i++) {
    try {
      return await axios.put(url, file)
    } catch (error) {
      if (i === maxRetries - 1) throw error
      await new Promise(resolve => setTimeout(resolve, 1000 * (i + 1)))
    }
  }
}
```

---

##  测试建议

1. **小文件测试** (< 5MB): 测试单文件上传，后端不分片
2. **中等文件** (10-50MB): 测试后端自动分片
3. **大文件** (> 100MB): 测试上传稳定性
4. **网络中断**: 测试错误处理和重试
5. **重复上传**: 测试 MD5 秒传功能

---

##  后端配置

确保 MinIO 配置正确：

```yaml
minio:
  config:
    url: http://127.0.0.1:9005
    accessKey: minioadmin
    secretKey: minioadmin
    bucketName: videoData
    expiry: 1  # 签名有效期（天）
    breakpointTime: 1  # 断点续传时间
```

---

##  总结

### ✅ 前端职责（简化）
- 计算文件 MD5
- 调用后端接口
- 上传文件到 MinIO
- 显示上传进度

### ✅ 后端职责（核心）
- 判断是否需要分片
- 生成 MinIO 预签名URL
- 处理分片合并
- 存储文件信息
- 实现秒传功能

### ✅ 优势
- **前端简单**: 不需要处理复杂的分片逻辑
- **后端可控**: 分片策略由后端决定
- **性能优秀**: 直接上传到 MinIO，不经过后端
- **支持秒传**: MD5 去重
- **断点续传**: 后端已实现

### ✅ 使用步骤
1. 用户选择视频
2. 前端计算 MD5
3. 调用 `/files/init` 获取URL
4. 上传文件到 MinIO
5. 调用 `/files/merge/{md5}` 完成

