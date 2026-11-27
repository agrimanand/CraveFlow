import React, { createContext, useContext, useState, useEffect } from 'react'
import type { User } from '@/types'
import { apiClient } from '@/api/client'

interface AuthContextType {
  user: User | null
  token: string | null
  login: (userData: User, token: string) => void
  logout: () => void
}

const AuthContext = createContext<AuthContextType | undefined>(undefined)

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<User | null>(() => {
    try {
      const stored = localStorage.getItem('craveflow_user')
      return stored ? JSON.parse(stored) : null
    } catch {
      return null
    }
  })
  const [token, setToken] = useState<string | null>(() => {
    const stored = localStorage.getItem('craveflow_token')
    if (stored) {
      apiClient.defaults.headers.common['Authorization'] = `Bearer ${stored}`
    }
    return stored
  })

  useEffect(() => {
    const handleExternalLogout = () => {
      setUser(null)
      setToken(null)
      delete apiClient.defaults.headers.common['Authorization']
    }

    window.addEventListener('craveflow:logout', handleExternalLogout)
    return () => window.removeEventListener('craveflow:logout', handleExternalLogout)
  }, [])

  const login = (userData: User, newToken: string) => {
    setUser(userData)
    setToken(newToken)
    localStorage.setItem('craveflow_user', JSON.stringify(userData))
    localStorage.setItem('craveflow_token', newToken)
    apiClient.defaults.headers.common['Authorization'] = `Bearer ${newToken}`
  }

  const logout = () => {
    setUser(null)
    setToken(null)
    localStorage.removeItem('craveflow_user')
    localStorage.removeItem('craveflow_token')
    delete apiClient.defaults.headers.common['Authorization']
  }

  return (
    <AuthContext.Provider value={{ user, token, login, logout }}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth() {
  const context = useContext(AuthContext)
  if (context === undefined) {
    throw new Error('useAuth must be used within an AuthProvider')
  }
  return context
}
