<template>
  <div style="height: 100vh; display: flex; justify-content: center; align-items: center; background-color: #f5f7fa;">
    <el-card shadow="hover" style="width: 500px; text-align: center; padding: 40px 20px;">
      <div style="font-size: 60px; margin-bottom: 20px;">🛰️</div>
      <h1 style="margin: 0 0 10px 0; color: #303133;">LabAsset <span style="color: #409EFF;">Pro</span></h1>
      <p style="color: #909399; margin-bottom: 40px;">高校科研资产数字化管理平台</p>

      <el-button type="primary" size="large" @click="goToLogin" style="width: 100%; font-size: 16px; height: 50px;">
        🚀 进入控制台 (Console)
      </el-button>
    </el-card>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'

const router = useRouter()

const goToLogin = () => {
  router.push('/login')
}
</script>