<template>
  <div>
    <el-card shadow="never" style="margin-bottom: 20px;">
      <div style="display: flex; gap: 15px; align-items: center;">
        <el-input v-model="keyword" placeholder="输入你想找的设备名称或型号..." clearable @keyup.enter="loadDeviceHall(1)" prefix-icon="Search" style="max-width: 400px;" />
        <el-button type="primary" icon="Search" @click="loadDeviceHall(1)">检索仪器</el-button>
        <el-button v-if="user.role === 'ASSET_ADMIN' || user.role === 'SYS_ADMIN'" type="success" plain @click="exportAllDevices" style="margin-left: auto;">⬇️ 导出全校资产</el-button>
      </div>
    </el-card>

    <el-row :gutter="20" v-if="deviceList.length > 0">
      <el-col :span="6" :xs="24" :sm="12" :md="8" :lg="6" v-for="d in deviceList" :key="d.id" style="margin-bottom: 20px;">
        <el-card shadow="hover" :body-style="{ padding: '15px' }" style="position: relative; overflow: hidden;">

          <div style="position: absolute; top: 10px; right: 10px; z-index: 10;">
            <el-tag :type="d.status === 'NORMAL' ? 'success' : (d.status === 'RENTING' ? 'warning' : 'info')" size="small" effect="dark">
              {{ d.statusDesc || '可共享' }}
            </el-tag>
          </div>

          <div style="display: flex; gap: 15px; margin-top: 15px;">
            <el-image :src="d.imageUrl" style="width: 80px; height: 80px; border-radius: 8px;" fit="cover">
              <template #error>
                <div style="width: 100%; height: 100%; background: #f5f7fa; display: flex; justify-content: center; align-items: center; font-size: 12px; color: #909399;">无图</div>
              </template>
            </el-image>
            <div style="flex: 1; overflow: hidden;">
              <h4 style="margin: 0 0 8px 0; font-size: 16px; white-space: nowrap; text-overflow: ellipsis; overflow: hidden;" :title="d.name">{{ d.name }}</h4>
              <div style="font-size: 12px; color: #909399; margin-bottom: 5px;">👤 {{ d.ownerName }}</div>
              <div style="font-size: 12px; color: #909399; margin-bottom: 10px;">📍 {{ d.location || '待确认' }}</div>
              <div style="font-size: 12px; color: #909399; margin-bottom: 10px; font-weight: bold; background: #fef0f0; padding: 4px; border-radius: 4px;">
                💰 起租底价: <span style="color: #F56C6C;">¥{{ d.minRent || 0 }}</span>
              </div>
              <el-button type="primary" plain size="small" style="width: 100%" @click="openDetail(d.id)">🔍 查看详情 / 预约</el-button>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
    <el-empty v-else description="暂无公开资产" style="background: #fff; margin-bottom: 20px;" />

    <div style="display: flex; justify-content: center; margin-top: 20px;" v-if="deviceList.length > 0">
      <el-pagination background layout="prev, pager, next" :total="totalRecords" :page-size="12" v-model:current-page="currentPage" @current-change="loadDeviceHall" />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'
import request from '../../utils/request'
import { ElMessage } from 'element-plus'

const router = useRouter()
const user = ref({})
const deviceList = ref([])
const keyword = ref('')
const currentPage = ref(1)
const totalRecords = ref(0)

const loadDeviceHall = async (page = 1) => {
  currentPage.value = page
  try {
    // ✨ 核心修复：把 excludeOwnerId 传给后端，由数据库做真正的过滤，防止分页错乱
    let url = `/device/page?pageNum=${page}&pageSize=12&excludeOwnerId=${user.value.id}`
    if (keyword.value) url += `&keyword=${encodeURIComponent(keyword.value)}`

    const res = await request.get(url)
    if (res.code === 200) {
      deviceList.value = res.data.records
      totalRecords.value = res.data.total || 0
    }
  } catch (e) { console.error(e) }
}

const openDetail = (id) => {
  const basePath = user.value.role === 'TEACHER' ? '/teacher' : '/asset'
  router.push(`${basePath}/device/${id}`)
}

const exportAllDevices = async () => {
  try {
    ElMessage.info("正在导出全校资产台账...");
    const response = await axios.get('/api/device/export/all', { responseType: 'blob' });
    const blob = response.data;
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url; a.download = "全校科研资产底账.xlsx";
    document.body.appendChild(a); a.click(); window.URL.revokeObjectURL(url);
    ElMessage.success("导出成功！");
  } catch (e) { ElMessage.error("导出失败，请稍后重试"); }
}

onMounted(() => {
  user.value = JSON.parse(localStorage.getItem('user')) || {};
  loadDeviceHall(1)
})
</script>