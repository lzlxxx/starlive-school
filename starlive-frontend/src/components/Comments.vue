<template>
  <div class="comments-section">
    <div class="comment-input">
      <el-input v-model="newComment" type="textarea" :rows="3" placeholder="发表评论..." />
      <el-button type="primary" @click="submitComment">发表</el-button>
    </div>

    <div class="comments-list">
      <div v-for="comment in comments" :key="comment.commentId" class="comment-item">
        <el-avatar :src="comment.avatarUrl" />
        <div class="comment-content">
          <div class="comment-header">
            <span class="username">{{ comment.username }}</span>
            <el-tag v-if="comment.isPinned === 1" type="warning" size="small">置顶</el-tag>
          </div>
          <p>{{ comment.comment }}</p>
          <div class="comment-actions">
            <el-button text @click="showReply(comment)">回复 ({{ comment.repliesCount }})</el-button>
            <el-button v-if="isVideoOwner" text @click="pinComment(comment)">
              {{ comment.isPinned === 1 ? '取消置顶' : '置顶' }}
            </el-button>
            <el-button v-if="canDelete(comment)" text type="danger" @click="deleteComment(comment)">删除</el-button>
          </div>

          <div v-if="comment.showReplies" class="replies-section">
            <div v-for="reply in comment.replies" :key="reply.commentId" class="reply-item">
              <el-avatar :src="reply.avatarUrl" :size="32" />
              <div><span class="username">{{ reply.username }}</span><p>{{ reply.comment }}</p></div>
            </div>
            <div class="reply-input">
              <el-input v-model="replyText[comment.commentId]" placeholder="回复..." size="small" />
              <el-button size="small" @click="submitReply(comment)">回复</el-button>
            </div>
          </div>
        </div>
      </div>
      <el-button v-if="hasMore" @click="loadMore">加载更多</el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { ElMessage } from 'element-plus'
import axios from 'axios'

const props = defineProps({
  videoId: String,
  uploaderId: Number
})

const comments = ref([])
const newComment = ref('')
const replyText = ref({})
const offset = ref(0)
const hasMore = ref(true)

const userInfo = computed(() => JSON.parse(localStorage.getItem('userInfo') || '{}'))
const isVideoOwner = computed(() => userInfo.value.userId === props.uploaderId)
const canDelete = (c) => userInfo.value.userId === parseInt(c.fromUserId) || isVideoOwner.value

const loadComments = async () => {
  try {
    const res = await axios.get(`/comments/${props.videoId}?limit=10&offset=${offset.value}`)
    if (res.data.code === '0') {
      const newComments = (res.data.result || []).map(c => ({
        ...c,
        showReplies: false,
        replies: []
      }))
      comments.value.push(...newComments)
      hasMore.value = (res.data.result || []).length === 10
    }
  } catch (error) {
    console.error('加载评论失败:', error)
    ElMessage.error('加载评论失败')
  }
}

const submitComment = async () => {
  if (!newComment.value.trim()) {
    ElMessage.warning('请输入评论内容')
    return
  }
  try {
    await axios.post('/comments/addComment', {
      id: Date.now().toString(),
      videoId: props.videoId,
      fromUserId: userInfo.value.userId.toString(),
      comment: newComment.value
    })
    newComment.value = ''
    offset.value = 0
    comments.value = []
    loadComments()
    ElMessage.success('评论成功')
  } catch (error) {
    ElMessage.error('评论失败')
  }
}

const showReply = async (comment) => {
  comment.showReplies = !comment.showReplies
  if (comment.showReplies && !comment.replies.length) {
    const res = await axios.get(`/comments/${props.videoId}/${comment.commentId}?limit=5&offset=0`)
    if (res.data.code === '0') comment.replies = res.data.result || []
  }
}

const submitReply = async (comment) => {
  const content = replyText.value[comment.commentId]
  if (!content?.trim()) {
    ElMessage.warning('请输入回复内容')
    return
  }
  try {
    await axios.post('/comments/addReply', {
      id: Date.now().toString(),
      fatherCommentId: comment.commentId,
      videoId: props.videoId,
      fromUserId: userInfo.value.userId.toString(),
      toUserId: comment.fromUserId,
      comment: content
    })
    replyText.value[comment.commentId] = ''
    comment.repliesCount++
    showReply(comment)
    ElMessage.success('回复成功')
  } catch (error) {
    ElMessage.error('回复失败')
  }
}

const pinComment = async (comment) => {
  try {
    await axios.post('/comments/pinComment', null, {
      params: { id: comment.commentId, videoId: props.videoId, userId: userInfo.value.userId.toString() }
    })
    offset.value = 0
    comments.value = []
    loadComments()
    ElMessage.success('置顶成功')
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

const deleteComment = async (comment) => {
  try {
    await axios.post('/comments/removeComment', null, {
      params: { id: comment.commentId, userId: userInfo.value.userId.toString() }
    })
    offset.value = 0
    comments.value = []
    loadComments()
    ElMessage.success('删除成功')
  } catch (error) {
    ElMessage.error('删除失败')
  }
}

const loadMore = () => {
  offset.value += 10
  loadComments()
}

onMounted(loadComments)
</script>

<style scoped>
.comments-section { padding: 20px; background: #fff; }
.comment-input { display: flex; gap: 10px; margin-bottom: 20px; }
.comment-item { display: flex; gap: 15px; padding: 15px 0; border-bottom: 1px solid #eee; }
.comment-content { flex: 1; }
.comment-header { display: flex; gap: 10px; margin-bottom: 8px; }
.username { font-weight: bold; }
.comment-actions { display: flex; gap: 10px; margin-top: 10px; }
.replies-section { margin-top: 15px; padding-left: 20px; }
.reply-item { display: flex; gap: 10px; margin-bottom: 10px; }
.reply-input { display: flex; gap: 10px; margin: 10px 0; }
</style>

