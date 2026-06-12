<template>
  <div style="height: 100vh; display: flex; justify-content: center; align-items: center; background-color: #2d3a4b;">
    <el-card style="width: 500px; padding: 20px; border-radius: 8px;">
      <h2 style="text-align: center; margin-bottom: 30px; color: #303133;">找回账户访问权限</h2>

      <el-steps :active="step - 1" finish-status="success" align-center style="margin-bottom: 30px;">
        <el-step title="验证身份" />
        <el-step title="重置密码" />
        <el-step title="完成" />
      </el-steps>

      <div v-if="step === 1">
        <el-alert title="请输入系统预留的学号或账号" type="info" show-icon style="margin-bottom: 20px;" :closable="false" />
        <el-input v-model="username" placeholder="请输入系统账号/学号" size="large" style="margin-bottom: 20px;" prefix-icon="User" />
        <el-button type="primary" size="large" style="width: 100%;" :loading="loading" @click="sendCode">下一步验证</el-button>
      </div>

      <div v-if="step === 2">
        <el-alert :title="hint" type="success" show-icon style="margin-bottom: 20px;" :closable="false" />
        <el-input v-model="code" placeholder="6位验证码" size="large" style="margin-bottom: 15px;" prefix-icon="Key" />
        <el-input v-model="newPassword" type="password" placeholder="设置您的新密码" size="large" style="margin-bottom: 20px;" prefix-icon="Lock" show-password />
        <el-button type="primary" size="large" style="width: 100%;" :loading="loading" @click="doReset">确认重置密码</el-button>
      </div>

      <div v-if="step === 3" style="text-align: center; padding: 20px 0;">
        <el-result icon="success" title="重置成功" sub-title="您的密码已成功修改，请使用新密码重新登录" />
        <el-button type="primary" size="large" style="width: 100%; margin-top: 10px;" @click="$router.push('/login')">返回登录</el-button>
      </div>

      <div v-if="step !== 3" style="text-align: center; margin-top: 20px;">
        <el-link type="info" @click="$router.push('/login')">想起密码了？返回登录</el-link>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import request from '../utils/request'
import { ElMessage } from 'element-plus'

const step = ref(1)
const loading = ref(false)
const username = ref('')
const code = ref('')
const newPassword = ref('')
const hint = ref('')

const sendCode = async () => {
  if (!username.value) return ElMessage.warning('请输入账号')
  loading.value = true
  try {
    const res = await request.post('/user/sendResetCode', { username: username.value })
    hint.value = res.msg
    step.value = 2
  } finally {
    loading.value = false
  }
}

const doReset = async () => {
  if (!code.value || !newPassword.value) return ElMessage.warning('请填写完整信息')
  loading.value = true
  try {
    await request.post('/user/resetByEmail', {
      username: username.value,
      code: code.value,
      newPassword: newPassword.value
    })
    step.value = 3
  } finally {
    loading.value = false
  }
}
</script>