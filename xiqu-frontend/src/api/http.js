import axios from 'axios'

axios.defaults.baseURL = '/api'

const ACCESS_KEY = 'accessToken'
const REFRESH_KEY = 'refreshToken'

function getAccessToken() { return localStorage.getItem(ACCESS_KEY) }
function getRefreshToken() { return localStorage.getItem(REFRESH_KEY) }
function setAccessHeader(token) {
  if (token) axios.defaults.headers.common['Authorization'] = 'Bearer ' + token
  else delete axios.defaults.headers.common['Authorization']
}

// 初始化请求头（兼容旧 token 键）
const legacyToken = localStorage.getItem('token') || getAccessToken()
if (legacyToken) setAccessHeader(legacyToken)

let isRefreshing = false
let pendingRequests = []

axios.interceptors.request.use(
  (config) => {
    const t = getAccessToken()
    if (t) config.headers.Authorization = 'Bearer ' + t
    return config
  },
  (error) => Promise.reject(error)
)

axios.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config
    if (error.response?.status === 401 && !originalRequest._retry) {
      const refresh = getRefreshToken()
      if (!refresh) {
        forceLogout()
        return Promise.reject(error)
      }
      // 并发 401 时排队等第一个 refresh 完
      if (isRefreshing) {
        return new Promise((resolve) => {
          pendingRequests.push(() => resolve(axios(originalRequest)))
        })
      }
      originalRequest._retry = true
      isRefreshing = true
      try {
        const { data } = await axios.post('/user/refresh', { refreshToken: refresh })
        if (data.success && data.accessToken) {
          localStorage.setItem(ACCESS_KEY, data.accessToken)
          localStorage.setItem('token', data.accessToken) // 兼容旧键
          setAccessHeader(data.accessToken)
          pendingRequests.forEach((cb) => cb())
          pendingRequests = []
          return axios(originalRequest)
        }
        forceLogout()
      } catch (_) {
        forceLogout()
      } finally {
        isRefreshing = false
      }
    }
    return Promise.reject(error)
  }
)

function forceLogout() {
  clearAuthData()
  const path = window.location.pathname
  if (!path.includes('/login') && !path.includes('/register')) {
    window.location.href = '/login'
  }
}

export function saveAuthData(data) {
  if (!data) return
  const access = data.accessToken || data.token
  if (!access) return
  localStorage.setItem(ACCESS_KEY, access)
  localStorage.setItem('token', access)
  if (data.refreshToken) {
    localStorage.setItem(REFRESH_KEY, data.refreshToken)
  }
  const userInfo = data.userInfo || data.user || {}
  const safeUser = { ...userInfo }
  delete safeUser.password
  localStorage.setItem('userInfo', JSON.stringify(safeUser))
  const interests = data.interests || []
  localStorage.setItem('interests', JSON.stringify(interests))
  if (data.hasInterests === true || interests.length > 0) {
    localStorage.setItem('interestsConfigured', '1')
  } else {
    localStorage.removeItem('interestsConfigured')
  }
  setAccessHeader(access)
}

export function clearAuthData() {
  localStorage.removeItem(ACCESS_KEY)
  localStorage.removeItem(REFRESH_KEY)
  localStorage.removeItem('token')
  localStorage.removeItem('userInfo')
  localStorage.removeItem('interests')
  localStorage.removeItem('interestsConfigured')
  setAccessHeader(null)
}

export function needsInterestSetup(data) {
  if (data && typeof data.hasInterests === 'boolean') {
    return !data.hasInterests
  }
  const interests = data?.interests || []
  return interests.length === 0
}

export default axios
