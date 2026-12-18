import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { customerService } from '../../services/customerService'
import { orderService } from '../../services/orderService'
import { productService } from '../../services/productService'
import { getApiErrorMessage } from '../../utils/apiError'
import { formatCurrency } from '../../utils/format'
import { Button, ErrorMessage, LoadingSpinner, PageHeader, SelectInput } from '../../components/common/Ui'

export default function CreateOrder() {
  const navigate = useNavigate()
  const [customers, setCustomers] = useState([])
  const [products, setProducts] = useState([])
  const [customerId, setCustomerId] = useState('')
  const [status, setStatus] = useState('CONFIRMED')
  const [items, setItems] = useState([{ productId: '', quantity: 1 }])
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    Promise.all([customerService.list(), productService.list()])
      .then(([customerResponse, productResponse]) => {
        setCustomers(customerResponse.data)
        setProducts(productResponse.data.filter((product) => product.isActive !== false))
      })
      .catch((requestError) => setError(getApiErrorMessage(requestError)))
      .finally(() => setLoading(false))
  }, [])

  const updateItem = (index, field, value) => {
    setItems(items.map((item, itemIndex) => itemIndex === index ? { ...item, [field]: value } : item))
  }
  const removeItem = (index) => setItems(items.filter((_, itemIndex) => itemIndex !== index))
  const addItem = () => setItems([...items, { productId: '', quantity: 1 }])
  const selectedProduct = (productId) => products.find((product) => product.productId === Number(productId))
  const total = items.reduce((sum, item) => {
    const product = selectedProduct(item.productId)
    return sum + (product ? Number(product.price) * Number(item.quantity || 0) : 0)
  }, 0)

  const submit = async (event) => {
    event.preventDefault()
    setError('')
    if (!customerId) {
      setError('Select a customer.')
      return
    }
    if (items.some((item) => !item.productId || Number(item.quantity) <= 0)) {
      setError('Every item requires a product and a quantity greater than zero.')
      return
    }
    setBusy(true)
    try {
      const response = await orderService.create({
        customerId: Number(customerId),
        status,
        items: items.map((item) => ({ productId: Number(item.productId), quantity: Number(item.quantity) })),
      })
      navigate(`/orders/${response.data.orderId}`)
    } catch (requestError) {
      setError(getApiErrorMessage(requestError))
    } finally {
      setBusy(false)
    }
  }

  if (loading) return <LoadingSpinner />

  return (
    <>
      <PageHeader title="Create order" description="Select a customer and add products. The backend validates stock and totals." actions={<Link to="/orders"><Button variant="secondary">Back to orders</Button></Link>} />
      {error && <ErrorMessage message={error} />}
      <form onSubmit={submit} className="grid gap-6 lg:grid-cols-3">
        <section className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm lg:col-span-2">
          <h2 className="font-semibold">Order items</h2>
          <div className="mt-5 space-y-4">
            {items.map((item, index) => {
              const product = selectedProduct(item.productId)
              return (
                <div key={index} className="grid gap-3 rounded-lg border border-slate-200 p-4 sm:grid-cols-[1fr_120px_120px_auto] sm:items-end">
                  <SelectInput label="Product" value={item.productId} onChange={(event) => updateItem(index, 'productId', event.target.value)}>
                    <option value="">Select product</option>
                    {products.map((option) => <option key={option.productId} value={option.productId} disabled={items.some((other, otherIndex) => otherIndex !== index && Number(other.productId) === option.productId)}>{option.productName} · {option.stockQuantity} available</option>)}
                  </SelectInput>
                  <label className="block"><span className="mb-1.5 block text-sm font-medium text-slate-700">Quantity</span><input type="number" min="1" value={item.quantity} onChange={(event) => updateItem(index, 'quantity', event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5 text-sm" /></label>
                  <div><div className="text-xs text-slate-500">Line subtotal</div><div className="mt-2 font-semibold">{formatCurrency(product ? Number(product.price) * Number(item.quantity || 0) : 0)}</div></div>
                  <Button type="button" variant="ghost" className="text-rose-600" onClick={() => removeItem(index)} disabled={items.length === 1}>Remove</Button>
                </div>
              )
            })}
          </div>
          <Button type="button" variant="secondary" className="mt-4" onClick={addItem}>Add another product</Button>
        </section>
        <aside className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <h2 className="font-semibold">Order details</h2>
          <div className="mt-5 space-y-4">
            <SelectInput label="Customer" value={customerId} onChange={(event) => setCustomerId(event.target.value)}><option value="">Select customer</option>{customers.map((customer) => <option key={customer.customerId} value={customer.customerId}>{customer.customerName}</option>)}</SelectInput>
            <SelectInput label="Initial status" value={status} onChange={(event) => setStatus(event.target.value)}><option value="CONFIRMED">CONFIRMED</option><option value="PENDING">PENDING</option></SelectInput>
          </div>
          <div className="mt-6 border-t border-slate-200 pt-5">
            <div className="flex justify-between text-sm"><span className="text-slate-500">Estimated total</span><span className="text-xl font-semibold">{formatCurrency(total)}</span></div>
            <p className="mt-2 text-xs text-slate-500">The backend calculates the authoritative total and validates available stock.</p>
            <Button type="submit" className="mt-5 w-full" disabled={busy}>{busy ? 'Creating...' : 'Create order'}</Button>
          </div>
        </aside>
      </form>
    </>
  )
}
