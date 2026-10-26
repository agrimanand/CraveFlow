import axios from 'axios'

/**
 * Pre-configured Axios instance for CraveFlow API.
 * Base URL and interceptors will be configured in later phases.
 */
export const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 10000,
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
    if (error.response?.status === 401 || error.response?.status === 403) {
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
