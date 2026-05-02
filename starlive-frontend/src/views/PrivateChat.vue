<template>
  <div class="chat-container">
    <div class="chat-header">
      <el-button @click="goBack">返回</el-button>
      <div class="chat-title">与 {{ targetUserName || targetUserId }} 的私信</div>
      <div class="chat-status">{{ wsConnected ? '已连接' : '未连接' }}</div>
    </div>

    <div class="chat-messages" ref="messageBoxRef">
      <div v-for="m in messages" :key="m.localId" class="chat-message" :class="m.isMine ? 'mine' : 'theirs'">
        <div class="bubble">{{ m.content }}</div>
        <div class="meta">{{ m.time }}</div>
      </div>
    </div>

    <div class="chat-input">
      <el-input v-model="draft" placeholder="输入消息..." @keyup.enter="send" />
      <el-button type="primary" :disabled="!draft.trim()" @click="send">发送</el-button>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getUserByUserId } from '../api/user'

const route = useRoute()
const router = useRouter()

const currentUser = computed(() => JSON.parse(localStorage.getItem('userInfo') || '{}'))
const targetUserId = computed(() => String(route.params.targetId || ''))

const targetUserName = ref('')

const ws = ref(null)
const wsConnected = ref(false)
const wsTargetId = ref('')
const heartbeatTimer = ref(null)
const messageIdSet = ref(new Set())

const draft = ref('')
const messages = ref([])
const messageBoxRef = ref(null)

const pad2 = (n) => String(n).padStart(2, '0')
const formatTimestamp = (d = new Date()) => {
  const yyyy = d.getFullYear()
  const MM = pad2(d.getMonth() + 1)
  const dd = pad2(d.getDate())
  const HH = pad2(d.getHours())
  const mm = pad2(d.getMinutes())
  const ss = pad2(d.getSeconds())
  return `${yyyy}-${MM}-${dd} ${HH}:${mm}:${ss}`
}

const goBack = () => {
  router.back()
}

const scrollToBottom = async () => {
  await nextTick()
  if (messageBoxRef.value) {
    messageBoxRef.value.scrollTop = messageBoxRef.value.scrollHeight
  }
}

const connect = () => {
  if (!currentUser.value.userId) {
    ElMessage.warning('请先登录')
    return
  }
  if (!targetUserId.value) {
    ElMessage.error('targetId 无效')
    return
  }

  if (wsConnected.value && ws.value && wsTargetId.value === targetUserId.value) {
    return
  }

  disconnect()

  const protocol = window.location.protocol === 'https:' ? 'wss' : 'ws'
  const envWsUrl = import.meta?.env?.VITE_WS_URL
  const url = envWsUrl && String(envWsUrl).trim()
    ? String(envWsUrl).trim()
    : `${protocol}://${window.location.host}/ws`
  ws.value = new WebSocket(url)
  wsTargetId.value = targetUserId.value

  ws.value.onopen = () => {
    wsConnected.value = true

    if (heartbeatTimer.value) {
      clearInterval(heartbeatTimer.value)
      heartbeatTimer.value = null
    }
    heartbeatTimer.value = setInterval(() => {
      if (!ws.value || ws.value.readyState !== WebSocket.OPEN) return
      ws.value.send(JSON.stringify({
        type: 'HEARTBEAT',
        fromUserId: String(currentUser.value.userId),
        timestamp: formatTimestamp()
      }))
    }, 15000)

    const connectMsg = {
      type: 'CONNECT',
      fromUserId: String(currentUser.value.userId),
      fromUserName: String(currentUser.value.username || ''),
      timestamp: formatTimestamp()
    }
    ws.value.send(JSON.stringify(connectMsg))

    // 刷新/重新进入页面后拉取历史消息（最近30天）
    const now = new Date()
    const start = new Date(now.getTime() - 30 * 24 * 60 * 60 * 1000)
    const startOfRange = new Date(start.getFullYear(), start.getMonth(), start.getDate(), 0, 0, 0)
    const syncMsg = {
      type: 'SYNC_MESSAGE',
      fromUserId: String(currentUser.value.userId),
      toUserId: String(targetUserId.value),
      syncStartTime: formatTimestamp(startOfRange),
      syncEndTime: formatTimestamp(now),
      page: 0
    }
    ws.value.send(JSON.stringify(syncMsg))
  }

  ws.value.onmessage = async (evt) => {
    try {
      const msg = JSON.parse(evt.data)
      if (msg.type === 'PRIVATE_CHAT') {
        const fromId = String(msg.fromUserId || '')
        const toId = String(msg.toUserId || '')
        const me = String(currentUser.value.userId || '')
        const target = String(targetUserId.value || '')
        const inThisChat = (fromId === me && toId === target) || (fromId === target && toId === me)
        if (!inThisChat) return

        if (msg.messageId) {
          if (messageIdSet.value.has(msg.messageId)) return
          messageIdSet.value.add(msg.messageId)
        }

        const isMine = String(msg.fromUserId) === String(currentUser.value.userId)
        messages.value.push({
          localId: msg.messageId || `${Date.now()}_${Math.random()}`,
          isMine,
          content: msg.content || '',
          time: msg.timestamp || new Date().toLocaleString(),
          fromUserId: msg.fromUserId,
          toUserId: msg.toUserId
        })
        await scrollToBottom()
      } else if (msg.type === 'HEARTBEAT') {
        return
      } else if (msg.type === 'SYSTEM') {
        if (msg.content) {
          ElMessage.warning(msg.content)
        }
      }
    } catch (e) {
      console.error('ws message parse error:', e)
    }
  }

  ws.value.onerror = (e) => {
    console.error('ws error:', e)
    wsConnected.value = false
  }

  ws.value.onclose = () => {
    wsConnected.value = false
  }
}

const disconnect = () => {
  if (heartbeatTimer.value) {
    clearInterval(heartbeatTimer.value)
    heartbeatTimer.value = null
  }
  if (ws.value) {
    try {
      ws.value.close()
    } catch (e) {
      // ignore
    }
    ws.value = null
  }
  wsTargetId.value = ''
  wsConnected.value = false
}

const send = async () => {
  if (!currentUser.value.userId) {
    ElMessage.warning('请先登录')
    return
  }
  if (!ws.value || ws.value.readyState !== WebSocket.OPEN) {
    ElMessage.error('WebSocket 未连接')
    return
  }

  const text = draft.value.trim()
  if (!text) return

  const msg = {
    type: 'PRIVATE_CHAT',
    fromUserId: String(currentUser.value.userId),
    fromUserName: String(currentUser.value.username || ''),
    toUserId: String(targetUserId.value),
    content: text,
    timestamp: formatTimestamp()
  }

  ws.value.send(JSON.stringify(msg))

  messages.value.push({
    localId: `${Date.now()}_${Math.random()}`,
    isMine: true,
    content: text,
    time: new Date().toLocaleString(),
    fromUserId: String(currentUser.value.userId),
    toUserId: String(targetUserId.value)
  })

  draft.value = ''
  await scrollToBottom()
}

const loadTargetUserInfo = async () => {
  try {
    if (!targetUserId.value) return
    const res = await getUserByUserId(targetUserId.value)
    if (res.code === '0') {
      targetUserName.value = res.result?.username || ''
    }
  } catch (e) {
    console.error('load target user info error:', e)
  }
}

watch(
  () => targetUserId.value,
  async (newVal, oldVal) => {
    if (!newVal) return
    if (newVal === oldVal && wsConnected.value) return
    messages.value = []
    messageIdSet.value = new Set()
    await loadTargetUserInfo()
    connect()
  },
  { immediate: true }
)

onMounted(async () => {
  await loadTargetUserInfo()
})

onBeforeUnmount(() => {
  disconnect()
})
</script>

<style scoped>
.chat-container {
  max-width: 900px;
  margin: 0 auto;
  padding: 16px;
  display: flex;
  flex-direction: column;
  height: calc(100vh - 60px);
}

.chat-header {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  background: #fff;
  border-radius: 8px;
}

.chat-title {
  flex: 1;
  font-weight: 600;
}

.chat-status {
  font-size: 12px;
  color: #909399;
}

.chat-messages {
  flex: 1;
  margin-top: 12px;
  padding: 12px;
  overflow: auto;
  background: #fff;
  border-radius: 8px;
}

.chat-message {
  display: flex;
  flex-direction: column;
  margin: 10px 0;
  max-width: 70%;
}

.chat-message.mine {
  margin-left: auto;
  align-items: flex-end;
}

.chat-message.theirs {
  margin-right: auto;
  align-items: flex-start;
}

.bubble {
  padding: 10px 12px;
  border-radius: 10px;
  background: #f2f3f5;
  white-space: pre-wrap;
}

.chat-message.mine .bubble {
  background: #409eff;
  color: #fff;
}

.meta {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
}

.chat-input {
  display: flex;
  gap: 10px;
  margin-top: 12px;
}
</style>
