import axios from 'axios'
import { ElMessage } from 'element-plus'

const service = axios.create({
  baseURL: '/api',
  timeout: 15000
})

// 请求拦截：携带 Token
service.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = 'Bearer ' + token
  }
  return config
})

const onLoginPage = () => location.pathname === '/login'

// 响应拦截：统一处理 {code, message, data}
service.interceptors.response.use(
  response => {
    const res = response.data
    if (res.code && res.code !== 200) {
      ElMessage.error(res.message || '请求失败')
      // 登录页的凭证错误不跳转，避免刷新页面丢失提示与输入
      if (res.code === 401 && !onLoginPage()) {
        localStorage.removeItem('token')
        location.href = '/login'
      }
      return Promise.reject(new Error(res.message || 'Error'))
    }
    return res
  },
  error => {
    const status = error.response?.status
    if (status === 401) {
      if (onLoginPage()) {
        ElMessage.error(error.response?.data?.message || '用户名或密码错误')
      } else {
        ElMessage.error('登录已过期，请重新登录')
        localStorage.removeItem('token')
        location.href = '/login'
      }
    } else if (status === 403) {
      ElMessage.error('没有权限访问该资源')
    } else {
      ElMessage.error(error.response?.data?.message || '网络异常，请稍后重试')
    }
    return Promise.reject(error)
  }
)

export default service
