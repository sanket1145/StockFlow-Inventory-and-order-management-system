import { Link } from 'react-router'
import { Button } from '../components/common/Ui'

export default function NotFound() {
  return (
    <main className="flex min-h-screen items-center justify-center bg-slate-100 p-6">
      <div className="text-center">
        <p className="text-6xl font-semibold text-teal-600">404</p>
        <h1 className="mt-4 text-2xl font-semibold text-slate-900">Page not found</h1>
        <p className="mt-2 text-slate-500">The requested StockFlow page does not exist.</p>
        <Link to="/dashboard"><Button className="mt-6">Go to dashboard</Button></Link>
      </div>
    </main>
  )
}
