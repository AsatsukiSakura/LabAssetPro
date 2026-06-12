<template>
  <el-card shadow="never">
    <template #header>
      <div style="display: flex; justify-content: space-between; align-items: center;">
        <span style="font-weight: bold; font-size: 16px;">👥 系统账号管理</span>
        <div>
          <el-button type="success" plain @click="exportUsers" style="margin-right: 10px;">⬇️ 导出账号清单</el-button>
          <el-button type="primary" icon="Plus" @click="showAddModal = true">新增账号</el-button>
        </div>
      </div>
    </template>

    <el-table :data="userList" border stripe v-loading="tableLoading" style="width: 100%">
      <el-table-column prop="username" label="工号/账号" width="150" />
      <el-table-column prop="realName" label="姓名" width="120">
        <template #default="scope">{{ scope.row.realName || '-' }}</template>
      </el-table-column>
      <el-table-column prop="phone" label="联系电话" width="150">
        <template #default="scope">{{ scope.row.phone || '-' }}</template>
      </el-table-column>
      <el-table-column label="角色" width="150">
        <template #default="scope">
          <el-tag>{{ scope.row.roleDesc }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="科研积分" width="100" align="center">
        <template #default="scope">
          <el-tag :type="scope.row.points >= 0 ? 'success' : 'danger'" size="small">
            💎 {{ scope.row.points || 0 }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="密保邮箱" min-width="180">
        <template #default="scope">{{ scope.row.email || '未绑定' }}</template>
      </el-table-column>
      <el-table-column label="状态" width="100" align="center">
        <template #default="scope">
          <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'">
            {{ scope.row.status === 1 ? '正常' : '已停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200" fixed="right" align="center">
        <template #default="scope">
          <el-popconfirm :title="scope.row.status === 1 ? '确定要停用该账号吗？' : '确定要解冻该账号吗？'" @confirm="toggleUserStatus(scope.row)">
            <template #reference>
              <el-button size="small" :type="scope.row.status === 1 ? 'warning' : 'success'">
                {{ scope.row.status === 1 ? '停用' : '解冻' }}
              </el-button>
            </template>
          </el-popconfirm>
          <el-popconfirm title="确认重置该用户密码为123456吗？" @confirm="resetUserPassword(scope.row)">
            <template #reference>
              <el-button size="small" type="danger">重置密码</el-button>
            </template>
          </el-popconfirm>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="showAddModal" title="新增系统账号" width="500px">
      <el-alert title="新账号的默认初始密码统一为 123456" type="info" show-icon style="margin-bottom: 20px;" />
      <el-form :model="formData" label-width="auto">
        <el-form-item label="教职工号" required><el-input v-model="formData.username" /></el-form-item>
        <el-form-item label="真实姓名"><el-input v-model="formData.realName" /></el-form-item>
        <el-form-item label="联系电话"><el-input v-model="formData.phone" /></el-form-item>
        <el-form-item label="账号角色" required>
          <el-select v-model="formData.role" style="width: 100%">
            <el-option label="科研教师 (TEACHER)" value="TEACHER" />
            <el-option label="资产处主任 (ASSET_ADMIN)" value="ASSET_ADMIN" />
            <el-option label="系统技术员 (SYS_ADMIN)" value="SYS_ADMIN" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAddModal = false">取消</el-button>
        <el-button type="primary" :loading="loading" @click="submitAddUser">创建账号</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import axios from 'axios'
import request from '../../utils/request'
import { ElMessage } from 'element-plus'

const userList = ref([])
const showAddModal = ref(false)
const loading = ref(false)
const tableLoading = ref(false)

const formData = reactive({
  username: '',
  realName: '',
  phone: '',
  role: 'TEACHER'
})

const loadUsers = async () => {
  tableLoading.value = true
  try {
    const res = await request.get('/user/list')
    if (res.code === 200) userList.value = res.data
  } catch (e) { console.error(e) } finally { tableLoading.value = false }
}

const submitAddUser = async () => {
  if (!formData.username || !formData.role) {
    ElMessage.warning("请输入账号和角色")
    return
  }
  loading.value = true
  try {
    const res = await request.post('/user/add', formData)
    ElMessage.success(res.msg)
    if (res.code === 200) {
      showAddModal.value = false
      formData.username = ''
      formData.realName = ''
      formData.phone = ''
      formData.role = 'TEACHER'
      loadUsers()
    }
  } finally {
    loading.value = false
  }
}

const toggleUserStatus = async (u) => {
  try {
    // ✅ 修复：改为 POST 请求
    const res = await request.post(`/user/toggleStatus?userId=${u.id}`)
    ElMessage.success(res.msg)
    if (res.code === 200) loadUsers()
  } catch (e) { console.error(e) }
}

const resetUserPassword = async (u) => {
  try {
    // ✅ 修复：改为 POST 请求，并将路径对齐后端的新命名 resetPwd
    const res = await request.post(`/user/resetPwd?userId=${u.id}`)
    ElMessage.success(res.msg)
  } catch (e) { console.error(e) }
}

const exportUsers = async () => {
  try {
    ElMessage.info("正在提取用户数据...");
    const response = await axios.get('/api/user/export/users', { responseType: 'blob' });
    const blob = response.data;
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url; a.download = "系统账号与权限清单.xlsx";
    document.body.appendChild(a); a.click(); window.URL.revokeObjectURL(url);
    ElMessage.success("导出成功！");
  } catch (e) { ElMessage.error("导出失败，请稍后重试"); }
}

onMounted(() => {
  loadUsers()
})
</script>