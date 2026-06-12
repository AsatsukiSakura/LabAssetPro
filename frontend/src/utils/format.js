// src/utils/format.js

// 1. 时间格式化函数 (保持不变)
export const formatDate = (dateString) => {
    if (!dateString) return '暂无时间'
    const date = new Date(dateString)
    const y = date.getFullYear()
    const m = String(date.getMonth() + 1).padStart(2, '0')
    const d = String(date.getDate()).padStart(2, '0')
    const hh = String(date.getHours()).padStart(2, '0')
    const mm = String(date.getMinutes()).padStart(2, '0')
    return `${y}-${m}-${d} ${hh}:${mm}`
}

// 2. 状态文本字典 (✨ 核心修改：加上 WAITING_START)
export const statusMap = {
    'PENDING_BORROW': '待出借人初审',
    'PENDING_ASSET_APPROVE': '待资产处终审',
    'WAITING_START': '已获批(待起租)', // ✨ 新增中间缓冲态
    'RENTING': '共享协作中',
    'RETURNED': '已归还结账',
    'OVERDUE': '逾期未归还',
    'PENDING_PURCHASE': '申购待批',
    'PURCHASE_APPROVED': '待到货验收',
    'PURCHASE_ARRIVED': '已建档入库',
    'REJECTED': '审批已拒绝',
    'ASSET_REJECTED': '资产处已驳回',
    'CANCELED': '已主动撤回',
    'LOST': '已挂失待处理',
    'DAMAGED': '已损坏待定损',
    'COMPENSATED': '赔偿已结案'

}

// 3. 状态转文本函数 (保持不变)
export const getStatusText = (status) => {
    return statusMap[status] || '未知状态'
}

// 4. 状态转颜色函数 (✨ 核心修改：为 WAITING_START 赋予主题蓝)
export const getStatusColor = (status) => {
    if (status === 'RENTING' || status === 'PURCHASE_APPROVED' || status === 'WAITING_START') return 'var(--primary)'
    if (status === 'RETURNED' || status === 'PURCHASE_ARRIVED' || status === 'COMPENSATED') return 'var(--success)'
    if (status === 'OVERDUE' || status === 'REJECTED' || status === 'ASSET_REJECTED' || status === 'LOST' || status==='DAMAGED') return 'var(--danger)'
    if (status === 'PENDING_BORROW' || status === 'PENDING_ASSET_APPROVE') return 'var(--warning)'
    return 'var(--text-main)'
}