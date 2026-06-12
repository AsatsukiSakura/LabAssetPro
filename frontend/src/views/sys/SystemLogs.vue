<template>
  <el-card shadow="never">
    <template #header>
      <div style="display: flex; justify-content: space-between; align-items: center;">
        <span style="font-weight: bold; font-size: 16px; color: #409EFF;">📑 系统级操作日志</span>
        <el-button type="success" plain @click="exportLogs">⬇️ 导出日志数据</el-button>
      </div>
    </template>

    <el-table :data="logList" border stripe v-loading="tableLoading" style="width: 100%" v-if="logList.length > 0">
      <el-table-column prop="id" label="Log ID" width="100" align="center" />
      <el-table-column label="操作人" width="180">
        <template #default="scope">
          <el-tag type="primary">{{ scope.row.operator }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="action" label="执行动作" />
      <el-table-column label="发生时间" width="200">
        <template #default="scope">
          {{ formatDate(scope.row.createTime) }}
        </template>
      </el-table-column>
    </el-table>

    <el-empty v-else description="暂无日志数据" />
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import axios from 'axios'
import request from '../../utils/request'
import { formatDate } from '../../utils/format'
import { ElMessage } from 'element-plus' // 追加引入弹窗提示

const logList = ref([])
const tableLoading = ref(false)

const loadLogs = async () => {
  tableLoading.value = true
  try {
    const res = await request.get('/user/logs')
    if (res.code === 200) {
      logList.value = res.data
    }
  } catch (e) {
    console.error('加载日志失败', e)
  } finally { tableLoading.value = false }
}

// ✨ 追加：触发后端导出并下载文件的原生方法
const exportLogs = async () => {
  try {
    const response = await axios.get('/api/user/export/logs', { responseType: 'blob' });
    const blob = response.data;
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = "系统操作日志.xlsx";
    document.body.appendChild(a);
    a.click();
    window.URL.revokeObjectURL(url);
    ElMessage.success("日志导出成功！");
  } catch (e) {
    ElMessage.error("导出失败，可能是越权操作或网络异常");
  }
}

onMounted(() => {
  loadLogs()
})
</script>