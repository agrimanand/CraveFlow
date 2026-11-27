import axios from 'axios'

/**
 * Normalizes backend API base URL so it consistently targets /api
 * without duplicate or missing /api prefixes.
 */
function getApiBaseUrl(): string {
  const envUrl = import.meta.env.VITE_API_BASE_URL
  if (!envUrl) {
    return '/api'
  }
  const trimmed = envUrl.trim().replace(/\/+$/, '')
  if (trimmed.endsWith('/api')) {
    return trimmed
  }
  return `${trimmed}/api`
}

export const apiClient = axios.create({
  baseURL: getApiBaseUrl(),
  timeout: 60000,
  headers: {
    'Content-Type': 'application/json',
  },
})

// Request interceptor for auth tokens
apiClient.interceptors.request.use((config) => {
  const token = localStorage.getItem('craveflow_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// Response interceptor for error handling
apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    // Friendly messaging for cold start timeouts and network errors
    if (error.code === 'ECONNABORTED' || error.message?.toLowerCase().includes('timeout')) {
      const timeoutMsg = 'The server is waking up from idle (cold start). Please wait a few seconds and try again.'
      if (error.response?.data) {
        error.response.data.message = timeoutMsg
      } else {
        error.response = {
          data: { message: timeoutMsg },
          status: 504,
          statusText: 'Gateway Timeout',
          headers: {},
          config: error.config,
        }
      }
    } else if (!error.response && error.message === 'Network Error') {
      const networkMsg = 'Unable to connect to the server. Please check your internet connection or try again shortly.'
      error.response = {
        data: { message: networkMsg },
        status: 503,
        statusText: 'Service Unavailable',
        headers: {},
        config: error.config,
      }
    }

    const isAuthRequired =
      error.response?.status === 401 ||
      (error.response?.status === 403 &&
        (typeof error.response?.data?.message === 'string' &&
          error.response.data.message.toLowerCase().includes('authentication required')))

    if (isAuthRequired) {
      // Token expired or invalid: purge stale credentials
      localStorage.removeItem('craveflow_token')
      localStorage.removeItem('craveflow_user')
      delete apiClient.defaults.headers.common['Authorization']

      if (typeof window !== 'undefined') {
        window.dispatchEvent(new CustomEvent('craveflow:logout'))
        const currentPath = window.location.pathname
        const isProtectedRoute = [
          '/checkout',
          '/orders',
          '/profile',
          '/restaurant-dashboard',
          '/delivery-dashboard',
          '/admin',
        ].some((route) => currentPath.startsWith(route))

        if (isProtectedRoute && currentPath !== '/login' && currentPath !== '/register') {
          window.location.href = `/login?redirect=${encodeURIComponent(currentPath)}`
        }
      }
    }
    return Promise.reject(error)
  }
)
