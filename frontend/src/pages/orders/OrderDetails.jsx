/* eslint-disable react-hooks/set-state-in-effect */
import { useCallback, useEffect, useState } from 'react'
import { Link, useParams } from 'react-router'
import { orderService } from '../../services/orderService'
import { getApiErrorMessage } from '../../utils/apiError'
import { formatCurrency, formatDate } from '../../utils/format'
import { Button, ConfirmationModal, ErrorMessage, LoadingSpinner, PageHeader, StatusBadge, Toast } from '../../components/common/Ui'

export default function OrderDetails() {
  const { id } = useParams()
  const [order, setOrder] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [confirm, setConfirm] = useState(false)
  const [busy, setBusy] = useState(false)
  const [toast, setToast] = useState(null)

  const load = useCallback(() => {
    setLoading(true)
    orderService.getById(id)
      .then((response) => setOrder(response.data))
      .catch((requestError) => setError(getApiErrorMessage(requestError)))
      .finally(() => setLoading(false))
  }, [id])

  useEffect(() => { load() }, [load])

  const cancel = async () => {
    setBusy(true)
    try {
      const response = await orderService.cancel(id)
      setOrder(response.data)
      setConfirm(false)
      setToast({ message: 'Order cancelled.', type: 'success' })
    } catch (requestError) {
      setToast({ message: getApiErrorMessage(requestError), type: 'error' })
    } finally {
      setBusy(false)
    }
  }

  if (loading) return <LoadingSpinner />
  if (error) return <ErrorMessage message={error} />
  if (!order) return null

  return (
    <>
      <PageHeader title={order.orderNumber} description={`Created ${formatDate(order.orderDate)}`} actions={<><Link to="/orders"><Button variant="secondary">Back to orders</Button></Link>{order.status !== 'CANCELLED' && <Button variant="danger" onClick={() => setConfirm(true)}>Cancel order</Button>}</>} />
      <div className="grid gap-6 lg:grid-cols-3">
        <section className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm lg:col-span-2">
          <div className="flex items-center justify-between"><h2 className="font-semibold">Order items</h2><StatusBadge value={order.status} /></div>
          <div className="mt-5 overflow-x-auto"><table className="min-w-[580px] w-full text-sm"><thead className="text-left text-xs uppercase text-slate-500"><tr><th className="py-2">Product</th><th className="py-2">Quantity</th><th className="py-2">Unit price</th><th className="py-2 text-right">Subtotal</th></tr></thead><tbody>{order.items.map((item) => <tr key={item.orderItemId} className="border-t border-slate-100"><td className="py-4"><div className="font-medium">{item.productName}</div><div className="text-xs text-slate-500">{item.productCode}</div></td><td className="py-4">{item.quantity}</td><td className="py-4">{formatCurrency(item.unitPrice)}</td><td className="py-4 text-right font-medium">{formatCurrency(item.subtotal)}</td></tr>)}</tbody></table></div>
          <div className="mt-5 flex justify-end border-t border-slate-200 pt-5"><div className="text-right"><div className="text-sm text-slate-500">Order total</div><div className="text-2xl font-semibold">{formatCurrency(order.totalAmount)}</div></div></div>
        </section>
        <aside className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm"><h2 className="font-semibold">Order information</h2><dl className="mt-5 space-y-4"><Detail label="Customer" value={order.customerName} /><Detail label="Created by" value={order.createdByUsername} /><Detail label="Order date" value={formatDate(order.orderDate)} /><Detail label="Status" value={order.status} /></dl></aside>
      </div>
      <ConfirmationModal open={confirm} title="Cancel order?" description="Only eligible backend statuses can be cancelled. Stock restoration happens once in the backend." confirmLabel="Cancel order" danger busy={busy} onConfirm={cancel} onClose={() => setConfirm(false)} />
      <Toast message={toast?.message} type={toast?.type} onClose={() => setToast(null)} />
    </>
  )
}

function Detail({ label, value }) {
  return <div><dt className="text-xs uppercase text-slate-500">{label}</dt><dd className="mt-1 text-sm text-slate-800">{value ?? '—'}</dd></div>
}
