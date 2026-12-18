import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router'
import { inventoryService } from '../../services/inventoryService'
import { getApiErrorMessage } from '../../utils/apiError'
import { formatDate } from '../../utils/format'
import { Button, EmptyState, ErrorMessage, LoadingSpinner, PageHeader, StatusBadge } from '../../components/common/Ui'

export default function StockMovementHistory() {
  const { productId } = useParams()
  const [movements, setMovements] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    inventoryService.getMovements(productId)
      .then((response) => setMovements(response.data))
      .catch((requestError) => setError(getApiErrorMessage(requestError)))
      .finally(() => setLoading(false))
  }, [productId])

  return (
    <>
      <PageHeader title="Stock movement history" description={`Product ID ${productId}`} actions={<Link to="/inventory"><Button variant="secondary">Back to inventory</Button></Link>} />
      {error && <ErrorMessage message={error} />}
      {loading ? <LoadingSpinner /> : movements.length ? (
        <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white shadow-sm">
          <table className="min-w-[760px] w-full text-sm">
            <thead className="bg-slate-50 text-left text-xs uppercase text-slate-500"><tr><th className="px-5 py-3">Type</th><th className="px-5 py-3">Quantity</th><th className="px-5 py-3">User</th><th className="px-5 py-3">Remarks</th><th className="px-5 py-3">Date</th></tr></thead>
            <tbody>{movements.map((movement) => <tr key={movement.movementId} className="border-t border-slate-100"><td className="px-5 py-4"><StatusBadge value={movement.movementType} /></td><td className="px-5 py-4 font-medium">{movement.quantity}</td><td className="px-5 py-4">{movement.username || '—'}</td><td className="px-5 py-4 text-slate-600">{movement.remarks || '—'}</td><td className="px-5 py-4 text-slate-500">{formatDate(movement.createdAt)}</td></tr>)}</tbody>
          </table>
        </div>
      ) : <EmptyState title="No movement history" description="No stock movements have been recorded for this product." />}
    </>
  )
}
