import axios from 'axios'

const request = axios.create({
  baseURL: '/api',
  timeout: 10000
})

// 统一解包后端 Result<T> 响应体
request.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && body.code === 200) {
      return body.data
    }
    return Promise.reject(new Error(body?.message || '请求失败'))
  },
  (error) => {
    const message = error.response?.data?.message || error.message || '网络异常'
    return Promise.reject(new Error(message))
  }
)

export default request
