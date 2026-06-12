<template>
  <div v-loading="pageLoading">
    <el-page-header @back="$router.back()" style="margin-bottom: 20px; background: #fff; padding: 20px; border-radius: 8px;">
      <template #content>
        <span style="font-size: 18px; font-weight: bold; color: #303133;">
          {{ isEditing ? '✏️ 编辑资产信息' : (device.name || '资产详情加载中...') }}
        </span>
      </template>
    </el-page-header>

    <el-row :gutter="20">
      <el-col :span="16">
        <el-card shadow="never" style="margin-bottom: 20px;">
          <el-image :src="device.imageUrl" style="width: 100%; height: 400px; border-radius: 8px;" fit="cover">
            <template #error>
              <div style="width: 100%; height: 100%; background: #f5f7fa; display: flex; justify-content: center; align-items: center; font-size: 16px; color: #909399;">
                该设备暂未上传实景照片
              </div>
            </template>
          </el-image>
          <div v-if="isEditing" style="margin-top: 15px; padding: 15px; background: #fdf6ec; border-radius: 8px; border: 1px dashed #faecd8;">
            <div style="color: #E6A23C; font-weight: bold; margin-bottom: 8px;">更换实景照片</div>
            <input type="file" accept="image/*" @change="handleFileChange" style="width: 100%">
            <div style="font-size: 12px; color: #909399; margin-top: 5px;">重新上传将覆盖原图，不传则保留原图</div>
          </div>
        </el-card>

        <el-card shadow="never" header="📝 设备详细说明 / 规格参数">
          <div v-if="!isEditing" style="white-space: pre-wrap; line-height: 1.8; color: #606266; font-size: 15px;">
            {{ device.description || '设备主人没有留下详细描述...' }}
          </div>
          <el-input v-else type="textarea" v-model="editForm.description" rows="6" placeholder="请输入设备详细参数和注意事项..." />
        </el-card>
      </el-col>

      <el-col :span="8">
        <el-card shadow="never" style="position: sticky; top: 20px;">
          <template #header>
            <div style="display: flex; justify-content: space-between; align-items: center; width: 100%;">
              <span style="font-weight: bold; font-size: 16px; color: #409EFF;">⚙️ 核心资产属性</span>
              <el-button
                  v-if="user.id === device.ownerId && (device.status === 'NORMAL' || device.status === 'PRIVATE') && !isEditing"
                  type="primary" link
                  @click="enterEditMode"
              >
                ✏️ 编辑信息
              </el-button>
            </div>
          </template>

          <el-form :model="editForm" label-width="auto" label-position="left">
            <el-descriptions v-if="!isEditing" :column="1" size="default" border>
              <el-descriptions-item label="当前状态">
                <el-tag :type="device.status === 'NORMAL' ? 'success' : (device.status === 'PRIVATE' ? 'info' : 'danger')">
                  {{ device.statusDesc || '非共享状态' }}
                </el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="所属教师">👤 {{ device.ownerName }}</el-descriptions-item>
              <el-descriptions-item label="型号规格">{{ device.model || '未录入' }}</el-descriptions-item>
              <el-descriptions-item label="存放位置">📍 {{ device.location || '待确认' }}</el-descriptions-item>
              <el-descriptions-item label="日租参考价">💰 ¥{{ device.dailyRent || 0 }} / 天</el-descriptions-item>
              <el-descriptions-item label="起租底价限额">
                <span style="color: #F56C6C; font-weight: bold; font-size: 16px;">¥{{ device.minRent || 0 }}</span>
              </el-descriptions-item>
            </el-descriptions>

            <div v-else>
              <el-form-item label="设备名称" required><el-input v-model="editForm.name" /></el-form-item>
              <el-form-item label="型号规格"><el-input v-model="editForm.model" /></el-form-item>
              <el-form-item label="一物一码" required><el-input v-model="editForm.qrCode" disabled placeholder="如需变更UID请下架重新录入" /></el-form-item>
              <el-form-item label="存放位置" required><el-input v-model="editForm.location" /></el-form-item>
              <el-form-item label="设备原值" required><el-input-number v-model="editForm.price" :min="0" :precision="2" style="width:100%"/></el-form-item>
              <el-form-item label="参考日租"><el-input-number v-model="editForm.dailyRent" :min="0" :precision="2" style="width:100%"/></el-form-item>
              <el-form-item label="起租底价"><el-input-number v-model="editForm.minRent" :min="0" :precision="2" style="width:100%"/></el-form-item>
            </div>
          </el-form>

          <div style="margin-top: 20px;">
            <div v-if="isEditing" style="display: flex; gap: 10px;">
              <el-button type="success" size="large" style="flex: 1;" :loading="submitLoading" @click="saveEdit">💾 保存修改</el-button>
              <el-button size="large" @click="cancelEdit">取消</el-button>
            </div>

            <div v-else>
              <el-button
                  plain
                  size="large"
                  style="width: 100%; font-size: 15px; margin-bottom: 15px;"
                  @click="openRecordModal"
              >
                📜 查看历史借用与排队记录
              </el-button>

              <div v-if="user.role === 'TEACHER' && user.id !== device.ownerId">
                <el-button
                    type="primary"
                    size="large"
                    style="width: 100%; font-size: 16px;"
                    :disabled="device.status === 'PRIVATE' || device.status === 'LOST'"
                    @click="openBorrowModal"
                >
                  {{ (device.status === 'NORMAL' || device.status === 'RENTING') ? '🤝 预约该设备档期' : '🚫 暂不可借 (' + (device.statusDesc || '非空闲') + ')' }}
                </el-button>
                <div style="text-align: center; color: #909399; font-size: 12px; margin-top: 10px;">
                  提交申请后需等待所有人及资产处审批
                </div>
              </div>

              <div v-else-if="user.id === device.ownerId" style="text-align: center; color: #67C23A; font-size: 13px; margin-top: 10px; font-weight: bold;">
                👑 您是该设备的主人，可点击右上角进行编辑维护
              </div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-dialog v-model="showBorrowModal" :title="`🤝 请求共享：${device.name || ''}`" width="500px">
      <el-alert :title="`设备所有人：${device.ownerName || ''}`" description="💡 共享协作前，请根据起步底价和日租金综合评估出价。" type="info" show-icon style="margin-bottom: 20px;" />
      <el-form :model="borrowForm" label-width="auto">
        <el-form-item label="科研项目号" required>
          <el-input v-model="borrowForm.projectId" placeholder="如：国家自然科学基金 XXXX" />
        </el-form-item>
        <el-form-item label="起止日期" required>
          <el-col :span="11">
            <el-date-picker v-model="borrowForm.startDate" type="date" placeholder="开始日期" style="width: 100%" value-format="YYYY-MM-DD" />
          </el-col>
          <el-col :span="2" style="text-align: center;">-</el-col>
          <el-col :span="11">
            <el-date-picker v-model="borrowForm.endDate" type="date" placeholder="结束日期" style="width: 100%" value-format="YYYY-MM-DD" />
          </el-col>
        </el-form-item>
        <el-form-item label="详细用途" required>
          <el-input type="textarea" v-model="borrowForm.reason" rows="3" />
        </el-form-item>
        <el-form-item label="期望出价(元)" required>
          <el-input-number v-model="borrowForm.fundFee" :min="device.minRent || 0" :precision="2" style="width: 100%" placeholder="不可低于起租底价" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showBorrowModal = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="submitBorrow">发送协作请求</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showRecordModal" width="700px">
      <template #header>
        <div style="display: flex; justify-content: space-between; align-items: center; padding-right: 20px;">
          <span style="font-size: 16px; font-weight: bold;">📜 历史借用与未来排队记录</span>
          <el-button type="primary" plain size="small" @click="exportDeviceRecords">⬇️ 导出流转记录</el-button>
        </div>
      </template>
      <el-table v-loading="recordLoading" :data="recordList" border stripe style="width: 100%" max-height="450">
        <el-table-column label="借用方" width="100">
          <template #default="scope">👤 {{ scope.row.username }}</template>
        </el-table-column>
        <el-table-column label="申请起止时间" min-width="190">
          <template #default="scope">
            <span style="font-size: 13px;">
              {{ formatDate(scope.row.rentTime).split(' ')[0] }} 至 {{ formatDate(scope.row.expectedReturnTime).split(' ')[0] }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="流转状态" width="130" align="center">
          <template #default="scope">
            <el-tag :color="getStatusColor(scope.row.status)" effect="plain" style="border: none">
              {{ getStatusText(scope.row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="实际归还/结案时间" width="150" align="center">
          <template #default="scope">
            <span v-if="scope.row.returnTime" style="color: #67C23A; font-size: 13px;">
              {{ formatDate(scope.row.returnTime) }}
            </span>
            <span v-else style="color: #909399;">-</span>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!recordLoading && recordList.length === 0" description="该设备暂无有效流转记录" :image-size="80" />
      <div style="margin-top: 15px; color: #909399; font-size: 12px; text-align: center;">
        注：列表已按借用起始时间降序排列，排在上方且未结束的记录表示未来档期的预定排队。
      </div>
    </el-dialog>

  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import request from '../../utils/request'
import axios from 'axios'
import { formatDate, getStatusText, getStatusColor } from '../../utils/format'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()
const user = ref({})

const device = ref({})
const recordList = ref([])
const pageLoading = ref(true)
const submitLoading = ref(false)

const showBorrowModal = ref(false)
const showRecordModal = ref(false)
const recordLoading = ref(false)
const borrowForm = reactive({ projectId: '', startDate: '', endDate: '', reason: '', fundFee: 0 })

// ✨ 新增沉浸式编辑强相关响应式对象
const isEditing = ref(false)
const selectedFile = ref(null)
const editForm = reactive({ id: null, name: '', model: '', qrCode: '', location: '', description: '', imageUrl: '', dailyRent: 0, minRent: 0, price: 0 })

const loadDeviceDetail = async () => {
  const deviceId = route.params.id
  try {
    const res = await request.get(`/device/${deviceId}`)
    if (res.code === 200 && res.data) {
      device.value = res.data
    } else {
      ElMessage.error("设备信息不存在或已下架")
      router.back()
    }
  } catch (e) { console.error(e) }
}

const loadDeviceRecords = async () => {
  const deviceId = route.params.id
  try {
    const res = await request.get(`/record/device/${deviceId}`)
    if (res.code === 200) {
      recordList.value = res.data
    }
  } catch (e) { console.error('加载借用记录失败', e) }
}

const openRecordModal = async () => {
  showRecordModal.value = true
  recordLoading.value = true
  await loadDeviceRecords()
  recordLoading.value = false
}

const openBorrowModal = () => {
  Object.assign(borrowForm, { projectId: '', startDate: '', endDate: '', reason: '', fundFee: device.value.minRent || 0 })
  showBorrowModal.value = true
}

const submitBorrow = async () => {
  if(!borrowForm.startDate || !borrowForm.endDate || !borrowForm.reason || !borrowForm.projectId) {
    return ElMessage.warning('起止日期、用途和支撑该借用的项目编号不能为空！')
  }
  const today = new Date(); today.setHours(0,0,0,0);
  const start = new Date(borrowForm.startDate);
  const end = new Date(borrowForm.endDate);

  if(start < today) return ElMessage.warning('开始日期不能早于今天');
  if(start >= end) return ElMessage.warning('结束日期必须晚于开始日期');
  if (borrowForm.fundFee < (device.value.minRent || 0)) {
    return ElMessage.warning(`出价不能低于起租底价（${device.value.minRent || 0}元）`)
  }

  submitLoading.value = true
  try {
    const res = await request.post('/record/borrow', {
      deviceId: device.value.id, startDate: borrowForm.startDate, endDate: borrowForm.endDate,
      reason: borrowForm.reason, projectId: borrowForm.projectId,
      fundFee: borrowForm.fundFee
    })
    ElMessage.success(res.msg)
    if (res.code === 200) {
      showBorrowModal.value = false
      setTimeout(() => { router.push('/teacher/records') }, 1000)
    }
  } finally { submitLoading.value = false }
}

// ✨ 沉浸式编辑逻辑控制：进入编辑
const enterEditMode = () => {
  isEditing.value = true
  selectedFile.value = null
  Object.assign(editForm, {
    id: device.value.id, name: device.value.name, model: device.value.model,
    qrCode: device.value.qrCode, location: device.value.location,
    description: device.value.description, imageUrl: device.value.imageUrl,
    dailyRent: device.value.dailyRent || 0, minRent: device.value.minRent || 0, price: device.value.price || 0
  })
}

// ✨ 沉浸式编辑逻辑控制：取消编辑
const cancelEdit = () => {
  isEditing.value = false
  selectedFile.value = null
}

const handleFileChange = (e) => {
  if (e.target.files.length > 0) selectedFile.value = e.target.files[0]
}

// ✨ 沉浸式编辑逻辑控制：提交修改
const saveEdit = async () => {
  if (!editForm.name || !editForm.location || !editForm.qrCode) {
    return ElMessage.warning("设备名称、UID和存放位置为必填项！")
  }
  submitLoading.value = true
  try {
    let finalImgUrl = editForm.imageUrl
    if (selectedFile.value) {
      const fd = new FormData()
      fd.append('file', selectedFile.value)
      const upRes = await request.post('/file/upload', fd, { headers: { 'Content-Type': 'multipart/form-data' }})
      if (upRes.code === 200) finalImgUrl = upRes.data
    }

    // 直接复用原来的修改接口
    const res = await request.post('/device/update', { ...editForm, imageUrl: finalImgUrl })
    if (res.code === 200) {
      ElMessage.success("资产信息更新成功！")
      isEditing.value = false
      await loadDeviceDetail() // 刷新最新数据
    }
  } catch (e) {
    console.error(e)
  } finally {
    submitLoading.value = false
  }
}

const exportDeviceRecords = async () => {
  const deviceId = route.params.id;
  if (!deviceId) return;
  try {
    ElMessage.info("正在导出该设备的历史记录...");
    const response = await axios.get(`/api/record/export/device/${deviceId}`, { responseType: 'blob' });
    const blob = response.data;
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url; a.download = `设备流转排队记录_${deviceId}.xlsx`;
    document.body.appendChild(a); a.click(); window.URL.revokeObjectURL(url);
    ElMessage.success("导出成功！");
  } catch (e) { ElMessage.error("导出失败，请稍后重试"); }
}

onMounted(async () => {
  user.value = JSON.parse(localStorage.getItem('user')) || {};
  await loadDeviceDetail()
  pageLoading.value = false
})
</script>