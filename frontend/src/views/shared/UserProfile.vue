<template>
  <el-card shadow="never" style="max-width: 600px; margin: 20px auto;">
    <template #header>
      <div style="font-weight: bold; font-size: 16px; color: #409EFF;">👤 个人主页与联系方式</div>
    </template>

    <el-form :model="user" label-width="auto">
      <!-- 🚀 新增：显示系统账号，加 disabled 属性使其不可修改 -->
      <el-form-item label="系统账号/工号">
        <el-input v-model="user.username" disabled placeholder="暂无账号信息" />
      </el-form-item>

      <el-form-item label="科研信用积分">
        <el-input :value="user.points || 0" disabled>
          <template #suffix>
            <span style="color: #409EFF;">💎 分</span>
          </template>
        </el-input>
      </el-form-item>

      <el-form-item label="真实姓名" required>
        <el-input v-model="user.realName" placeholder="请输入真实姓名" />
      </el-form-item>
      <el-form-item label="办公电话/手机" required>
        <el-input v-model="user.phone" placeholder="请输入联系方式" />
      </el-form-item>
      <el-form-item label="邮箱" required>
        <el-input v-model="user.email" placeholder="请输入邮箱" />
      </el-form-item>
      <el-form-item label="QQ 号码">
        <el-input v-model="user.qq" placeholder="选填" />
      </el-form-item>
      <el-form-item label="通知偏好">
        <el-select v-model="user.notifyType" style="width: 100%">
          <el-option label="邮件通知" :value="0" />
          <el-option label="短信通知" :value="1" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" style="width: 100%" @click="saveProfile">保存个人资料</el-button>
      </el-form-item>
    </el-form>
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import request from '../../utils/request'
import { ElMessage } from 'element-plus'

const user = ref({})

onMounted(() => {
  user.value = JSON.parse(localStorage.getItem('user')) || {}
  // 确保 notifyType 是数字类型，否则 select 匹配不上
  user.value.notifyType = Number(user.value.notifyType) || 0
})

const saveProfile = async () => {
  if (!user.value.realName || !user.value.phone || !user.value.email) {
    ElMessage.warning("真实姓名、电话、邮箱缺一不可！")
    return
  }
  try {
    const res = await request.post('/user/updateProfile', {
      realName: user.value.realName,
      phone: user.value.phone,
      email: user.value.email,
      qq: user.value.qq,
      notifyType: user.value.notifyType
    })
    ElMessage.success(res.msg)
    if (res.code === 200) {
      localStorage.setItem('user', JSON.stringify(user.value))
    }
  } catch (e) { console.error(e) }
}
</script>