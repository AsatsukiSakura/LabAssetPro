<template>
  <el-card shadow="never">
    <template #header>
      <div style="display: flex; justify-content: space-between; align-items: center;">
        <span style="font-weight: bold; font-size: 16px; color: #409EFF;">🔔 我出借与审批的协作管理</span>
        <el-button type="success" plain @click="exportData">⬇️ 导出财务结算表</el-button>
      </div>
    </template>

    <el-table :data="pendingApprovals" border stripe v-loading="tableLoading" style="width: 100%" v-if="pendingApprovals.length > 0">
      <el-table-column label="借用人" width="140">
        <template #default="scope">
          <div style="color: #E6A23C; font-weight: bold; margin-bottom: 4px;">👤 {{ scope.row.username }}</div>
          <el-tag size="small" :type="scope.row.borrowerPoints >= 0 ? 'success' : 'danger'">
            💎 科研信用分: {{ scope.row.borrowerPoints || 0 }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="deviceName" label="我的设备" font-weight="bold" />
      <el-table-column label="状态" width="120" align="center">
        <template #default="scope">
          <el-tag type="primary">{{ getStatusText(scope.row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="发起时间" width="180">
        <template #default="scope">{{ formatDate(scope.row.rentTime) }}</template>
      </el-table-column>
      <el-table-column label="出价与租期" min-width="200">
        <template #default="scope">
          <div style="color: #F56C6C; font-weight: bold;">💰 报价: ¥{{ scope.row.fundFee || 0 }}</div>
          <div style="font-size: 12px; color: #909399;">
            {{ formatDate(scope.row.rentTime).split(' ')[0] }} 至 {{ formatDate(scope.row.expectedReturnTime).split(' ')[0] }}
          </div>
        </template>
      </el-table-column>
      <el-table-column label="项目与用途" min-width="200">
        <template #default="scope">
          <el-tag v-if="scope.row.projectId" size="small" style="margin-right: 5px;">{{ scope.row.projectId }}</el-tag>
          {{ scope.row.applyReason || '未填写用途' }}
        </template>
      </el-table-column>
      <el-table-column label="审批 / 收回管理" width="220" fixed="right">
        <template #default="scope">
          <div v-if="scope.row.renewEndTime" style="background: #fdf6ec; padding: 10px; border-radius: 4px; margin-bottom: 10px; border: 1px solid #faecd8;">
            <div style="color: #E6A23C; font-size: 12px; margin-bottom: 5px;">⌛ 请求续借至 <b>{{ formatDate(scope.row.renewEndTime).split(' ')[0] }}</b></div>
            <div style="font-size: 12px; color: #909399; margin-bottom: 8px;">理由: {{ scope.row.renewReason }}</div>
            <div style="display: flex; gap: 5px;">
              <el-button type="success" size="small" @click="approveRenew(scope.row, true)">同意</el-button>
              <el-button type="danger" size="small" plain @click="approveRenew(scope.row, false)">拒绝</el-button>
            </div>
          </div>

          <el-button v-if="scope.row.status === 'PENDING_BORROW'" type="primary" size="small" style="width: 100%; margin-bottom: 5px;" @click="openApproveModal(scope.row)">✍️ 批复响应</el-button>

          <el-button v-if="scope.row.status === 'RENTING' || scope.row.status === 'OVERDUE'"
                     type="danger" plain size="small" style="width: 100%;"
                     @click="openReturnModal(scope.row)">
            📥 点清确认收回
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-empty v-else description="暂无需要您审批或正在借出的请求" />

    <el-dialog v-model="showApproveModal" title="📋 审批借用请求" width="550px">
      <el-alert title="借出设备可以获得 50 科研积分奖励！" type="success" show-icon style="margin-bottom: 15px;" :closable="false" />

      <el-descriptions border :column="1" size="small" style="margin-bottom: 20px;">
        <el-descriptions-item label="借用人员">
          <span style="font-weight: bold; color: #409EFF;">👤 {{ activeRecord.username }}</span>
          <el-tag size="small" style="margin-left: 10px;" :type="activeRecord.borrowerPoints >= 0 ? 'success' : 'danger'">
            💎 信用分: {{ activeRecord.borrowerPoints || 0 }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="关联项目">
          <el-tag v-if="activeRecord.projectId" size="small">{{ activeRecord.projectId }}</el-tag>
          <span v-else style="color: #909399;">暂无项目号</span>
        </el-descriptions-item>
        <el-descriptions-item label="借用档期">
          {{ formatDate(activeRecord.rentTime).split(' ')[0] }} 至 {{ formatDate(activeRecord.expectedReturnTime).split(' ')[0] }}
        </el-descriptions-item>
        <el-descriptions-item label="经费出价">
          <span style="color: #F56C6C; font-weight: bold;">¥ {{ activeRecord.fundFee || 0 }}</span>
        </el-descriptions-item>
        <el-descriptions-item label="具体用途">
          <div style="line-height: 1.5; color: #606266; max-height: 80px; overflow-y: auto;">
            {{ activeRecord.applyReason || '未填写具体用途...' }}
          </div>
        </el-descriptions-item>
      </el-descriptions>

      <el-form :model="approveForm" label-width="auto">
        <el-form-item label="审批结论">
          <el-radio-group v-model="approveForm.isAgree">
            <el-radio value="true">✅ 同意借出</el-radio>
            <el-radio value="false">❌ 拒绝出借</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="回复意见" :required="approveForm.isAgree === 'false'">
          <el-input
              type="textarea"
              v-model="approveForm.remark"
              :rows="3"
              :placeholder="approveForm.isAgree === 'false' ? '拒绝出借时必须填写理由...' : '选填，请输入您的审批意见...'"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="showApproveModal = false">取消</el-button>
        <el-button type="primary" @click="submitApprove">提交审批</el-button>
      </template>
    </el-dialog>
    <el-dialog v-model="showReturnModal" title="📥 确认收回设备" width="450px">
      <el-form :model="returnForm" label-width="auto">
        <el-form-item label="设备状况">
          <el-radio-group v-model="returnForm.type">
            <el-radio value="normal">✅ 完好无损 (正常归还)</el-radio>
            <el-radio value="damaged">⚠️ 发现损坏 (转交资产处)</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="损坏说明" v-if="returnForm.type === 'damaged'" required>
          <el-input type="textarea" v-model="returnForm.damageRemark" rows="3" placeholder="请详细描述设备损坏情况..." />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showReturnModal = false">取消</el-button>
        <el-button type="primary" @click="submitReturn">确认提交</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import request from '../../utils/request'
import axios from 'axios'
import { formatDate, getStatusText } from '../../utils/format'
import { ElMessage } from 'element-plus'

const pendingApprovals = ref([])
const showApproveModal = ref(false)
const activeRecord = ref({})
const tableLoading = ref(false)
// ✅ 将 replyRemark 改为 remark
const approveForm = reactive({ isAgree: 'true', remark: '' })
const showReturnModal = ref(false)
const returnForm = reactive({ type: 'normal', damageRemark: '' })
let currentReturnRecord = null

const loadApprovals = async () => {
  tableLoading.value = true
  try {
    const res = await request.get('/record/myApprovals')
    if (res.code === 200) pendingApprovals.value = res.data
  } finally { tableLoading.value = false }
}

const approveRenew = async (record, isAgree) => {
  const res = await request.post('/record/approveRenew', { recordId: record.id, isAgree })
  ElMessage.success(res.msg)
  if (res.code === 200) loadApprovals()
}

const openReturnModal = (record) => {
  currentReturnRecord = record
  returnForm.type = 'normal'
  returnForm.damageRemark = ''
  showReturnModal.value = true
}

const submitReturn = async () => {
  if (returnForm.type === 'damaged' && !returnForm.damageRemark) {
    return ElMessage.warning("请填写设备损坏的具体情况")
  }

  try {
    let res;
    if (returnForm.type === 'normal') {
      res = await request.post('/record/returnDevice', { recordId: currentReturnRecord.id })
    } else {
      res = await request.post('/record/reportDamage', {
        recordId: currentReturnRecord.id,
        damageRemark: returnForm.damageRemark
      })
    }

    ElMessage.success(res.msg)
    if (res.code === 200) {
      showReturnModal.value = false
      loadApprovals()
    }
  } catch(e) { console.error(e) }
}

const submitApprove = async () => {
  // ✨ 新增前置校验：拒绝时，必须输入原因
  if (approveForm.isAgree === 'false' && (!approveForm.remark || approveForm.remark.trim() === '')) {
    return ElMessage.warning("拒绝出借必须填写回复意见！")
  }

  const res = await request.post('/record/approveShare', {
    recordId: activeRecord.value.id,
    isAgree: approveForm.isAgree === 'true',
    remark: approveForm.remark
  })

  ElMessage.success(res.msg)
  if (res.code === 200) {
    showApproveModal.value = false;
    loadApprovals()
  }
}

const openApproveModal = (record) => {
  activeRecord.value = record; approveForm.isAgree = 'true'; approveForm.remark = ''; showApproveModal.value = true
}

const exportData = async () => {
  try {
    ElMessage.info("正在生成报表，请稍候...");
    const response = await axios.get('/api/record/export/myApprovals', { responseType: 'blob' });
    const blob = response.data;
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = "我的出借财务结算表.xlsx";
    document.body.appendChild(a);
    a.click();
    window.URL.revokeObjectURL(url);
    ElMessage.success("导出成功！");
  } catch (e) {
    console.error(e);
    ElMessage.error("请求异常");
  }
}

onMounted(() => loadApprovals())
</script>