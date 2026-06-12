<template>
  <div>
    <el-card shadow="never" style="margin-bottom: 20px;">
      <template #header>
        <div style="display: flex; justify-content: space-between; align-items: center;">
          <span style="font-weight: bold; font-size: 16px; color: #409EFF;">🤝 我的设备借入流水</span>
          <el-button type="success" plain @click="exportMyRecords">⬇️ 导出借入账单</el-button>
        </div>
      </template>
      <el-table :data="myRecords" border stripe v-loading="tableLoading" v-if="myRecords.length > 0">
        <el-table-column prop="deviceName" label="借入设备" font-weight="bold" />
        <el-table-column label="出借方" width="100">
          <template #default="scope">👤 {{ scope.row.providerName || '-' }}</template>
        </el-table-column>
        <el-table-column label="当前状态" width="130" align="center">
          <template #default="scope">
            <el-tag :color="getStatusColor(scope.row.status)" effect="plain" style="border: none">{{ getStatusText(scope.row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="核定租金" width="110" align="center">
          <template #default="scope">
            <span style="color: #F56C6C; font-weight: bold;">¥{{ scope.row.fundFee || 0 }}</span>
          </template>
        </el-table-column>
        <el-table-column label="起租时间" width="170">
          <template #default="scope">{{ formatDate(scope.row.rentTime) }}</template>
        </el-table-column>
        <el-table-column label="归还时间" width="170">
          <template #default="scope">
            <span v-if="scope.row.returnTime">{{ formatDate(scope.row.returnTime) }}</span>
            <span v-else style="color: #909399;">-</span>
          </template>
        </el-table-column>
        <el-table-column label="流转审批意见" min-width="250">
          <template #default="scope">
            <div v-if="scope.row.auditRemark" style="margin-bottom: 4px;">
              <el-tag size="small" type="info">👨‍🏫 出借人</el-tag> <span style="font-size: 13px; color: #606266;">{{ scope.row.auditRemark }}</span>
            </div>
            <div v-if="scope.row.assetRemark">
              <el-tag size="small" type="danger">🛡️ 资产处</el-tag> <span style="font-size: 13px; color: #F56C6C;">{{ scope.row.assetRemark }}</span>
            </div>
            <span v-if="!scope.row.auditRemark && !scope.row.assetRemark" style="color: #909399;">暂无留言</span>
          </template>
        </el-table-column>

        <el-table-column label="操作结算" width="160" fixed="right" align="center">
          <template #default="scope">
            <div v-if="(scope.row.status === 'RENTING' || scope.row.status === 'OVERDUE') && !scope.row.renewEndTime">
              <el-button v-if="(scope.row.renewCount || 0) < 2" type="warning" plain size="small" style="width: 100%; margin-bottom: 5px;" @click="openRenewModal(scope.row)">
                ⌛ 申请延期 ({{ scope.row.renewCount || 0 }}/2)
              </el-button>
              <el-tooltip v-else content="续借次数已达系统上限(2次)" placement="top">
                <el-button size="small" disabled style="width: 100%; margin-bottom: 5px;">🚫 无法续借 (2/2)</el-button>
              </el-tooltip>
            </div>

            <el-popconfirm
                v-if="scope.row.status === 'PENDING_BORROW' || scope.row.status === 'PENDING_ASSET_APPROVE' || scope.row.status === 'WAITING_START'"
                title="确定要撤回该借用申请吗？释放已占用的档期。"
                @confirm="cancelRecord(scope.row.id)">
              <template #reference>
                <el-button type="danger" plain size="small" style="width: 100%;">↩️ 撤回申请</el-button>
              </template>
            </el-popconfirm>

            <el-popconfirm v-if="scope.row.status === 'RENTING' || scope.row.status === 'OVERDUE'"
                           title="确认设备已遗失并上报资产处吗？该操作不可逆！"
                           @confirm="reportLoss(scope.row.id)">
              <template #reference>
                <el-button type="danger" size="small" style="width: 100%;">🚨 申报遗失</el-button>
              </template>
            </el-popconfirm>
            <div v-if="scope.row.renewEndTime" style="color: #E6A23C; font-size: 12px; margin-top:5px;">⌛ 续借待审批中</div>
            <div v-if="scope.row.renewEndTime" style="color: #E6A23C; font-size: 12px; margin-top:5px; display: flex; align-items: center; justify-content: center; gap: 5px;">
              ⌛ 续借待批
              <el-popconfirm title="确定撤回续借申请吗？" @confirm="cancelRenewRequest(scope.row.id)">
                <template #reference>
                  <el-link type="danger" :underline="false" style="font-size: 12px;">[撤回]</el-link>
                </template>
              </el-popconfirm>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-else description="暂无借用流水" />
    </el-card>

    <el-card shadow="never">
      <template #header>
        <div style="display: flex; justify-content: space-between; align-items: center;">
          <span style="font-weight: bold; font-size: 16px; color: #E6A23C;">🛒 我的仪器申购流水</span>
          <el-button type="warning" plain @click="exportMyPurchases">⬇️ 导出申购单据</el-button>
        </div>
      </template>
      <el-table :data="myPurchases" border stripe v-if="myPurchases.length > 0">
        <el-table-column prop="deviceName" label="拟购设备名称" font-weight="bold" />
        <el-table-column label="发起时间" width="180">
          <template #default="scope">{{ formatDate(scope.row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="当前状态" width="150" align="center">
          <template #default="scope"><el-tag type="primary">{{ getStatusText(scope.row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="拟购单价" width="120">
          <template #default="scope"><span style="color: #409EFF; font-weight: bold;">¥{{ scope.row.price || 0 }}</span></template>
        </el-table-column>
        <el-table-column label="申购与审批意见" min-width="200">
          <template #default="scope">{{ scope.row.auditRemark || scope.row.applyReason || '-' }}</template>
        </el-table-column>
        <el-table-column label="操作结算" width="120" fixed="right" align="center">
          <template #default="scope">
            <el-button v-if="scope.row.status === 'PURCHASE_APPROVED'" type="success" size="small" @click="openArrivalModal(scope.row)">📦 验收建档</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-else description="暂无申购记录" />
    </el-card>

    <el-dialog v-model="modals.renew" title="⌛ 申请延期续借" width="450px">
      <el-form :model="renewForm" label-width="auto">
        <el-form-item label="续借至日期" required>
          <el-date-picker v-model="renewForm.endDate" type="date" placeholder="选择日期" style="width: 100%" value-format="YYYY-MM-DD" />
        </el-form-item>
        <el-form-item label="续借原因" required>
          <el-input type="textarea" v-model="renewForm.reason" rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="modals.renew = false">取消</el-button>
        <el-button type="primary" @click="submitRenew">提交申请</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="modals.arrival" title="📦 采购资产到货自行验收" width="500px">
      <el-form :model="arrivalForm" label-width="auto">
        <el-form-item label="资产名称" required><el-input v-model="arrivalForm.newName" /></el-form-item>
        <el-form-item label="设备型号"><el-input v-model="arrivalForm.model" placeholder="如：XT-800 Pro" /></el-form-item>
        <el-form-item label="UID码" required><el-input v-model="arrivalForm.qrCode" placeholder="如：LAB-2026-001" /></el-form-item>
        <el-form-item label="存放地点" required><el-input v-model="arrivalForm.location" placeholder="如：办公室" /></el-form-item>
        <el-form-item label="拍摄实景图片">
          <input type="file" accept="image/*" @change="handleFileChange" style="width: 100%">
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="modals.arrival = false">取消</el-button>
        <el-button type="primary" :loading="loading" @click="submitArrival">确认建档</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import axios from 'axios'
import request from '../../utils/request'
import { formatDate, getStatusText, getStatusColor } from '../../utils/format'
import { ElMessage } from 'element-plus'

const myRecords = ref([])
const myPurchases = ref([])
const loading = ref(false)
const tableLoading = ref(false)
const activeRecord = ref({})
const modals = reactive({ renew: false, arrival: false })

const renewForm = reactive({ endDate: '', reason: '' })
const arrivalForm = reactive({ newName: '', model: '', qrCode: '', location: '' })
const selectedFile = ref(null)

const loadData = async () => {
  tableLoading.value = true
  try {
    const [res1, res2] = await Promise.all([request.get('/record/my'), request.get('/purchase/my')])
    if (res1.code === 200) myRecords.value = res1.data
    if (res2.code === 200) myPurchases.value = res2.data
  } finally { tableLoading.value = false }
}

const cancelRecord = async (id) => {
  try {
    const res = await request.post('/record/cancelBorrow', { recordId: id })
    ElMessage.success(res.msg)
    if (res.code === 200) loadData()
  } catch (e) { console.error(e) }
}

const openRenewModal = (record) => {
  activeRecord.value = record; renewForm.endDate = ''; renewForm.reason = ''; modals.renew = true
}

const submitRenew = async () => {
  if (!renewForm.endDate) return ElMessage.warning("请选择续借结束日期")
  if (!renewForm.reason) return ElMessage.warning("续借理由不能为空")

  const today = new Date(); today.setHours(0,0,0,0);
  const currentEnd = new Date(activeRecord.value.expectedReturnTime);
  const newEnd = new Date(renewForm.endDate);

  const minAllowed = currentEnd > today ? currentEnd : today;
  if (newEnd <= minAllowed) return ElMessage.warning("新日期必须比当前借用期更晚！")

  const res = await request.post('/record/applyRenew', { recordId: activeRecord.value.id, endDate: renewForm.endDate, reason: renewForm.reason })
  ElMessage.success(res.msg)
  if (res.code === 200) { modals.renew = false; loadData() }
}

const cancelRenewRequest = async (id) => {
  try {
    const res = await request.post('/record/cancelRenew', { recordId: id })
    ElMessage.success(res.msg)
    if (res.code === 200) loadData()
  } catch (e) { console.error(e) }
}

const handleFileChange = (e) => { if (e.target.files.length > 0) selectedFile.value = e.target.files[0] }

const openArrivalModal = (record) => {
  activeRecord.value = record; selectedFile.value = null;
  Object.assign(arrivalForm, { newName: record.deviceName, model: '', qrCode: '', location: '' })
  modals.arrival = true
}

const reportLoss = async (recordId) => {
  try {
    const res = await request.post(`/device/reportLoss/${recordId}`)
    ElMessage.success(res.msg)
    if (res.code === 200) loadData()
  } catch (e) { console.error(e) }
}

const submitArrival = async () => {
  if (!arrivalForm.newName || !arrivalForm.qrCode || !arrivalForm.location) return ElMessage.warning("名称、UID、存放地点为必填项！");
  loading.value = true
  try {
    let uploadedImg = ''
    if (selectedFile.value) {
      const fd = new FormData()
      fd.append('file', selectedFile.value)
      const upRes = await request.post('/file/upload', fd, { headers: { 'Content-Type': 'multipart/form-data' }})
      if (upRes.code === 200) uploadedImg = upRes.data
    }
    const res = await request.post('/purchase/confirmArrival', {
      id: activeRecord.value.id, newName: arrivalForm.newName, model: arrivalForm.model,
      qrCode: arrivalForm.qrCode, location: arrivalForm.location, imageUrl: uploadedImg
    })
    ElMessage.success(res.msg)
    if (res.code === 200) { modals.arrival = false; loadData() }
  } finally { loading.value = false }
}

const exportMyRecords = async () => {
  try {
    ElMessage.info("正在生成借入账单...");
    const response = await axios.get('/api/record/export/my', { responseType: 'blob' });
    const blob = response.data;
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url; a.download = "我的借入流转台账.xlsx";
    document.body.appendChild(a); a.click(); window.URL.revokeObjectURL(url);
    ElMessage.success("导出成功！");
  } catch (e) { ElMessage.error("导出失败，请稍后重试"); }
}

const exportMyPurchases = async () => {
  try {
    ElMessage.info("正在生成申购账单...");
    const response = await axios.get('/api/purchase/export/my', { responseType: 'blob' });
    const blob = response.data;
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url; a.download = "我的仪器申购流水.xlsx";
    document.body.appendChild(a); a.click(); window.URL.revokeObjectURL(url);
    ElMessage.success("导出成功！");
  } catch (e) { ElMessage.error("导出失败，请稍后重试"); }
}

onMounted(() => loadData())
</script>