# 视频上传功能修正完成

## ✅ 已修正

### 修改的文件
1. `src/utils/videoUpload.js` - 简化为 84 行（之前 118 行）
2. `VIDEO_UPLOAD_GUIDE.md` - 更新文档

---

## 🔑 核心逻辑

### 前端做什么
```javascript
// 1. 计算 MD5
const md5 = await calculateMD5(file)

// 2. 计算需要几片
const chunkCount = Math.ceil(file.size / (5 * 1024 * 1024))

// 3. 调用后端初始化
const { urls } = await initVideoUpload({ md5, chunkCount, ... })

// 4. 上传完整文件
await axios.put(urls[0], file)

// 5. 通知后端合并
await mergeVideoParts(md5)
```

### 后端做什么
```java
// 1. 检查 Redis（秒传/断点续传）
FileUploadInfo cache = redis.get(md5)

// 2. 根据 chunkCount 生成 URL
if (chunkCount == 1) {
    return [url1]  // 单文件
} else {
    return [url1, url2, url3]  // 分片
}

// 3. 合并分片
minioClient.mergeMultipartUpload(...)

// 4. 保存到数据库
```

### MinIO 做什么
- 接收完整文件
- 自动分片存储
- 提供合并 API

---

## ❌ 之前的错误

```javascript
// 错误：前端切分文件
sliceFile() {
  for (let i = 0; i < chunks; i++) {
    this.chunks.push(file.slice(start, end))
  }
}

// 错误：逐个上传分片
for (let chunk of chunks) {
  await uploadChunk(chunk)
}
```

## ✅ 现在的正确

```javascript
// 正确：只上传完整文件
await axios.put(urls[0], file)
```

---

## 📊 数据流

```
前端                后端                MinIO
 │                   │                   │
 ├─ 计算 MD5         │                   │
 ├─ 计算 chunkCount  │                   │
 │                   │                   │
 ├─ /files/init ────>│                   │
 │                   ├─ 检查 Redis       │
 │                   ├─ 生成 URL         │
 │<──────────────────┤                   │
 │                   │                   │
 ├─ 上传完整文件 ───────────────────────>│
 │                   │                   ├─ 自动分片
 │                   │                   │
 ├─ /files/merge ───>│                   │
 │                   ├─ 调用合并 API ───>│
 │                   │                   ├─ 合并分片
 │                   ├─ 保存数据库       │
 │<──────────────────┤                   │
```

---

## 🎯 关键点

1. **前端不切分文件** - 只上传完整文件
2. **chunkCount 只是数字** - 告诉后端需要几片
3. **只用 urls[0]** - 第一个 URL 就够了
4. **MinIO 自动分片** - 不需要前端处理
5. **后端负责合并** - 调用 MinIO API

---

## 测试

```bash
# 小文件（< 5MB）
- chunkCount = 1
- 后端生成 1 个 URL
- 前端上传完整文件
- 后端直接保存

# 大文件（> 5MB）
- chunkCount = 3
- 后端生成 3 个 URL
- 前端上传完整文件到 urls[0]
- MinIO 自动分片
- 后端调用合并
```

---

**修正完成时间：** 2025年12月8日  
**状态：** ✅ 符合后端逻辑

