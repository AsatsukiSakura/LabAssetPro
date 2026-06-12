<template>
  <el-container style="height: 100vh;">
    <el-aside width="240px" style="background-color: #304156;">
      <div style="height: 60px; line-height: 60px; text-align: center; color: #fff; font-size: 18px; font-weight: bold; display: flex; align-items: center; justify-content: center; gap: 8px;">
        <el-icon><Monitor /></el-icon> LabAsset Pro
      </div>

      <el-menu
          :default-active="$route.path"
          router
          background-color="#304156"
          text-color="#bfcbd9"
          active-text-color="#409EFF"
          style="border-right: none;"
      >
        <template v-if="user.role === 'TEACHER'">
          <el-menu-item-group title="科研协作">
            <el-menu-item index="/teacher/hall"><el-icon><Monitor /></el-icon>共享大厅</el-menu-item>
            <el-menu-item index="/teacher/profile"><el-icon><User /></el-icon>个人主页</el-menu-item>
            <el-menu-item index="/teacher/devices"><el-icon><Box /></el-icon>我的资产</el-menu-item>
            <el-menu-item index="/teacher/records"><el-icon><Document /></el-icon>借入台账</el-menu-item>
            <el-menu-item index="/teacher/approvals"><el-icon><Bell /></el-icon>待办审批</el-menu-item>
          </el-menu-item-group>
        </template>

        <template v-else-if="user.role === 'ASSET_ADMIN'">
          <el-menu-item-group title="资产管理">
            <el-menu-item index="/asset/approval"><el-icon><EditPen /></el-icon>申购审批</el-menu-item>
            <el-menu-item index="/asset/active"><el-icon><Checked /></el-icon>入库台账</el-menu-item>
            <el-menu-item index="/teacher/profile"><el-icon><User /></el-icon>个人主页</el-menu-item>
            <el-menu-item index="/asset/records"><el-icon><List /></el-icon>流转监管</el-menu-item>
            <el-menu-item index="/asset/hall"><el-icon><Monitor /></el-icon>资产大厅</el-menu-item>
          </el-menu-item-group>
        </template>

        <template v-else-if="user.role === 'SYS_ADMIN'">
          <el-menu-item-group title="系统维护">
            <el-menu-item index="/sys/users"><el-icon><UserFilled /></el-icon>账号管理</el-menu-item>
            <el-menu-item index="/teacher/profile"><el-icon><User /></el-icon>个人主页</el-menu-item>
            <el-menu-item index="/sys/logs"><el-icon><Tickets /></el-icon>操作日志</el-menu-item>
            <el-menu-item index="/sys/backup"><el-icon><CopyDocument /></el-icon>数据容灾备份</el-menu-item>
          </el-menu-item-group>
        </template>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header style="background: #fff; box-shadow: 0 1px 4px rgba(0,21,41,.08); display: flex; justify-content: space-between; align-items: center; padding: 0 20px;">
        <div style="font-weight: bold; color: #606266;">管理工作台</div>
        <div style="display: flex; align-items: center; gap: 15px;">
          <el-tag v-if="user.role === 'TEACHER'" type="warning" effect="dark">💎 {{ user.points || 0 }} 积分</el-tag>
          <el-tag>{{ roleName }}</el-tag>

          <el-dropdown @command="handleDropdown">
            <span class="el-dropdown-link" style="cursor: pointer; display: flex; align-items: center; gap: 5px;">
              👤 {{ user.username }} <el-icon><arrow-down /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="password">修改密码</el-dropdown-item>
                <el-dropdown-item command="logout" divided>安全退出</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="page-container">
        <router-view />
      </el-main>
    </el-container>

    <el-dialog v-model="pwdModal.visible" title="修改登录密码" width="400px" destroy-on-close>
      <el-form :model="pwdModal" label-width="auto">
        <el-form-item label="原密码">
          <el-input v-model="pwdModal.oldPassword" type="password" placeholder="输入原密码" />
        </el-form-item>
        <el-form-item label="新密码">
          <el-input v-model="pwdModal.newPassword" type="password" placeholder="输入新密码" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pwdModal.visible = false">取消</el-button>
        <el-button type="primary" :loading="pwdModal.loading" @click="submitPasswordChange">确认修改</el-button>
      </template>
    </el-dialog>
  </el-container>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import request from '../utils/request'
import { ElMessage } from 'element-plus'

const router = useRouter()
const user = ref({})
const roleName = ref('临时访客')
const pwdModal = ref({ visible: false, loading: false, oldPassword: '', newPassword: '' })

// 🚀 新增：静默获取最新用户信息的函数
const loadFreshUserInfo = async (userId) => {
  try {
    const res = await request.get(`/user/info?id=${userId}`)
    if (res.code === 200 && res.data) {
      // 1. 更新当前组件的响应式状态，让顶部导航栏的积分立即触发响应式刷新
      user.value = res.data
      // 2. 同步更新 LocalStorage，确保用户按下 F5 刷新或跳转页面后，数据依然是最新的
      localStorage.setItem('user', JSON.stringify(res.data))
    }
  } catch (e) {
    console.error('静默刷新用户信息失败', e)
  }
}

onMounted(() => {
  const localUser = JSON.parse(localStorage.getItem('user'))
  if (localUser && localUser.id) {
    // 先用本地的陈旧缓存兜底，让界面瞬间渲染完成，提升用户体验
    user.value = localUser
    const roleMap = { 'SYS_ADMIN': '技术运维部', 'ASSET_ADMIN': '资产处', 'TEACHER': '科研教师' }
    roleName.value = roleMap[localUser.role] || '临时访客'

    // 触发静默刷新，拉取后端最新的积分、角色等核心数据
    loadFreshUserInfo(localUser.id)
  } else {
    router.push('/login')
  }
})

const handleDropdown = (command) => {
  if (command === 'logout') {
    localStorage.clear()
    router.push('/login')
    ElMessage.success('已安全退出')
  } else if (command === 'password') {
    pwdModal.value = { visible: true, loading: false, oldPassword: '', newPassword: '' }
  }
}

const submitPasswordChange = async () => {
  if (!pwdModal.value.oldPassword || !pwdModal.value.newPassword) return ElMessage.warning("请完整填写密码")
  pwdModal.value.loading = true
  try {
      const res = await request.post('/user/updatePwd', {
      oldPassword: pwdModal.value.oldPassword,
      newPassword: pwdModal.value.newPassword
    })
    ElMessage.success(res.msg || '密码修改成功，请重新登录')

    pwdModal.value.visible = false
    localStorage.clear()
    setTimeout(() => { router.push('/login') }, 1000)
  } finally { pwdModal.value.loading = false }
}
</script>