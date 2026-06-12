<template>
  <div>
    <el-card shadow="never">
      <template #header>
        <div style="font-weight: bold; font-size: 16px; color: #409EFF;">📝 申购经费审批清单</div>
      </template>

      <el-table :data="pendingList" border stripe v-loading="tableLoading" style="width: 100%" v-if="pendingList.length > 0">
        <el-table-column label="申请人" width="120">
          <template #default="scope">
            <span style="color: #409EFF; font-weight: 600;">👤 {{ scope.row.username }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="deviceName" label="拟购设备名称" font-weight="bold" />
        <el-table-column label="申请时间" width="180">
          <template #default="scope">{{ formatDate(scope.row.applyTime) }}</template>
        </el-table-column>
        <el-table-column label="备注与拟购单价" min-width="200">
          <template #default="scope">
            <el-tag v-if="scope.row.projectId" size="small" style="margin-right: 5px;">{{ scope.row.projectId }}</el-tag>
            {{ scope.row.applyReason || '无' }} (¥{{ scope.row.price }})
          </template>
        </el-table-column>
        <el-table-column label="状态" width="120" align="center">
          <template #default>
            <el-tag type="primary">新申购待批</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" align="center" fixed="right">
          <template #default="scope">
            <el-button size="small" @click="openReviewModal(scope.row)">🔍 审阅</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-else description="🎉 当前没有待审批的单据" />
    </el-card>

    <el-dialog v-model="showModal" title="📑 经费申购单审阅" width="500px" destroy-on-close>
      <el-descriptions border :column="1" size="small" style="margin-bottom: 20px;">
        <el-descriptions-item label="申请人">{{ currentRecord.username }}</el-descriptions-item>

        <el-descriptions-item label="科研信用分">
          <el-tag :type="currentRecord.userPoints >= 100 ? 'success' : (currentRecord.userPoints < 0 ? 'danger' : 'warning')" size="small" effect="dark">
            💎 {{ currentRecord.userPoints || 0 }} 分
          </el-tag>
          <span style="font-size: 12px; color: #909399; margin-left: 10px;">(分越高代表该教师对平台的共享贡献越大)</span>
        </el-descriptions-item>

        <el-descriptions-item label="科研项目编号">{{ currentRecord.projectId || '未填写' }}</el-descriptions-item>
        <el-descriptions-item label="拟购设备">{{ currentRecord.deviceName }}</el-descriptions-item>
        <el-descriptions-item label="申购金额">¥{{ currentRecord.price }}</el-descriptions-item>
        <el-descriptions-item label="申购详情">{{ currentRecord.applyReason || '无' }}</el-descriptions-item>
      </el-descriptions>

      <el-form :model="reviewForm" label-width="auto">
        <el-form-item label="审批结论">
          <el-radio-group v-model="reviewForm.decision">
            <el-radio value="pass">✅ 审核合规，予以拨款</el-radio>
            <el-radio value="reject">❌ 不合规，退回单据</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="附加意见" v-if="reviewForm.decision === 'reject'" required>
          <el-input type="textarea" v-model="reviewForm.adminRemark" rows="3" placeholder="驳回必须输入审批意见..." />
        </el-form-item>
        <el-form-item label="附加意见" v-else>
          <el-input type="textarea" v-model="reviewForm.adminRemark" rows="3" placeholder="选填..." />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showModal = false">取消</el-button>
        <el-button type="primary" :loading="loading" @click="submitReview">提交审批决议</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import request from '../../utils/request'
import { formatDate } from '../../utils/format'
import { ElMessage } from 'element-plus'

const pendingList = ref([])
const showModal = ref(false)
const loading = ref(false)
const tableLoading = ref(false)
const currentRecord = ref({})
const reviewForm = reactive({ decision: 'pass', adminRemark: '' })

const loadPendingList = async () => {
  tableLoading.value = true
  try {
    const res = await request.get('/purchase/pending')
    if (res.code === 200) pendingList.value = res.data
  } catch (e) { console.error(e) } finally { tableLoading.value = false }
}

const openReviewModal = (record) => {
  currentRecord.value = record
  reviewForm.decision = 'pass'
  reviewForm.adminRemark = ''
  showModal.value = true
}

const submitReview = async () => {
  if (reviewForm.decision === 'reject' && !reviewForm.adminRemark) {
    ElMessage.warning("驳回必须填写审批意见！")
    return
  }
  loading.value = true
  try {
    // ✅ 修正为 POST 请求，并对齐后端 DTO 字段
    const res = await request.post('/purchase/doApprove', {
      recordId: currentRecord.value.id,
      isAgree: reviewForm.decision === 'pass',
      remark: reviewForm.adminRemark
    })
    ElMessage.success(res.msg)
    if (res.code === 200) {
      showModal.value = false
      loadPendingList()
    }
  } finally {
    loading.value = false
  }
}

onMounted(() => loadPendingList())
</script>