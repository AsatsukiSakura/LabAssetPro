<template>
  <el-card shadow="never">
    <template #header>
      <div style="display: flex; justify-content: space-between; align-items: center;">
        <span style="font-weight: bold; font-size: 16px;">🔄 采购到货入库台账</span>
        <el-button type="success" plain @click="exportLedger">⬇️ 导出入库台账</el-button>
      </div>
    </template>

    <el-table :data="activeList" border stripe v-loading="tableLoading" style="width: 100%" v-if="activeList.length > 0">
      <el-table-column label="所有者教师" width="150">
        <template #default="scope">
          <span style="color: #409EFF; font-weight: 600;">👤 {{ scope.row.username }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="deviceName" label="资产名称" />
      <el-table-column label="审批时间" width="180">
        <template #default="scope">{{ formatDate(scope.row.applyTime) }}</template>
      </el-table-column>
      <el-table-column label="当前状态" width="150" align="center">
        <template #default="scope">
          <el-tag :color="getStatusColor(scope.row.status)" effect="plain" style="border: none">
            {{ getStatusText(scope.row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="管理操作" width="220">
        <template #default="scope">
          <el-text v-if="scope.row.status === 'PURCHASE_APPROVED'" type="warning" size="small">等待教师验收扣款</el-text>
          <el-text v-else type="success" size="small">资金已扣除，资产已建档</el-text>
        </template>
      </el-table-column>
    </el-table>
    <el-empty v-else description="暂无需要验收建档的设备" />
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import axios from 'axios'
import request from '../../utils/request'
import { formatDate, getStatusText, getStatusColor } from '../../utils/format'
import { ElMessage } from 'element-plus'

const activeList = ref([])
const tableLoading = ref(false)
const loadActiveList = async () => {
  tableLoading.value = true
  try {
    const res = await request.get('/purchase/active')
    if (res.code === 200) activeList.value = res.data
  } catch (e) { console.error(e) } finally { tableLoading.value = false }
}

const exportLedger = async () => {
  try {
    ElMessage.info("正在生成入库台账...");
    const response = await axios.get('/api/purchase/export/active', { responseType: 'blob' });
    const blob = response.data;
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url; a.download = "采购经费与入库台账.xlsx";
    document.body.appendChild(a); a.click(); window.URL.revokeObjectURL(url);
    ElMessage.success("导出成功！");
  } catch (e) { ElMessage.error("导出失败，请稍后重试"); }
}

onMounted(() => loadActiveList())
</script>