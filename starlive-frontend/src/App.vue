<template>
  <div id="app">
    <el-container>
      <!-- 顶部导航栏 -->
      <el-header class="header">
        <div class="logo">
          <el-icon :size="30"><VideoCamera /></el-icon>
          <span class="logo-text">StarLive</span>
        </div>
        <el-menu
          :default-active="activeMenu"
          mode="horizontal"
          :ellipsis="false"
          @select="handleMenuSelect"
        >
          <el-menu-item index="/">
            <el-icon><VideoPlay /></el-icon>
            <span>首页</span>
          </el-menu-item>
          <el-menu-item index="/notice">
            <el-badge :value="unreadNoticeCount" :hidden="!unreadNoticeCount" class="notice-badge">
              <el-icon><Bell /></el-icon>
            </el-badge>
            <span>通知</span>
          </el-menu-item>
          <el-menu-item index="/events">
            <el-icon><Calendar /></el-icon>
            <span>活动</span>
          </el-menu-item>
          <el-menu-item index="/upload">
            <el-icon><Upload /></el-icon>
            <span>上传</span>
          </el-menu-item>
        </el-menu>
        <div class="user-info">
          <el-button v-if="!userInfo" type="primary" @click="showLoginDialog = true">登录</el-button>
          <el-dropdown v-else @command="handleUserCommand">
            <span class="user-avatar">
              <el-avatar :src="userInfo.avatarUrl || '/default-avatar.png'" />
              <span class="username">{{ userInfo.userName }}</span>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <!-- 主内容区 -->
      <el-main class="main-content">
        <router-view />
      </el-main>
    </el-container>

    <!-- 登录对话框 -->
    <el-dialog v-model="showLoginDialog" title="手机号+密码" width="400px">
      <el-form :model="loginForm" label-width="80px">
        <el-form-item label="手机号">
          <el-input v-model="loginForm.phone" placeholder="请输入手机号" maxlength="11" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="loginForm.password" placeholder="请输入密码" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showLoginDialog = false">取消</el-button>
        <el-button @click="handleRegister" :loading="registerLoading">注册</el-button>
        <el-button type="primary" @click="handleLogin" :loading="loginLoading">登录</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getUserInfo, loginByPhonePassword, registerByPhonePassword } from './api/user'
import { getUnreadNoticeCount } from './api/notice'

const router = useRouter()
const route = useRoute()

const activeMenu = computed(() => route.path)
const showLoginDialog = ref(false)
const loginLoading = ref(false)
const registerLoading = ref(false)
const userInfo = ref(null)
const unreadNoticeCount = ref(0)
const noticePollTimer = ref(null)
const loginForm = ref({
  phone: '',
  password: ''
})

const refreshUnreadNoticeCount = async () => {
  const saved = localStorage.getItem('userInfo')
  if (!saved) {
    unreadNoticeCount.value = 0
    return
  }
  try {
    const res = await getUnreadNoticeCount()
    unreadNoticeCount.value = res.result || 0
  } catch (e) {
    // ignore
  }
}

const startNoticePolling = () => {
  if (noticePollTimer.value) {
    return
  }
  refreshUnreadNoticeCount()
  noticePollTimer.value = window.setInterval(() => {
    refreshUnreadNoticeCount()
  }, 10000)
}

const stopNoticePolling = () => {
  if (noticePollTimer.value) {
    window.clearInterval(noticePollTimer.value)
    noticePollTimer.value = null
  }
  unreadNoticeCount.value = 0
}

// 菜单选择
const handleMenuSelect = (index) => {
  router.push(index)
}

// 用户操作
const handleUserCommand = (command) => {
  if (command === 'profile') {
    router.push('/profile')
  } else if (command === 'logout') {
    localStorage.removeItem('userInfo')
    userInfo.value = null
    stopNoticePolling()
    ElMessage.success('已退出登录')
    router.push('/')
  }
}

// 登录
const handleLogin = async () => {
  if (!/^1[3-9]\d{9}$/.test(loginForm.value.phone)) {
    ElMessage.error('请输入正确的手机号')
    return
  }
  if (!loginForm.value.password) {
    ElMessage.error('请输入密码')
    return
  }
  
  loginLoading.value = true
  try {
    const res = await loginByPhonePassword(loginForm.value.phone, loginForm.value.password)
    const saved = { ...res.result, phone: loginForm.value.phone }
    userInfo.value = saved
    localStorage.setItem('userInfo', JSON.stringify(saved))
    startNoticePolling()
    ElMessage.success('登录成功')
    showLoginDialog.value = false
  } catch (error) {
    ElMessage.error('登录失败')
  } finally {
    loginLoading.value = false
  }
}

const handleRegister = async () => {
  if (!/^1[3-9]\d{9}$/.test(loginForm.value.phone)) {
    ElMessage.error('请输入正确的手机号')
    return
  }
  if (!loginForm.value.password) {
    ElMessage.error('请输入密码')
    return
  }

  registerLoading.value = true
  try {
    const res = await registerByPhonePassword(loginForm.value.phone, loginForm.value.password)
    const saved = { ...res.result, phone: loginForm.value.phone }
    userInfo.value = saved
    localStorage.setItem('userInfo', JSON.stringify(saved))
    startNoticePolling()
    ElMessage.success('注册成功')
    showLoginDialog.value = false
  } catch (error) {
    ElMessage.error('注册失败')
  } finally {
    registerLoading.value = false
  }
}

// 初始化用户信息
onMounted(async () => {
  const savedUser = localStorage.getItem('userInfo')
  if (!savedUser) {
    return
  }

  try {
    const parsed = JSON.parse(savedUser)
    userInfo.value = parsed

    if (parsed && parsed.phone) {
      const res = await getUserInfo(parsed.phone)
      if (res.code === '0') {
        const refreshed = { ...res.result, phone: parsed.phone }
        userInfo.value = refreshed
        localStorage.setItem('userInfo', JSON.stringify(refreshed))
      }
    }
    startNoticePolling()
  } catch (e) {
    // ignore
  }
})

onBeforeUnmount(() => {
  stopNoticePolling()
})
</script>

<script>
export default {
  name: 'App'
}
</script>

<style scoped>
#app {
  height: 100vh;
  overflow: hidden;
}

.header {
  display: flex;
  align-items: center;
  background: #fff;
  border-bottom: 1px solid #e8e8e8;
  padding: 0 20px;
}

.logo {
  display: flex;
  align-items: center;
  margin-right: 50px;
  cursor: pointer;
}

.logo-text {
  font-size: 24px;
  font-weight: bold;
  margin-left: 10px;
  background: linear-gradient(45deg, #409eff, #67c23a);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.el-menu {
  flex: 1;
  border: none;
}

.user-info {
  margin-left: auto;
}

.user-avatar {
  display: flex;
  align-items: center;
  cursor: pointer;
}

.username {
  margin-left: 10px;
  font-size: 14px;
}

.notice-badge {
  margin-right: 6px;
}

.main-content {
  padding: 0;
  height: calc(100vh - 60px);
  overflow-y: auto;
}

</style>

