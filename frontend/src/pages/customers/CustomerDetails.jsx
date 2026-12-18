import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router'
import { customerService } from '../../services/customerService'
import { orderService } from '../../services/orderService'
import { getApiErrorMessage } from '../../utils/apiError'
import { formatCurrency, formatDate } from '../../utils/format'
import { Button, ErrorMessage, LoadingSpinner, PageHeader, StatusBadge } from '../../components/common/Ui'

export default function CustomerDetails() {
  const { id } = useParams()
  const [customer, setCustomer] = useState(null)
  const [orders, setOrders] = useState([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    Promise.all([customerService.getById(id), orderService.byCustomer(id)])
      .then(([customerResponse, orderResponse]) => {
        setCustomer(customerResponse.data)
        setOrders(orderResponse.data)
      })
      .catch((requestError) => setError(getApiErrorMessage(requestError)))
      .finally(() => setLoading(false))
  }, [id])

  if (loading) return <LoadingSpinner />
  if (error) return <ErrorMessage message={error} />
  if (!customer) return null

  return (
    <>
      <PageHeader title={customer.customerName} description="Customer details and order history" actions={<Link to="/customers"><Button variant="secondary">Back to customers</Button></Link>} />
      <div className="grid gap-6 lg:grid-cols-3">
        <section className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm"><h2 className="font-semibold">Contact information</h2><dl className="mt-5 space-y-4"><Detail label="Email" value={customer.email || '—'} /><Detail label="Phone" value={customer.phone || '—'} /><Detail label="Address" value={customer.address || '—'} /><Detail label="Created" value={formatDate(customer.createdAt)} /></dl></section>
        <section className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm lg:col-span-2"><h2 className="font-semibold">Order history</h2>{orders.length ? <div className="mt-4 space-y-3">{orders.map((order) => <Link key={order.orderId} to={`/orders/${order.orderId}`} className="flex items-center justify-between rounded-lg border border-slate-200 p-4 hover:bg-slate-50"><div><div className="font-medium">{order.orderNumber}</div><div className="text-xs text-slate-500">{formatDate(order.orderDate)}</div></div><div className="text-right"><StatusBadge value={order.status} /><div className="mt-1 text-xs font-medium">{formatCurrency(order.totalAmount)}</div></div></Link>)}</div> : <p className="mt-4 text-sm text-slate-500">No orders for this customer.</p>}</section>
      </div>
    </>
  )
}

function Detail({ label, value }) {
  return <div><dt className="text-xs uppercase text-slate-500">{label}</dt><dd className="mt-1 text-sm text-slate-800">{value}</dd></div>
}
