<template>
  <div>
    <el-card shadow="never" style="margin-bottom: 20px;">
      <template #header>
        <div style="font-weight: bold; font-size: 16px; color: #E6A23C;">⏳ 待资产处终审的共享单据</div>
      </template>
      <el-table :data="pendingList" border stripe v-loading="tableLoading" v-if="pendingList.length > 0">
        <el-table-column label="申请人" width="120">
          <template #default="scope"><span style="color: #409EFF; font-weight: 600;">👤 {{ scope.row.username }}</span></template>
        </el-table-column>
        <el-table-column label="设备所有者(已同意)" width="150">
          <template #default="scope"><span style="color: #E6A23C; font-weight: 600;">👤 {{ scope.row.providerName }}</span></template>
        </el-table-column>
        <el-table-column prop="deviceName" label="拟借设备" font-weight="bold" />
        <el-table-column label="出借人留言" min-width="150">
          <template #default="scope">
            <span style="color: #606266; font-size: 13px;">{{ scope.row.auditRemark || '无' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="预计借用期限" min-width="220">
          <template #default="scope">{{ formatDate(scope.row.rentTime) }} 至 {{ formatDate(scope.row.expectedReturnTime) }}</template>
        </el-table-column>
        <el-table-column label="终审操作" width="120" align="center" fixed="right">
          <template #default="scope">
            <el-button type="primary" size="small" @click="openAssetApproveModal(scope.row)">✍️ 终审决议</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-else description="暂无排队中的共享请求" />
    </el-card>

    <el-card shadow="never">
      <template #header>
        <div style="font-weight: bold; font-size: 16px; color: #409EFF;">📜 全校设备借用流转台账</div>
      </template>
      <el-table :data="recordList" border stripe v-loading="tableLoading" v-if="recordList.length > 0">
        <el-table-column label="借入方" width="120">
          <template #default="scope"><span style="color: #409EFF; font-weight: 600;">👤 {{ scope.row.username }}</span></template>
        </el-table-column>
        <el-table-column label="出借方" width="120">
          <template #default="scope"><span style="color: #E6A23C; font-weight: 600;">👤 {{ scope.row.providerName }}</span></template>
        </el-table-column>
        <el-table-column prop="deviceName" label="流转设备" />
        <el-table-column label="经费流水" width="100">
          <template #default="scope">¥ {{ scope.row.fundFee || 0 }}</template>
        </el-table-column>
        <el-table-column label="赔偿金额" width="100">
          <template #default="scope">
            <span v-if="scope.row.compensationFee" style="color: #F56C6C; font-weight: bold;">¥{{ scope.row.compensationFee }}</span>
            <span v-else style="color: #909399;">-</span>
          </template>
        </el-table-column>
        <el-table-column label="资产处终审意见" min-width="150">
          <template #default="scope"><span style="font-size: 13px;">{{ scope.row.assetRemark || '无' }}</span></template>
        </el-table-column>
        <el-table-column label="当前状态" width="120" align="center">
          <template #default="scope">
            <el-tag :color="getStatusColor(scope.row.status)" effect="plain" style="border: none">
              {{ getStatusText(scope.row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="预计归还期限" width="180">
          <template #default="scope">{{ formatDate(scope.row.expectedReturnTime) }}</template>
        </el-table-column>

        <el-table-column label="异常处理" width="120" fixed="right" align="center">
          <template #default="scope">
            <el-popconfirm v-if="scope.row.status === 'OVERDUE'" title="确认将该逾期设备强制挂失报损吗？" @confirm="forceReportLoss(scope.row.id)">
              <template #reference>
                <el-button type="danger" size="small" plain>🚨 强制报损</el-button>
              </template>
            </el-popconfirm>

            <el-button v-else-if="scope.row.status === 'LOST' || scope.row.status === 'DAMAGED'"
                       type="warning" size="small" @click="openCompensateModal(scope.row)">
              💰 赔偿结案
            </el-button>
            <span v-else style="color: #909399; font-size: 12px;">-</span>
          </template>
        </el-table-column>

      </el-table>
      <el-empty v-else description="暂无流转中的设备记录" />
    </el-card>

    <el-dialog v-model="showApproveModal" title="🛡️ 资产处流转终审" width="550px" destroy-on-close>

      <el-descriptions border :column="1" size="small" style="margin-bottom: 20px;">
        <el-descriptions-item label="申请借入人">
          <span style="font-weight: bold; color: #409EFF;">👤 {{ activeRecord.username }}</span>
        </el-descriptions-item>

        <el-descriptions-item label="设备所有者">
          <span style="font-weight: bold; color: #E6A23C;">👤 {{ activeRecord.providerName }} (已同意)</span>
        </el-descriptions-item>

        <el-descriptions-item label="拟共享设备">
          <span style="font-weight: 600;">⚙️ {{ activeRecord.deviceName }}</span>
        </el-descriptions-item>

        <el-descriptions-item label="预估经费流水">
          <span style="color: #F56C6C; font-weight: bold;">¥ {{ activeRecord.fundFee || 0 }}</span>
        </el-descriptions-item>

        <el-descriptions-item label="借用精确档期">
          {{ formatDate(activeRecord.rentTime) }} 至 {{ formatDate(activeRecord.expectedReturnTime) }}
        </el-descriptions-item>

        <el-descriptions-item label="出借人初审核实意见">
          <div style="color: #67C23A; font-weight: 500; line-height: 1.4;">
            💬 {{ activeRecord.auditRemark || '（所有者未填写特别留言，直接予以同意）' }}
          </div>
        </el-descriptions-item>
      </el-descriptions>

      <el-form :model="approveForm" label-width="auto">
        <el-form-item label="终审结论">
          <el-radio-group v-model="approveForm.isAgree">
            <el-radio :value="true">✅ 合规，准予流转</el-radio>
            <el-radio :value="false">❌ 不合规，驳回单据</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="审批留言" :required="!approveForm.isAgree">
          <el-input
              type="textarea"
              v-model="approveForm.remark"
              rows="3"
              :placeholder="!approveForm.isAgree ? '驳回单据时，必须输入明确的不合规原因...' : '请填写合规审查意见（选填）...'"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="showApproveModal = false">取消</el-button>
        <el-button type="primary" :loading="loading" @click="submitAssetApprove">确认提交</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showCompensateModal" title="💰 遗失赔偿与定损处理" width="450px">
      <el-form :model="compensateForm" label-width="auto">
        <el-form-item label="索赔金额" required>
          <el-input-number v-model="compensateForm.amount" :min="0" :precision="2" style="width: 100%" placeholder="最高不得超过设备建档原值" />
        </el-form-item>

        <el-form-item v-if="activeRecord.status === 'DAMAGED'" label="核定扣分">
          <el-input-number
              v-model="compensateForm.deductPoints"
              :min="0"
              :max="80"
              style="width: 100%"
              placeholder="请输入扣分 (0-80分)" />
          <div style="font-size: 12px; color: #909399; margin-top: 5px;">
            提示：该设备处于损坏状态，最多可核定扣除 80 信用积分。
          </div>
        </el-form-item>

        <el-form-item label="处理意见" required>
          <el-input type="textarea" v-model="compensateForm.remark" rows="3" placeholder="记录追责与赔偿方案..." />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCompensateModal = false">取消</el-button>
        <el-button type="primary" :loading="loading" @click="submitCompensate">结案归档</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import request from '../../utils/request'
import { formatDate, getStatusText, getStatusColor } from '../../utils/format'
import { ElMessage } from 'element-plus'

const recordList = ref([])
const pendingList = ref([])
const loading = ref(false)
const tableLoading = ref(false)

const showApproveModal = ref(false)
const activeRecord = ref({})
const approveForm = reactive({ isAgree: true, remark: '' })

const showCompensateModal = ref(false)
// ✨ 更新响应式表单，加入 amount 字段
const compensateForm = reactive({ recordId: null, amount: undefined, deductPoints: 0, remark: '' })

// 拉取台账数据
const loadRecords = async () => {
  tableLoading.value = true
  try {
    const [resActive, resPending] = await Promise.all([
      request.get('/record/active'),
      request.get('/record/pending')
    ])
    if (resActive.code === 200) recordList.value = resActive.data
    if (resPending.code === 200) pendingList.value = resPending.data
  } catch (e) { console.error(e) } finally { tableLoading.value = false }
}

// 终审弹窗
const openAssetApproveModal = (row) => {
  activeRecord.value = row
  approveForm.isAgree = true
  approveForm.remark = ''
  showApproveModal.value = true
}

const submitAssetApprove = async () => {
  if (!approveForm.isAgree && !approveForm.remark) return ElMessage.warning("驳回操作必须填写留言原因！")
  loading.value = true
  try {
    const res = await request.post('/record/assetApprove', {
      recordId: activeRecord.value.id,
      isAgree: approveForm.isAgree,
      remark: approveForm.remark
    })
    ElMessage.success(res.msg)
    if (res.code === 200) {
      showApproveModal.value = false
      loadRecords()
    }
  } catch (e) { console.error(e) } finally {
    loading.value = false
  }
}

// ✨ 新增：资产处强制对逾期设备报损 (防老赖)
const forceReportLoss = async (recordId) => {
  try {
    const res = await request.post(`/device/reportLoss/${recordId}`)
    ElMessage.success(res.msg)
    if (res.code === 200) loadRecords()
  } catch (e) { console.error(e) }
}

// 赔偿弹窗
const openCompensateModal = (row) => {
  activeRecord.value = row
  compensateForm.recordId = row.id
  compensateForm.amount = undefined // 每次打开清空金额
  compensateForm.deductPoints = 0
  compensateForm.remark = ''
  showCompensateModal.value = true
}

const submitCompensate = async () => {
  if (compensateForm.amount === null || compensateForm.amount === undefined) return ElMessage.warning("请填写索赔金额！")
  if (!compensateForm.remark) return ElMessage.warning("请填写赔偿处理方案！")

  // ✨ 提交前的逻辑二次保障：
  // 1. 如果不是 DAMAGED 状态，强行清零
  // 2. 如果是 DAMAGED 状态，且超过了 80，再次警告
  let pointsToSubmit = compensateForm.deductPoints;
  if (activeRecord.value.status !== 'DAMAGED') {
    pointsToSubmit = 0;
  } else if (pointsToSubmit > 80) {
    return ElMessage.warning("损坏定损扣分不得超过 80 分！");
  }

  loading.value = true
  try {
    const res = await request.post('/device/handleCompensation', {
      recordId: compensateForm.recordId,
      amount: compensateForm.amount,
      deductPoints: pointsToSubmit, // 👈 提交处理后的分数
      remark: compensateForm.remark
    })

    if (res.code === 200) {
      ElMessage.success(res.msg)
      showCompensateModal.value = false
      loadRecords()
    } else {
      ElMessage.error(res.msg)
    }
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

onMounted(() => loadRecords())
</script>