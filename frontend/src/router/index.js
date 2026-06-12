import { createRouter, createWebHistory } from 'vue-router'
import MainLayout from '../layout/MainLayout.vue' // 引入骨架组件

const routes = [
    {
        path: '/',
        name: 'Index',
        component: () => import('../views/Index.vue')
    },
    {
        path: '/login',
        name: 'Login',
        component: () => import('../views/Login.vue')
    },
    {
        path: '/reset',
        name: 'Reset',
        component: () => import('../views/Reset.vue')
    },

    // 1. 👨‍🏫 科研教师路由组
    {
        path: '/teacher',
        component: MainLayout,
        redirect: '/teacher/hall', // 访问 /teacher 时默认重定向到共享大厅
        children: [
            { path: 'hall', component: () => import('../views/shared/DeviceHall.vue') },
            { path: 'profile', component: () => import('../views/shared/UserProfile.vue') }, // 抽离出来的共享个人中心
            { path: 'devices', component: () => import('../views/teacher/MyDevices.vue') },
            { path: 'records', component: () => import('../views/teacher/Records.vue') },
            { path: 'approvals', component: () => import('../views/teacher/Approvals.vue') },
            { path: 'device/:id', component: () => import('../views/shared/DeviceDetail.vue'), meta: { title: '设备详情' } },
        ]
    },

    // 2. 🏢 资产处路由组
    {
        path: '/asset',
        component: MainLayout,
        redirect: '/asset/approval',
        children: [
            { path: 'approval', component: () => import('../views/asset/AssetApproval.vue') },
            { path: 'active', component: () => import('../views/asset/AssetLedger.vue') },
            { path: 'records', component: () => import('../views/asset/AssetRecords.vue') },
            { path: 'hall', component: () => import('../views/shared/DeviceHall.vue') },
            { path: 'profile', component: () => import('../views/shared/UserProfile.vue') }, // 复用组件*/
            { path: 'device/:id', component: () => import('../views/shared/DeviceDetail.vue'), meta: { title: '设备详情' } },
        ]
    },

    // 3. ⚙️ 系统运维路由组
    {
        path: '/sys',
        component: MainLayout,
        redirect: '/sys/users',
        children: [
            { path: 'users', component: () => import('../views/sys/UserManagement.vue') },
            { path: 'logs', component: () => import('../views/sys/SystemLogs.vue') },
            { path: 'profile', component: () => import('../views/shared/UserProfile.vue') }, // 复用组件
            { path: 'backup', component: () => import('../views/sys/DataBackup.vue') },
        ]
    }
]

const router = createRouter({
    history: createWebHistory(),
    routes
})

router.beforeEach((to, from, next) => {
    const token = localStorage.getItem('satoken')
    const user = JSON.parse(localStorage.getItem('user') || '{}')
    const role = user.role || ''

    // 公开页：首页、登录、重置密码 — 无需登录
    if (to.path === '/' || to.path === '/login' || to.path === '/reset') {
        return next()
    }

    // 未登录
    if (!token) {
        return next('/login')
    }

    // 已登录但未激活（无邮箱）
    if (!user.email || user.email.trim() === '') {
        return next('/login')
    }

    // 角色 — 路由前缀访问控制
    const roleMap = {
        '/teacher': 'TEACHER',
        '/asset': 'ASSET_ADMIN',
        '/sys': 'SYS_ADMIN'
    }

    for (const [prefix, requiredRole] of Object.entries(roleMap)) {
        if (to.path.startsWith(prefix) && role !== requiredRole) {
            return next('/login')
        }
    }

    next()
})

export default router