/* eslint-disable react-hooks/set-state-in-effect */
import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { useAuth } from '../../context/authContext'
import { inventoryService } from '../../services/inventoryService'
import { productService } from '../../services/productService'
import { getApiErrorMessage } from '../../utils/apiError'
import { Button, EmptyState, ErrorMessage, FormInput, LoadingSpinner, Modal, PageHeader, StatusBadge, Toast } from '../../components/common/Ui'

export default function Inventory() {
  const { isAdmin } = useAuth()
  const [products, setProducts] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [operation, setOperation] = useState(null)
  const [form, setForm] = useState({ productId: '', quantity: '', newStockQuantity: '', remarks: '' })
  const [busy, setBusy] = useState(false)
  const [toast, setToast] = useState(null)

  const load = async () => {
    setLoading(true)
    setError('')
    try {
      const response = await productService.list()
      const withStock = await Promise.all(response.data.map(async (product) => {
        const stock = await inventoryService.getStock(product.productId)
        return { ...product, currentStock: stock.data }
      }))
      setProducts(withStock)
    } catch (requestError) {
      setError(getApiErrorMessage(requestError))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { load() }, [])

  const openOperation = (type, product = null) => {
    setOperation(type)
    setForm({ productId: product?.productId || '', quantity: '', newStockQuantity: '', remarks: '' })
  }

  const submit = async (event) => {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      const productId = Number(form.productId)
      if (operation === 'adjustment') {
        await inventoryService.adjust({
          productId,
          newStockQuantity: Number(form.newStockQuantity),
          remarks: form.remarks.trim() || null,
        })
      } else {
        const payload = {
          productId,
          quantity: Number(form.quantity),
          remarks: form.remarks.trim() || null,
        }
        if (operation === 'stock-in') await inventoryService.stockIn(payload)
        else await inventoryService.stockOut(payload)
      }
      setOperation(null)
      setToast({ message: operation === 'adjustment' ? 'Stock adjustment saved.' : 'Stock movement saved.', type: 'success' })
      await load()
    } catch (requestError) {
      setToast({ message: getApiErrorMessage(requestError), type: 'error' })
    } finally {
      setBusy(false)
    }
  }

  const lowStock = products.filter((product) => product.isActive !== false && Number(product.currentStock) <= Number(product.reorderLevel ?? 0))

  return (
    <>
      <PageHeader title="Inventory" description="View stock levels and authorized inventory movements." actions={
        isAdmin && <><Button onClick={() => openOperation('stock-in')}>Stock IN</Button><Button variant="secondary" onClick={() => openOperation('stock-out')}>Stock OUT</Button><Button variant="secondary" onClick={() => openOperation('adjustment')}>Adjust stock</Button></>
      } />
      {error && <ErrorMessage message={error} onRetry={load} />}
      {loading ? <LoadingSpinner /> : products.length ? (
        <>
          {lowStock.length > 0 && <div className="mb-5 rounded-lg border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">{lowStock.length} active product{lowStock.length === 1 ? '' : 's'} at or below the reorder level.</div>}
          <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white shadow-sm">
            <table className="min-w-[800px] w-full text-sm">
              <thead className="bg-slate-50 text-left text-xs uppercase text-slate-500"><tr><th className="px-5 py-3">Product</th><th className="px-5 py-3">Current stock</th><th className="px-5 py-3">Reorder level</th><th className="px-5 py-3">Status</th><th className="px-5 py-3 text-right">Actions</th></tr></thead>
              <tbody>{products.map((product) => (
                <tr key={product.productId} className="border-t border-slate-100">
                  <td className="px-5 py-4"><div className="font-medium text-slate-800">{product.productName}</div><div className="text-xs text-slate-500">{product.productCode}</div></td>
                  <td className="px-5 py-4"><span className={product.currentStock <= product.reorderLevel ? 'font-semibold text-rose-600' : 'font-semibold'}>{product.currentStock}</span></td>
                  <td className="px-5 py-4">{product.reorderLevel}</td>
                  <td className="px-5 py-4"><StatusBadge value={product.isActive === false ? 'INACTIVE' : 'ACTIVE'} /></td>
                  <td className="px-5 py-4 text-right"><Link to={`/inventory/${product.productId}/movements`}><Button variant="ghost">History</Button></Link>{isAdmin && <Button variant="ghost" onClick={() => openOperation('adjustment', product)}>Adjust</Button>}</td>
                </tr>
              ))}</tbody>
            </table>
          </div>
        </>
      ) : <EmptyState title="No inventory products" description="Add a product before managing inventory." />}

      <Modal open={Boolean(operation)} title={operation === 'stock-in' ? 'Record stock IN' : operation === 'stock-out' ? 'Record stock OUT' : 'Adjust stock'} onClose={() => setOperation(null)}>
        <form onSubmit={submit} className="space-y-4">
          <label className="block"><span className="mb-1.5 block text-sm font-medium text-slate-700">Product</span><select value={form.productId} onChange={(e) => setForm({ ...form, productId: e.target.value })} required className="w-full rounded-lg border border-slate-300 px-3 py-2.5 text-sm"><option value="">Select product</option>{products.map((product) => <option key={product.productId} value={product.productId}>{product.productName} ({product.currentStock})</option>)}</select></label>
          {operation === 'adjustment'
            ? <FormInput label="New stock quantity" type="number" min="0" value={form.newStockQuantity} onChange={(e) => setForm({ ...form, newStockQuantity: e.target.value })} required />
            : <FormInput label="Quantity" type="number" min="1" value={form.quantity} onChange={(e) => setForm({ ...form, quantity: e.target.value })} required />}
          <FormInput label="Remarks (optional)" value={form.remarks} onChange={(e) => setForm({ ...form, remarks: e.target.value })} maxLength={300} />
          <div className="flex justify-end gap-2"><Button type="button" variant="secondary" onClick={() => setOperation(null)}>Cancel</Button><Button type="submit" disabled={busy}>{busy ? 'Saving...' : 'Save movement'}</Button></div>
        </form>
      </Modal>
      <Toast message={toast?.message} type={toast?.type} onClose={() => setToast(null)} />
    </>
  )
}
