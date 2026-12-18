/* eslint-disable react-hooks/set-state-in-effect */
import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { useAuth } from '../../context/authContext'
import { categoryService } from '../../services/categoryService'
import { productService } from '../../services/productService'
import { getApiErrorMessage } from '../../utils/apiError'
import { formatCurrency } from '../../utils/format'
import { Button, ConfirmationModal, EmptyState, ErrorMessage, LoadingSpinner, Modal, PageHeader, StatusBadge, Toast } from '../../components/common/Ui'
import ProductForm from './ProductForm'

export default function Products() {
  const { isAdmin } = useAuth()
  const [products, setProducts] = useState([])
  const [categories, setCategories] = useState([])
  const [keyword, setKeyword] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [modal, setModal] = useState(null)
  const [confirm, setConfirm] = useState(null)
  const [busy, setBusy] = useState(false)
  const [toast, setToast] = useState(null)

  const load = async () => {
    setLoading(true)
    setError('')
    try {
      const [productResponse, categoryResponse] = await Promise.all([
        productService.list(),
        categoryService.list(),
      ])
      setProducts(productResponse.data)
      setCategories(categoryResponse.data)
    } catch (requestError) {
      setError(getApiErrorMessage(requestError))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { load() }, [])

  const search = async (event) => {
    event.preventDefault()
    setLoading(true)
    setError('')
    try {
      const response = keyword.trim()
        ? await productService.search(keyword.trim())
        : await productService.list()
      setProducts(response.data)
    } catch (requestError) {
      setError(getApiErrorMessage(requestError))
    } finally {
      setLoading(false)
    }
  }

  const save = async (payload) => {
    setBusy(true)
    setError('')
    try {
      if (modal?.productId) {
        await productService.update(modal.productId, payload)
        setToast({ message: 'Product updated.', type: 'success' })
      } else {
        await productService.create(payload)
        setToast({ message: 'Product created.', type: 'success' })
      }
      setModal(null)
      await load()
    } catch (requestError) {
      setError(getApiErrorMessage(requestError))
    } finally {
      setBusy(false)
    }
  }

  const deactivate = async () => {
    setBusy(true)
    try {
      await productService.remove(confirm.productId)
      setToast({ message: 'Product deactivated or removed according to backend history rules.', type: 'success' })
      setConfirm(null)
      await load()
    } catch (requestError) {
      setToast({ message: getApiErrorMessage(requestError), type: 'error' })
    } finally {
      setBusy(false)
    }
  }

  return (
    <>
      <PageHeader title="Products" description="Search and manage the product catalog." actions={
        isAdmin && <Button onClick={() => setModal({})}>Add product</Button>
      } />
      <form onSubmit={search} className="mb-5 flex gap-2">
        <input value={keyword} onChange={(event) => setKeyword(event.target.value)} placeholder="Search by product name or code" className="w-full max-w-md rounded-lg border border-slate-300 px-3 py-2.5 text-sm outline-none focus:border-teal-500" />
        <Button type="submit">Search</Button>
        {keyword && <Button type="button" variant="secondary" onClick={() => { setKeyword(''); load() }}>Clear</Button>}
      </form>
      {error && <ErrorMessage message={error} onRetry={load} />}
      {loading ? <LoadingSpinner /> : products.length ? (
        <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white shadow-sm">
          <table className="min-w-[920px] w-full text-sm">
            <thead className="bg-slate-50 text-left text-xs uppercase text-slate-500"><tr><th className="px-5 py-3">Product</th><th className="px-5 py-3">Category</th><th className="px-5 py-3">Price</th><th className="px-5 py-3">Stock</th><th className="px-5 py-3">Status</th><th className="px-5 py-3 text-right">Actions</th></tr></thead>
            <tbody>
              {products.map((product) => (
                <tr key={product.productId} className="border-t border-slate-100">
                  <td className="px-5 py-4"><Link to={`/products/${product.productId}`} className="font-medium text-teal-700 hover:underline">{product.productName}</Link><div className="text-xs text-slate-500">{product.productCode}</div></td>
                  <td className="px-5 py-4">{product.categoryName}</td>
                  <td className="px-5 py-4">{formatCurrency(product.price)}</td>
                  <td className="px-5 py-4"><span className={product.stockQuantity <= product.reorderLevel ? 'font-semibold text-rose-600' : ''}>{product.stockQuantity}</span><div className="text-xs text-slate-500">Reorder: {product.reorderLevel}</div></td>
                  <td className="px-5 py-4"><StatusBadge value={product.isActive === false ? 'INACTIVE' : 'ACTIVE'} /></td>
                  <td className="px-5 py-4 text-right">
                    {isAdmin && <><Button variant="ghost" onClick={() => setModal(product)}>Edit</Button><Button variant="ghost" className="text-rose-600" onClick={() => setConfirm(product)}>Deactivate</Button></>}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ) : <EmptyState title="No products found" description="Try another search or add a product." />}

      <Modal open={Boolean(modal)} title={modal?.productId ? 'Edit product' : 'Add product'} onClose={() => setModal(null)}>
        {modal && <ProductForm initial={modal.productId ? modal : null} categories={categories} onSubmit={save} onCancel={() => setModal(null)} busy={busy} />}
      </Modal>
      <ConfirmationModal open={Boolean(confirm)} title="Deactivate product?" description="The backend will remove the product only if it has no history; otherwise it will be deactivated." confirmLabel="Deactivate" danger busy={busy} onConfirm={deactivate} onClose={() => setConfirm(null)} />
      <Toast message={toast?.message} type={toast?.type} onClose={() => setToast(null)} />
    </>
  )
}
