<template>
  <div class="login-container">
    <el-card class="login-card">
      <h2>StarLive 登录</h2>
      
      <el-form :model="loginForm" :rules="rules" ref="loginFormRef">
        <el-form-item prop="phone">
          <el-input
            v-model="loginForm.phone"
            placeholder="请输入手机号"
            prefix-icon="Phone"
            size="large"
          />
        </el-form-item>

        <el-form-item prop="password">
          <el-input
            v-model="loginForm.password"
            placeholder="请输入密码"
            prefix-icon="Lock"
            size="large"
            show-password
          />
        </el-form-item>

        <div class="actions">
          <el-button
            type="primary"
            size="large"
            :loading="loading"
            @click="handleLogin"
            style="flex: 1"
          >
            {{ loading ? '登录中...' : '登录' }}
          </el-button>
          <el-button
            size="large"
            :loading="registerLoading"
            @click="handleRegister"
            style="flex: 1"
          >
            注册
          </el-button>
        </div>
      </el-form>
      
      <div class="tips">
        <p>使用手机号和密码登录</p>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { loginByPhonePassword, registerByPhonePassword } from '../api/user'

const router = useRouter()
const loginFormRef = ref()
const loading = ref(false)
const registerLoading = ref(false)

const loginForm = ref({
  phone: '',
  password: ''
})

const validatePhone = (rule, value, callback) => {
  const phoneReg = /^1[3-9]\d{9}$/
  if (!value) {
    callback(new Error('请输入手机号'))
  } else if (!phoneReg.test(value)) {
    callback(new Error('请输入正确的手机号'))
  } else {
    callback()
  }
}

const validatePassword = (rule, value, callback) => {
  if (!value) {
    callback(new Error('请输入密码'))
  } else if (value.length < 6) {
    callback(new Error('密码至少6位'))
  } else {
    callback()
  }
}

const rules = {
  phone: [{ validator: validatePhone, trigger: 'blur' }],
  password: [{ validator: validatePassword, trigger: 'blur' }]
}

const handleLogin = async () => {
  try {
    await loginFormRef.value.validate()
  } catch (error) {
    return
  }

  loading.value = true

  try {
    const res = await loginByPhonePassword(loginForm.value.phone, loginForm.value.password)
    const userInfo = { ...res.result, phone: loginForm.value.phone }
    localStorage.setItem('userInfo', JSON.stringify(userInfo))

    ElMessage.success('登录成功')
    router.push('/')

  } catch (error) {
    ElMessage.error(error.message || '登录失败')
  } finally {
    loading.value = false
  }
}

const handleRegister = async () => {
  try {
    await loginFormRef.value.validate()
  } catch (error) {
    return
  }

  registerLoading.value = true
  try {
    const res = await registerByPhonePassword(loginForm.value.phone, loginForm.value.password)
    const userInfo = { ...res.result, phone: loginForm.value.phone }
    localStorage.setItem('userInfo', JSON.stringify(userInfo))
    ElMessage.success('注册成功')
    router.push('/')
  } catch (error) {
    ElMessage.error(error.message || '注册失败')
  } finally {
    registerLoading.value = false
  }
}
</script>

<style scoped>
.login-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.login-card {
  width: 400px;
  padding: 20px;
}

h2 {
  text-align: center;
  margin-bottom: 30px;
  color: #333;
}

.tips {
  margin-top: 20px;
  text-align: center;
  color: #999;
  font-size: 14px;
}

.actions {
  display: flex;
  gap: 12px;
}
</style>

