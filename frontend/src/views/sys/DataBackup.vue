<template>
  <div>
    <el-card shadow="never" style="margin-bottom: 20px;">
      <template #header>
        <div style="font-weight: bold; font-size: 16px; color: #409EFF;">
          ⚙️ 系统容灾与数据备份
        </div>
      </template>
      <div style="padding: 10px 0;">
        <h3 style="margin-top: 0;">本地增量备份控制台</h3>
        <p style="color: #909399; font-size: 14px; margin-bottom: 20px;">
          点击下方按钮将触发后端的 <code style="background:#eee;padding:2px 4px;border-radius:4px;">mysqldump</code> 线程，将全库数据打包存入服务器安全的本地沙箱，并自动同步到下方历史列表中。
        </p>
        <el-button type="primary" size="large" icon="Download" @click="handleCreateBackup" :loading="exporting">
          立即生成全量安全备份点
        </el-button>
      </div>
    </el-card>

    <el-card shadow="never">
      <template #header>
        <div style="font-weight: bold; font-size: 16px; color: #F56C6C;">
          ⏳ 历史备份版本时光机 (覆盖灾备区)
        </div>
      </template>

      <el-table :data="backupList" border stripe style="width: 100%" v-loading="listLoading">
        <el-table-column prop="fileName" label="备份文件名称" min-width="250">
          <template #default="scope">
            <span style="font-family: monospace; font-weight: bold; color: #606266;">
              📂 {{ scope.row.fileName }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="文件大小" width="150" align="center">
          <template #default="scope">
            {{ (scope.row.fileSize / 1024).toFixed(2) }} KB
          </template>
        </el-table-column>
        <el-table-column label="备份生成时间" width="220" align="center">
          <template #default="scope">
            {{ formatDate(scope.row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="灾备回滚管理" width="180" align="center" fixed="right">
          <template #default="scope">
            <el-button type="danger" size="small" plain icon="RefreshLeft" @click="handleRestoreLocal(scope.row.fileName)">
              强制回滚至此版本
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="backupList.length === 0 && !listLoading" description="服务器沙箱内暂无备份文件，请点击上方按钮创建" />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '../../utils/request'
import { formatDate } from '../../utils/format'

const backupList = ref([])
const exporting = ref(false)
const listLoading = ref(false)

// 1. 获取服务器本地备份列表
const loadBackupList = async () => {
  listLoading.value = true
  try {
    const res = await request.get('/sys/backup/list')
    if (res.code === 200) {
      backupList.value = res.data
    }
  } catch (e) {
    console.error(e)
  } finally {
    listLoading.value = false
  }
}

// 2. 触发后端生成备份
const handleCreateBackup = async () => {
  exporting.value = true
  ElMessage.info('后台正在执行沙箱导出，请稍候...')
  try {
    // 复用原有的物理导出逻辑，让其生成在服务器上
    // 注意：这里由于后端 /export 还会附带弹窗下载文件流，如果纯为了生成在服务器，也可以后续把 /export 改为纯 JSON 返回。
    // 如果想要同时下载，用原生 fetch：
    const response = await axios.get('/api/sys/backup/export', { responseType: 'blob' });
    ElMessage.success('系统安全备份点创建成功，文件已同步本地存档！')
    // 重新加载列表
    await loadBackupList()
  } catch (e) {
    ElMessage.error('网络异常')
  } finally {
    exporting.value = false
  }
}

// 3. 核心安全回滚逻辑：勾选本地文件回滚
const handleRestoreLocal = (fileName) => {
  ElMessageBox.confirm(
      `您正在执行极其危险的覆盖式回滚操作！系统将回滚至 [ ${fileName} ] 的数据状态。回滚后近期的所有增量数据都将永久丢失。是否继续？`,
      '🚨 严重灾难恢复警告',
      {
        confirmButtonText: '我已知晓风险，强制回滚',
        cancelButtonText: '取消',
        type: 'error',
      }
  ).then(async () => {
    listLoading.value = true
    try {
      // 提交纯文件名参数，不走 FormData 传输大文件文件流，秒级响应
      const res = await request.post(`/sys/backup/restore?fileName=${fileName}`)

      if (res.code === 200) {
        ElMessage.success(res.msg || '数据库已安全回滚完毕！')
        // 覆盖恢复成功后，强制退出重新登录，防止 session 脏读
        setTimeout(() => {
          localStorage.clear()
          window.location.href = '/login'
        }, 2000)
      }
    } catch (e) {
      console.error(e)
    } finally {
      listLoading.value = false
    }
  }).catch(() => {
    ElMessage.info('已取消危险恢复')
  })
}

onMounted(() => {
  loadBackupList()
})
</script>