import { useEffect, useState } from 'react'
import { AuthContext } from './AuthContext'
import { read, write } from '../services/api'

export default function AuthProvider({ children }) {
  const [profile, setProfile] = useState(null)
  const [loading, setLoading] = useState(true)
  const [sessionError, setSessionError] = useState('')
  const [googleEnabled, setGoogleEnabled] = useState(false)

  useEffect(() => {
    const controller = new AbortController()
    read('/status', {}, controller.signal)
      .then(status => setGoogleEnabled(status.googleEnabled))
      .catch(() => {})
    read('/me', {}, controller.signal)
      .then(setProfile)
      .catch(error => {
        if (error.status !== 401 && !controller.signal.aborted) setSessionError('Could not load your session.')
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false)
      })
    return () => controller.abort()
  }, [])

  async function signIn(path, values) {
    const account = await write('POST', path, values)
    setProfile(account)
    setSessionError('')
    return account
  }

  async function logout() {
    await write('POST', '/auth/logout')
    setProfile(null)
  }

  return <AuthContext.Provider value={{ profile, setProfile, loading, sessionError, googleEnabled, signIn, logout }}>
    {children}
  </AuthContext.Provider>
}
