import { useState } from 'react'
import { NavLink, Outlet, useNavigate } from 'react-router'
import { useAuth } from '../../context/authContext'

const links = [
  { to: '/dashboard', label: 'Dashboard', roles: ['ADMIN', 'STAFF'] },
  { to: '/products', label: 'Products', roles: ['ADMIN', 'STAFF'] },
  { to: '/categories', label: 'Categories', roles: ['ADMIN', 'STAFF'] },
  { to: '/inventory', label: 'Inventory', roles: ['ADMIN', 'STAFF'] },
  { to: '/customers', label: 'Customers', roles: ['ADMIN', 'STAFF'] },
  { to: '/orders', label: 'Orders', roles: ['ADMIN', 'STAFF'] },
]

export default function AppLayout() {
  const [open, setOpen] = useState(false)
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const role = user?.roleName?.toUpperCase()

  const handleLogout = () => {
    logout()
    navigate('/login', { replace: true })
  }

  return (
    <div className="min-h-screen bg-slate-100">
      <aside className={`fixed inset-y-0 left-0 z-40 w-64 transform bg-slate-950 text-white transition lg:translate-x-0 ${open ? 'translate-x-0' : '-translate-x-full'}`}>
        <div className="flex h-20 items-center border-b border-white/10 px-6">
          <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-teal-500 font-bold">S</div>
          <div className="ml-3">
            <div className="font-semibold">StockFlow</div>
            <div className="text-xs text-slate-400">Inventory system</div>
          </div>
        </div>
        <nav className="space-y-1 p-4">
          {links.filter((link) => link.roles.includes(role)).map((link) => (
            <NavLink
              key={link.to}
              to={link.to}
              onClick={() => setOpen(false)}
              className={({ isActive }) =>
                `block rounded-lg px-4 py-3 text-sm font-medium transition ${
                  isActive ? 'bg-teal-500 text-white' : 'text-slate-300 hover:bg-white/10 hover:text-white'
                }`
              }
            >
              {link.label}
            </NavLink>
          ))}
        </nav>
      </aside>

      {open && <button aria-label="Close navigation" className="fixed inset-0 z-30 bg-slate-950/50 lg:hidden" onClick={() => setOpen(false)} />}

      <div className="lg:pl-64">
        <header className="sticky top-0 z-20 flex h-16 items-center justify-between border-b border-slate-200 bg-white px-4 shadow-sm sm:px-6">
          <button className="rounded-lg p-2 text-slate-600 hover:bg-slate-100 lg:hidden" onClick={() => setOpen(true)} aria-label="Open navigation">☰</button>
          <div className="hidden text-sm text-slate-500 sm:block">Inventory & order management</div>
          <div className="flex items-center gap-3">
            <div className="text-right">
              <div className="text-sm font-medium text-slate-800">{user?.username}</div>
              <div className="text-xs text-slate-500">{role}</div>
            </div>
            <button onClick={handleLogout} className="rounded-lg border border-slate-300 px-3 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50">Logout</button>
          </div>
        </header>
        <main className="p-4 sm:p-6 lg:p-8">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
