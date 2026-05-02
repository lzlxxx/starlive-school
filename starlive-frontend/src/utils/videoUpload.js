import SparkMD5 from 'spark-md5'
import axios from 'axios'

export class VideoUploader {
  constructor(file, options = {}) {
    this.file = file
    this.md5 = ''
    this.onProgress = options.onProgress || (() => {})
    this.onSuccess = options.onSuccess || (() => {})
    this.onError = options.onError || (() => {})
  }

  async calculateMD5() {
    return new Promise((resolve, reject) => {
      const spark = new SparkMD5.ArrayBuffer()
      const fileReader = new FileReader()
      const chunkSize = 5 * 1024 * 1024
      const chunks = Math.ceil(this.file.size / chunkSize)
      let currentChunk = 0

      fileReader.onload = (e) => {
        spark.append(e.target.result)
        currentChunk++
        this.onProgress(Math.round((currentChunk / chunks) * 30))

        if (currentChunk < chunks) {
          loadNext()
        } else {
          this.md5 = spark.end()
          resolve(this.md5)
        }
      }

      fileReader.onerror = () => reject(new Error('文件读取失败'))

      const loadNext = () => {
        const start = currentChunk * chunkSize
        const end = Math.min(start + chunkSize, this.file.size)
        fileReader.readAsArrayBuffer(this.file.slice(start, end))
      }

      loadNext()
    })
  }

  async start(initUploadFn, mergeUploadFn, userId) {
    try {
      // 1. 计算 MD5
      await this.calculateMD5()

      // 2. 初始化上传
      this.onProgress(30)
      const result = await initUploadFn({
        md5: this.md5,
        userId,
        fileName: this.file.name,
        size: this.file.size,
        chunkSize: 5 * 1024 * 1024,
        chunkCount: Math.ceil(this.file.size / (5 * 1024 * 1024)),
        contentType: this.file.type || 'video/mp4'
      })

      // 秒传判断
      if (result.uploadId === 'quick_upload' || !result.urls) {
        this.onProgress(100)
        this.onSuccess()
        return
      }

      // 3. 上传完整文件
      await axios.put(result.urls[0], this.file, {
        headers: { 'Content-Type': this.file.type || 'video/mp4' },
        onUploadProgress: (e) => {
          this.onProgress(Math.round((e.loaded / e.total) * 60) + 30)
        }
      })

      // 4. 合并
      this.onProgress(90)
      await mergeUploadFn(this.md5)

      this.onProgress(100)
      this.onSuccess()
    } catch (error) {
      this.onError(error)
      throw error
    }
  }
}

