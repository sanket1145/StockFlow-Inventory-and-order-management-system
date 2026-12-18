import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router'
import { productService } from '../../services/productService'
import { getApiErrorMessage } from '../../utils/apiError'
import { formatCurrency, formatDate } from '../../utils/format'
import { Button, ErrorMessage, LoadingSpinner, PageHeader, StatusBadge } from '../../components/common/Ui'

export default function ProductDetails() {
  const { id } = useParams()
  const [product, setProduct] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    productService.getById(id)
      .then((response) => setProduct(response.data))
      .catch((requestError) => setError(getApiErrorMessage(requestError)))
      .finally(() => setLoading(false))
  }, [id])

  if (loading) return <LoadingSpinner />
  if (error) return <ErrorMessage message={error} />
  if (!product) return null

  return (
    <>
      <PageHeader title={product.productName} description={product.productCode} actions={<Link to="/products"><Button variant="secondary">Back to products</Button></Link>} />
      <div className="grid gap-6 lg:grid-cols-3">
        <section className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm lg:col-span-2">
          <div className="flex items-center justify-between"><h2 className="text-lg font-semibold">Product information</h2><StatusBadge value={product.isActive === false ? 'INACTIVE' : 'ACTIVE'} /></div>
          <dl className="mt-5 grid gap-5 sm:grid-cols-2">
            <Detail label="Category" value={product.categoryName} />
            <Detail label="Price" value={formatCurrency(product.price)} />
            <Detail label="Stock quantity" value={product.stockQuantity} />
            <Detail label="Reorder level" value={product.reorderLevel} />
            <Detail label="Created" value={formatDate(product.createdAt)} />
            <Detail label="Updated" value={formatDate(product.updatedAt)} />
          </dl>
          <div className="mt-6 border-t border-slate-100 pt-5"><p className="text-sm font-medium text-slate-500">Description</p><p className="mt-2 text-sm text-slate-700">{product.description || 'No description provided.'}</p></div>
        </section>
        <aside className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
          <h2 className="font-semibold">Inventory</h2>
          <p className="mt-3 text-3xl font-semibold text-slate-950">{product.stockQuantity}</p>
          <p className="text-sm text-slate-500">units currently available</p>
          <Link to={`/inventory/${product.productId}/movements`}><Button variant="secondary" className="mt-5 w-full">View movement history</Button></Link>
        </aside>
      </div>
    </>
  )
}

function Detail({ label, value }) {
  return <div><dt className="text-xs font-medium uppercase text-slate-500">{label}</dt><dd className="mt-1 text-sm font-medium text-slate-800">{value ?? '—'}</dd></div>
}
