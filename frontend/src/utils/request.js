// src/utils/request.js
import axios from 'axios'
import { ElMessage } from 'element-plus'

const request = axios.create({
    baseURL: '/api',
    timeout: 10000
})

request.interceptors.request.use(
    config => {
        const token = localStorage.getItem('satoken')
        if (token) config.headers['satoken'] = token
        return config
    },
    error => Promise.reject(error)
)

request.interceptors.response.use(
    response => {
        const res = response.data
        if (res.code === 200 || res.code === 0) {
            return res
        }
        else if (res.code === 401) {
            ElMessage.warning(res.msg || "登录凭证已过期，请重新登录")
            localStorage.clear()
            setTimeout(() => { window.location.href = '/login' }, 1000)
            return Promise.reject(new Error(res.msg || 'Unauthorized'))
        }
        else if (res.code === 403) {
            ElMessage.error(res.msg || "权限不足，无法访问该功能")
            return Promise.reject(new Error(res.msg || 'Forbidden'))
        }
        else {
            ElMessage.error(res.msg || '业务处理失败')
            return Promise.reject(new Error(res.msg || 'Error'))
        }
    },
    error => {
        // 兼容处理：万一网关或代理层面返回了真实的 HTTP 401
        if (error.response && error.response.status === 401) {
            ElMessage.warning("登录凭证已过期，请重新登录")
            localStorage.clear()
            setTimeout(() => { window.location.href = '/login' }, 1000)
        } else {
            ElMessage.error("网络异常或服务器未响应")
        }
        return Promise.reject(error)
    }
)

export default request