/* eslint-disable react-hooks/set-state-in-effect */
import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { useAuth } from '../../context/authContext'
import { categoryService } from '../../services/categoryService'
import { customerService } from '../../services/customerService'
import { orderService } from '../../services/orderService'
import { productService } from '../../services/productService'
import { getApiErrorMessage } from '../../utils/apiError'
import { formatCurrency, formatDate } from '../../utils/format'
import { Button, ErrorMessage, LoadingSpinner, PageHeader, StatusBadge } from '../../components/common/Ui'

export default function Dashboard() {
  const { isAdmin } = useAuth()
  const [data, setData] = useState({ products: [], categories: [], customers: [], orders: [] })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const load = async () => {
    setLoading(true)
    setError('')
    try {
      const [products, categories, customers, orders] = await Promise.all([
        productService.list(),
        categoryService.list(),
        customerService.list(),
        orderService.list(),
      ])
      setData({
        products: products.data,
        categories: categories.data,
        customers: customers.data,
        orders: orders.data,
      })
    } catch (requestError) {
      setError(getApiErrorMessage(requestError))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { load() }, [])

  const lowStock = data.products.filter(
    (product) => product.isActive !== false &&
      Number(product.stockQuantity) <= Number(product.reorderLevel ?? 0),
  )
  const recentOrders = [...data.orders]
    .sort((a, b) => new Date(b.orderDate || 0) - new Date(a.orderDate || 0))
    .slice(0, 5)

  return (
    <>
      <PageHeader title="Dashboard" description="A live overview of your inventory and orders." />
      {error && <ErrorMessage message={error} onRetry={load} />}
      {loading ? <LoadingSpinner label="Loading dashboard..." /> : (
        <>
          <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <StatCard label="Products" value={data.products.length} to="/products" />
            <StatCard label="Categories" value={data.categories.length} to="/categories" />
            <StatCard label="Customers" value={data.customers.length} to="/customers" />
            <StatCard label="Orders" value={data.orders.length} to="/orders" />
          </div>
          <div className="mt-6 grid gap-6 xl:grid-cols-2">
            <Panel title="Low stock products" subtitle={`${lowStock.length} product${lowStock.length === 1 ? '' : 's'} need attention`}>
              {lowStock.length ? lowStock.slice(0, 6).map((product) => (
                <Link key={product.productId} to={`/products/${product.productId}`} className="flex items-center justify-between border-b border-slate-100 py-3 last:border-0">
                  <div><div className="font-medium text-slate-800">{product.productName}</div><div className="text-xs text-slate-500">{product.productCode}</div></div>
                  <span className="text-sm font-semibold text-rose-600">{product.stockQuantity} in stock</span>
                </Link>
              )) : <p className="py-6 text-sm text-slate-500">No active products are at or below their reorder level.</p>}
            </Panel>
            <Panel title="Recent orders" subtitle="Latest orders returned by the backend">
              {recentOrders.length ? recentOrders.map((order) => (
                <Link key={order.orderId} to={`/orders/${order.orderId}`} className="flex items-center justify-between border-b border-slate-100 py-3 last:border-0">
                  <div><div className="font-medium text-slate-800">{order.orderNumber}</div><div className="text-xs text-slate-500">{formatDate(order.orderDate)}</div></div>
                  <div className="text-right"><StatusBadge value={order.status} /><div className="mt-1 text-xs font-medium text-slate-600">{formatCurrency(order.totalAmount)}</div></div>
                </Link>
              )) : <p className="py-6 text-sm text-slate-500">No orders have been created yet.</p>}
            </Panel>
          </div>
          <div className="mt-6 flex flex-wrap gap-3">
            <Link to="/orders/create"><Button>Create order</Button></Link>
            {isAdmin && <Link to="/products"><Button variant="secondary">Manage products</Button></Link>}
            <Link to="/inventory"><Button variant="secondary">View inventory</Button></Link>
          </div>
        </>
      )}
    </>
  )
}

function StatCard({ label, value, to }) {
  return (
    <Link to={to} className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm transition hover:-translate-y-0.5 hover:shadow-md">
      <p className="text-sm font-medium text-slate-500">{label}</p>
      <p className="mt-2 text-3xl font-semibold text-slate-950">{value}</p>
    </Link>
  )
}

function Panel({ title, subtitle, children }) {
  return (
    <section className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
      <h2 className="font-semibold text-slate-900">{title}</h2>
      <p className="mt-1 text-xs text-slate-500">{subtitle}</p>
      <div className="mt-4">{children}</div>
    </section>
  )
}
