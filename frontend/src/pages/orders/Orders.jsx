/* eslint-disable react-hooks/set-state-in-effect */
import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router'
import { orderService } from '../../services/orderService'
import { getApiErrorMessage } from '../../utils/apiError'
import { formatCurrency, formatDate } from '../../utils/format'
import { Button, ConfirmationModal, EmptyState, ErrorMessage, LoadingSpinner, PageHeader, StatusBadge, Toast } from '../../components/common/Ui'

export default function Orders() {
  const [orders, setOrders] = useState([])
  const [status, setStatus] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [confirm, setConfirm] = useState(null)
  const [busy, setBusy] = useState(false)
  const [toast, setToast] = useState(null)

  const load = useCallback(async (selectedStatus = status) => {
    setLoading(true)
    setError('')
    try {
      const response = await orderService.list(selectedStatus || undefined)
      setOrders(response.data)
    } catch (requestError) {
      setError(getApiErrorMessage(requestError))
    } finally {
      setLoading(false)
    }
  }, [status])

  useEffect(() => { load() }, [load])

  const filter = (event) => {
    const value = event.target.value
    setStatus(value)
  }

  const cancel = async () => {
    setBusy(true)
    try {
      await orderService.cancel(confirm.orderId)
      setConfirm(null)
      setToast({ message: 'Order cancelled and eligible stock restored.', type: 'success' })
      await load()
    } catch (requestError) {
      setToast({ message: getApiErrorMessage(requestError), type: 'error' })
    } finally {
      setBusy(false)
    }
  }

  return (
    <>
      <PageHeader title="Orders" description="Create, review and cancel eligible orders." actions={<Link to="/orders/create"><Button>Create order</Button></Link>} />
      <div className="mb-5 flex items-center gap-3">
        <label className="text-sm font-medium text-slate-700">Status</label>
        <select value={status} onChange={filter} className="rounded-lg border border-slate-300 px-3 py-2 text-sm">
          <option value="">All statuses</option>
          <option value="PENDING">PENDING</option>
          <option value="CONFIRMED">CONFIRMED</option>
          <option value="CANCELLED">CANCELLED</option>
        </select>
      </div>
      {error && <ErrorMessage message={error} onRetry={() => load()} />}
      {loading ? <LoadingSpinner /> : orders.length ? (
        <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white shadow-sm">
          <table className="min-w-[860px] w-full text-sm">
            <thead className="bg-slate-50 text-left text-xs uppercase text-slate-500"><tr><th className="px-5 py-3">Order</th><th className="px-5 py-3">Customer</th><th className="px-5 py-3">Date</th><th className="px-5 py-3">Total</th><th className="px-5 py-3">Status</th><th className="px-5 py-3 text-right">Actions</th></tr></thead>
            <tbody>{orders.map((order) => (
              <tr key={order.orderId} className="border-t border-slate-100">
                <td className="px-5 py-4"><Link to={`/orders/${order.orderId}`} className="font-medium text-teal-700 hover:underline">{order.orderNumber}</Link></td>
                <td className="px-5 py-4">{order.customerName}</td>
                <td className="px-5 py-4 text-slate-500">{formatDate(order.orderDate)}</td>
                <td className="px-5 py-4 font-medium">{formatCurrency(order.totalAmount)}</td>
                <td className="px-5 py-4"><StatusBadge value={order.status} /></td>
                <td className="px-5 py-4 text-right">
                  {order.status !== 'CANCELLED' && <Button variant="ghost" className="text-rose-600" onClick={() => setConfirm(order)}>Cancel</Button>}
                </td>
              </tr>
            ))}</tbody>
          </table>
        </div>
      ) : <EmptyState title="No orders found" description="Create an order or change the status filter." />}
      <ConfirmationModal open={Boolean(confirm)} title="Cancel order?" description="The backend will cancel only eligible orders and restore stock once." confirmLabel="Cancel order" danger busy={busy} onConfirm={cancel} onClose={() => setConfirm(null)} />
      <Toast message={toast?.message} type={toast?.type} onClose={() => setToast(null)} />
    </>
  )
}
