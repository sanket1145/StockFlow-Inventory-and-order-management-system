import { useState } from 'react'
import { Navigate, useLocation, useNavigate } from 'react-router'
import { useAuth } from '../../context/authContext'
import { getApiErrorMessage } from '../../utils/apiError'
import { Button, ErrorMessage, FormInput } from '../../components/common/Ui'

export default function Login() {
  const { isAuthenticated, login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [form, setForm] = useState({ username: '', password: '' })
  const [showPassword, setShowPassword] = useState(false)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  if (isAuthenticated) return <Navigate to="/dashboard" replace />

  const submit = async (event) => {
    event.preventDefault()
    setError('')
    if (!form.username.trim() || !form.password) {
      setError('Enter your username or email and password.')
      return
    }
    setBusy(true)
    try {
      await login({ username: form.username.trim(), password: form.password })
      navigate(location.state?.from || '/dashboard', { replace: true })
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, 'Login failed.'))
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="grid min-h-screen bg-slate-950 lg:grid-cols-2">
      <div className="hidden flex-col justify-between bg-slate-950 p-12 text-white lg:flex">
        <div className="flex items-center gap-3">
          <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-teal-500 text-xl font-bold">S</div>
          <span className="text-xl font-semibold">StockFlow</span>
        </div>
        <div className="max-w-lg">
          <p className="text-sm font-semibold uppercase tracking-[0.2em] text-teal-400">Inventory made clear</p>
          <h1 className="mt-4 text-4xl font-semibold leading-tight">Manage products, stock and customer orders from one workspace.</h1>
          <p className="mt-5 text-slate-400">Secure, role-based access for your inventory team.</p>
        </div>
        <p className="text-xs text-slate-500">StockFlow Backend · Secure JWT access</p>
      </div>
      <main className="flex items-center justify-center bg-slate-100 p-6">
        <div className="w-full max-w-md rounded-2xl bg-white p-8 shadow-xl">
          <div className="mb-8 lg:hidden">
            <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-teal-600 text-xl font-bold text-white">S</div>
          </div>
          <h2 className="text-2xl font-semibold text-slate-950">Welcome back</h2>
          <p className="mt-2 text-sm text-slate-500">Sign in with your username or email.</p>
          <form className="mt-7 space-y-5" onSubmit={submit}>
            <ErrorMessage message={error} />
            <FormInput
              label="Username or email"
              value={form.username}
              onChange={(event) => setForm({ ...form, username: event.target.value })}
              autoComplete="username"
              placeholder="admin@example.com"
            />
            <div>
              <FormInput
                label="Password"
                type={showPassword ? 'text' : 'password'}
                value={form.password}
                onChange={(event) => setForm({ ...form, password: event.target.value })}
                autoComplete="current-password"
                placeholder="Enter your password"
              />
              <button type="button" onClick={() => setShowPassword(!showPassword)} className="mt-2 text-sm font-medium text-teal-700">
                {showPassword ? 'Hide password' : 'Show password'}
              </button>
            </div>
            <Button type="submit" className="w-full" disabled={busy}>
              {busy ? 'Signing in...' : 'Sign in'}
            </Button>
          </form>
        </div>
      </main>
    </div>
  )
}
