<template>
  <el-card shadow="never">
    <template #header>
      <div style="display: flex; justify-content: space-between; align-items: center;">
        <span style="font-weight: bold; font-size: 18px; color: #409EFF;">💻 我名下的资产池</span>
        <div style="display: flex; gap: 10px;">
          <el-button type="success" plain @click="exportMyDevices">⬇️ 导出资产台账</el-button>

          <el-button plain @click="openAddModal">➕ 录入已有资产</el-button>
          <el-button type="primary" @click="showPurchaseModal = true">🛒 申购新仪器</el-button>
        </div>
      </div>
    </template>

    <el-table :data="myDevices" border stripe style="width: 100%" v-if="myDevices.length > 0">
      <el-table-column prop="qrCode" label="一物一码 (UID)" width="150">
        <template #default="scope"><span style="font-family: monospace; color: #409EFF;">{{ scope.row.qrCode }}</span></template>
      </el-table-column>

      <el-table-column label="图片" width="80" align="center">
        <template #default="scope">
          <el-image :src="scope.row.imageUrl" style="width: 40px; height: 40px; border-radius: 4px;" fit="cover">
            <template #error>
              <div style="width: 100%; height: 100%; background: #f5f7fa; display: flex; justify-content: center; align-items: center; font-size: 12px; color: #909399;">无图</div>
            </template>
          </el-image>
        </template>
      </el-table-column>

      <el-table-column prop="name" label="资产名称" font-weight="bold" />
      <el-table-column prop="model" label="型号规格" />

      <el-table-column label="当前状态" width="130" align="center">
        <template #default="scope">
          <el-tag :type="scope.row.status === 'NORMAL' ? 'success' : (scope.row.status === 'PRIVATE' ? 'info' : (scope.row.status === 'RENTING' ? 'warning' : 'danger'))" effect="dark">
            {{ scope.row.statusDesc || scope.row.status }}
          </el-tag>
        </template>
      </el-table-column>

      <el-table-column label="租金设置(日租/底线)" width="180" align="center">
        <template #default="scope">
          <span style="color: #E6A23C; font-weight: bold;">¥{{ scope.row.dailyRent || 0 }} / ¥{{ scope.row.minRent || 0 }}</span>
        </template>
      </el-table-column>

      <el-table-column label="操作" width="220" fixed="right">
        <template #default="scope">
          <el-button
              size="small"
              style="white-space: nowrap;"
              @click="$router.push(`/teacher/device/${scope.row.id}`)"
          >
            🔍 查看/编辑
          </el-button>

          <el-button
              size="small"
              :type="scope.row.status === 'NORMAL' ? 'danger' : 'info'"
              plain
              :disabled="scope.row.status === 'RENTING' || scope.row.status === 'LOST'"
              @click="toggleShareable(scope.row)"
          >
            {{ scope.row.status === 'NORMAL' ? '🚫 设为不外借' : (scope.row.status === 'PRIVATE' ? '🌐 允许外借' : '🔒 状态锁定') }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-empty v-else description="您名下暂无登记的科研资产" />

    <div style="display: flex; justify-content: center; margin-top: 20px;" v-if="myDevices.length > 0">
      <el-pagination background layout="prev, pager, next" :total="totalRecords" :page-size="10" v-model:current-page="currentPage" @current-change="loadMyDevices" />
    </div>

    <el-dialog v-model="showPurchaseModal" title="🛒 申请经费购买新仪器" width="500px">
      <el-form :model="purForm" label-width="auto">
        <el-form-item label="拟购名称" required><el-input v-model="purForm.deviceName" placeholder="如：电子天平" /></el-form-item>
        <el-form-item label="项目编号" required><el-input v-model="purForm.projectId" placeholder="填写支撑此采购的项目号" /></el-form-item>
        <el-form-item label="拟购总价(元)" required><el-input-number v-model="purForm.price" :min="0" style="width: 100%" /></el-form-item>
        <el-form-item label="申购理由"><el-input type="textarea" v-model="purForm.remark" rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showPurchaseModal = false">取消</el-button>
        <el-button type="primary" :loading="loading" @click="submitPurchase">提交申购</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showDeviceModal" title="➕ 录入自有科研资产" width="550px">
      <el-form :model="deviceForm" label-width="auto">
        <el-form-item label="资产名称" required><el-input v-model="deviceForm.name" placeholder="如：离心机" /></el-form-item>
        <el-form-item label="型号规格"><el-input v-model="deviceForm.model" placeholder="如：TG16-WS" /></el-form-item>
        <el-form-item label="一物一码" required><el-input v-model="deviceForm.qrCode" placeholder="如 LAB-001" /></el-form-item>
        <el-form-item label="存放位置"><el-input v-model="deviceForm.location" placeholder="如：物理楼201" /></el-form-item>
        <el-form-item label="设备原值(元)" required><el-input-number v-model="deviceForm.price" :min="0" :precision="2" style="width: 100%" placeholder="必填" /></el-form-item>
        <el-row :gutter="20">
          <el-col :span="12"><el-form-item label="参考日租(元)"><el-input-number v-model="deviceForm.dailyRent" :min="0" :precision="2" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="起租底价(元)"><el-input-number v-model="deviceForm.minRent" :min="0" :precision="2" style="width: 100%" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="详细描述"><el-input type="textarea" v-model="deviceForm.description" rows="2" placeholder="填写该设备的详细参数或使用注意事项..." /></el-form-item>
        <el-form-item label="设备实景图">
          <input type="file" accept="image/*" @change="handleFileChange" style="width: 100%">
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDeviceModal = false">取消</el-button>
        <el-button type="primary" :loading="loading" @click="submitDevice">确认保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { onMounted, reactive, ref } from "vue";
import request from '../../utils/request';
import axios from 'axios';
import { ElMessage } from 'element-plus';

const myDevices = ref([])
const loading = ref(false)
const currentPage = ref(1)
const totalRecords = ref(0)

const showPurchaseModal = ref(false)
const showDeviceModal = ref(false)
const selectedFile = ref(null) // 移除了废弃的 isEdit

const purForm = reactive({ deviceName: '', projectId: '', price: 0, remark: '' })
const deviceForm = reactive({ name: '', model: '', qrCode: '', location: '', description: '', imageUrl: '', dailyRent: 0, minRent: 0, price: 0 })

const loadMyDevices = async (page = 1) => {
  currentPage.value = page
  const user = JSON.parse(localStorage.getItem('user'))
  const res = await request.get(`/device/page?pageNum=${page}&pageSize=10&ownerId=${user.id}`)
  if (res.code === 200) {
    myDevices.value = res.data.records
    totalRecords.value = res.data.total || 0
  }
}

const toggleShareable = async (device) => {
  const res = await request.post(`/device/toggleShareable?id=${device.id}`)
  ElMessage.success(res.msg)
  if (res.code === 200) loadMyDevices(currentPage.value)
}

const submitPurchase = async () => {
  if (!purForm.deviceName || !purForm.projectId || purForm.price <= 0) {
    return ElMessage.warning("请完整填写拟购名称、项目编号及金额！")
  }
  loading.value = true
  try {
    const res = await request.post('/purchase/applyPurchase', purForm)
    ElMessage.success(res.msg)
    if (res.code === 200) {
      showPurchaseModal.value = false
      loadMyDevices(currentPage.value)
    }
  } finally { loading.value = false }
}

const submitDevice = async () => {
  if (!deviceForm.name || !deviceForm.qrCode) {
    return ElMessage.warning("名称和UID为必填项！")
  }
  loading.value = true
  try {
    let finalImgUrl = deviceForm.imageUrl
    if (selectedFile.value) {
      const fd = new FormData()
      fd.append('file', selectedFile.value)
      const upRes = await request.post('/file/upload', fd, { headers: { 'Content-Type': 'multipart/form-data' }})
      if (upRes.code === 200) finalImgUrl = upRes.data
    }

    // ✨ 彻底简化：只保留新增接口
    const payload = { ...deviceForm, imageUrl: finalImgUrl }
    const res = await request.post('/device/add', payload)

    ElMessage.success(res.msg)
    if (res.code === 200) {
      showDeviceModal.value = false
      loadMyDevices(currentPage.value)
    }
  } catch (e) { console.error(e) } finally { loading.value = false }
}

const openAddModal = () => {
  selectedFile.value = null;
  // 清空表单准备录入新数据
  Object.assign(deviceForm, { name: '', model: '', qrCode: '', location: '', description: '', imageUrl: '', dailyRent: 0, minRent: 0, price: 0 })
  showDeviceModal.value = true
}

const exportMyDevices = async () => {
  try {
    ElMessage.info("正在生成资产台账...");
    const response = await axios.get('/api/device/export/my', { responseType: 'blob' });
    const blob = response.data;
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = "我的科研资产底账.xlsx";
    document.body.appendChild(a);
    a.click();
    window.URL.revokeObjectURL(url);
    ElMessage.success("导出成功！");
  } catch (e) { ElMessage.error("导出异常"); }
}

const handleFileChange = (e) => { if (e.target.files.length > 0) selectedFile.value = e.target.files[0] }

onMounted(() => loadMyDevices(1))
</script>