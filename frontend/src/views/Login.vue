<template>
  <div style="height: 100vh; display: flex; justify-content: center; align-items: center; background-color: #2d3a4b;">
    <el-card style="width: 400px; padding: 20px; border-radius: 8px;">
      <h2 style="text-align: center; margin-bottom: 30px; color: #303133;">LabAsset Pro</h2>

      <el-form :model="form" @keyup.enter="doLogin">
        <el-form-item>
          <el-input v-model="form.username" prefix-icon="User" placeholder="系统账号 / 学号" size="large" />
        </el-form-item>
        <el-form-item>
          <el-input v-model="form.password" type="password" prefix-icon="Lock" placeholder="安全密码" size="large" show-password />
        </el-form-item>
        <el-button type="primary" size="large" style="width: 100%; margin-top: 10px;" :loading="loading" @click="doLogin">
          验证身份并登录
        </el-button>
      </el-form>

      <div style="text-align: right; margin-top: 15px;">
        <el-link type="primary" @click="$router.push('/reset')">忘记密码？</el-link>
      </div>
    </el-card>

    <el-dialog v-model="showActivate" title="🛡️ 账号首次登录激活" width="450px" :close-on-click-modal="false" :show-close="false">
      <el-alert title="为了您的账号安全，请完善真实信息并修改密码。" type="warning" show-icon style="margin-bottom: 20px;"></el-alert>
      <el-form :model="activeForm" label-width="auto">
        <el-form-item label="真实姓名"><el-input v-model="activeForm.realName" /></el-form-item>
        <el-form-item label="联系电话"><el-input v-model="activeForm.phone" /></el-form-item>
        <el-form-item label="密保邮箱"><el-input v-model="activeForm.email" /></el-form-item>
        <el-form-item label="新密码"><el-input v-model="activeForm.newPassword" type="password" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button type="primary" :loading="loading" @click="doActivate">激活并进入系统</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import request from '../utils/request'
import { ElMessage } from 'element-plus'

// JS逻辑几乎不用变，只需要把 showToast 换成 ElMessage.success 即可，其他照旧。
// (省略JS代码，直接复制你原有的逻辑即可，记得把弹窗提示改成 ElMessage)
const router = useRouter()
const loading = ref(false)
const showActivate = ref(false)
const form = reactive({ username: '', password: '' })
const activeForm = reactive({ newPassword: '', email: '', realName: '', phone: '' })

const doLogin = async () => {
  loading.value = true
  try {
    const res = await request.post('/user/login', form)
    const [user, token] = res.data
    localStorage.setItem('satoken', token)
    localStorage.setItem('user', JSON.stringify(user))

    if (!user.email || user.email.trim() === '') {
      showActivate.value = true
    } else {
      let target = '/teacher'
      if (user.role === 'ASSET_ADMIN') target = '/asset'
      if (user.role === 'SYS_ADMIN') target = '/sys'
      router.push(target)
      ElMessage.success('登录成功')
    }
  } finally { loading.value = false }
}

const doActivate = async () => {
  if (!activeForm.newPassword || !activeForm.email || !activeForm.realName) return ElMessage.warning("请填写完整")
  loading.value = true
  try {
    await request.post('/user/activate', activeForm)
    ElMessage.success("账号激活成功，请重新登录！")
    localStorage.clear()
    window.location.reload()
  } finally { loading.value = false }
}
</script>