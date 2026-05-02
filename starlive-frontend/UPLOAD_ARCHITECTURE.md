# 视频上传架构说明

##  架构设计原则

### ✅ 正确的职责划分

```
┌─────────────┐         ┌─────────────┐         ┌─────────────┐
│   前端      │         │   后端      │         │   MinIO     │
│  (Vue 3)    │         │  (Spring)   │         │  (存储)     │
└─────────────┘         └─────────────┘         └─────────────┘
      │                       │                       │
      │ 1. 计算 MD5           │                       │
      │─────────────────────>│                       │
      │                       │ 2. 判断是否分片       │
      │                       │    生成预签名URL      │
      │<─────────────────────│                       │
      │                       │                       │
      │ 3. 上传文件           │                       │
      │───────────────────────────────────────────>│
      │                       │                       │
      │ 4. 通知合并           │                       │
      │─────────────────────>│                       │
      │                       │ 5. 合并分片           │
      │                       │───────────────────>│
      │                       │ 6. 保存到数据库       │
      │<─────────────────────│                       │
```

---

##  前端职责（简化）

### 1. 计算文件 MD5
```javascript
// 用于秒传和去重
const md5 = await calculateMD5(file)
```

### 2. 调用后端初始化
```javascript
const { uploadId, urls } = await initVideoUpload({
  md5,
  userId,
  fileName,
  size,
  chunkSize: 5 * 1024 * 1024,
  chunkCount: Math.ceil(size / (5 * 1024 * 1024))
})
```

### 3. 上传文件到 MinIO
```javascript
// 使用预签名URL直接上传
await axios.put(urls[0], file, {
  headers: { 'Content-Type': 'video/mp4' }
})
```

### 4. 通知后端合并
```javascript
await mergeVideoParts(md5)
```

---

##  后端职责（核心）

### 1. 判断是否需要分片
```java
// FilesServiceImp.java
if (fileUploadInfo.getChunkCount() == 1) {
    // 小文件：单文件上传
    urlVo = minioUtil.getUploadObjectUrl(contentType, minioFile);
} else {
    // 大文件：分片上传
    urlVo = minioUtil.initMultiPartUpload(fileUploadInfo, minioFile);
}
```

### 2. 生成预签名URL
```java
// MinioUtil.java
public UrlVo initMultiPartUpload(FileUploadInfo fileUploadInfo, String minioFileName) {
    // 初始化分片上传
    String uploadId = minioAsyncClient.initMultiPartUpload(...);
    
    // 为每个分片生成预签名URL
    List<String> partList = new ArrayList<>();
    for (int i = 1; i <= chunkCount; i++) {
        reqParams.put("partNumber", String.valueOf(i));
        String uploadUrl = minioAsyncClient.getPresignedObjectUrl(...);
        partList.add(uploadUrl);
    }
    
    return new UrlVo(uploadId, partList);
}
```

### 3. 合并分片
```java
// MinioUtil.java
public boolean mergeFile(String fileName, String uploadId) {
    // 获取所有已上传的分片
    List<Part> partsList = getParts(fileName, uploadId);
    
    // 构建 Part 数组
    Part[] parts = new Part[partsList.size()];
    for (Part part : partsList) {
        parts[partNumber - 1] = new Part(partNumber, part.etag());
    }
    
    // 调用 MinIO API 合并
    minioAsyncClient.mergeMultipartUpload(bucket, null, fileName, uploadId, parts, null, null);
    return true;
}
```

### 4. 保存文件信息
```java
// FilesServiceImp.java
Files files = new Files();
BeanUtils.copyProperties(fileUploadInfoCache, files);
files.setUrl(minioUrl);
files.setBucket(minioConfigInfo.getBucket());
fileUploadMapper.insertFile(files);
```

---

##  为什么这样设计？

### ✅ 优点

1. **前端简单**
   - 不需要处理复杂的分片逻辑
   - 代码量少，易于维护
   - 只需关注用户交互

2. **后端可控**
   - 分片策略由后端决定
   - 可以根据文件大小动态调整
   - 便于统一管理和优化

3. **性能优秀**
   - 文件直接上传到 MinIO
   - 不经过后端服务器
   - 减轻后端压力

4. **功能完善**
   - 支持秒传（MD5去重）
   - 支持断点续传
   - 支持大文件上传

### ❌ 如果前端处理分片的缺点

1. **前端复杂**
   - 需要实现切分逻辑
   - 需要管理分片状态
   - 代码量大，难以维护

2. **不可控**
   - 分片策略固定
   - 难以动态调整
   - 不同客户端可能不一致

3. **性能问题**
   - 大文件切分耗时
   - 占用浏览器内存
   - 可能导致页面卡顿

---

##  实际上传流程

### 小文件（< 5MB）
```
1. 前端计算 MD5
2. 后端判断：不需要分片
3. 后端生成 1 个预签名URL
4. 前端上传完整文件
5. 后端直接保存到数据库
```

### 大文件（> 5MB）
```
1. 前端计算 MD5
2. 后端判断：需要分片（假设 10MB，分2片）
3. 后端生成 2 个预签名URL
4. 前端上传完整文件到第一个URL
5. MinIO 自动处理分片
6. 后端合并分片
7. 后端保存到数据库
```

---

##  代码对比

### ❌ 错误方式（前端分片）
```javascript
// 前端需要做的事情太多
const chunks = sliceFile(file, 5MB)  // 切分文件
for (let chunk of chunks) {
  await uploadChunk(chunk)  // 逐个上传
}
await mergeChunks()  // 通知合并
```

### ✅ 正确方式（后端分片）
```javascript
// 前端只需要三步
const md5 = await calculateMD5(file)
const { urls } = await initUpload({ md5, ... })
await axios.put(urls[0], file)
await mergeFile(md5)
```

---

##  总结

### 前端（简单）
- ✅ 计算 MD5
- ✅ 调用接口
- ✅ 上传文件
- ✅ 显示进度

### 后端（核心）
- ✅ 判断分片
- ✅ 生成URL
- ✅ 合并分片
- ✅ 存储信息

### 结果
- ✅ 前端代码简洁
- ✅ 后端逻辑清晰
- ✅ 性能优秀
- ✅ 易于维护

---

##  参考文档

- `VIDEO_UPLOAD_GUIDE.md` - 详细使用指南
- `src/utils/videoUpload.js` - 前端实现
- `starlive-video/.../FilesServiceImp.java` - 后端实现
- `starlive-video/.../MinioUtil.java` - MinIO 工具类

