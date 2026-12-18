/* eslint-disable react-hooks/set-state-in-effect */
import { useEffect, useState } from 'react'
import { useAuth } from '../../context/authContext'
import { categoryService } from '../../services/categoryService'
import { getApiErrorMessage } from '../../utils/apiError'
import { formatDate } from '../../utils/format'
import { Button, ConfirmationModal, EmptyState, ErrorMessage, FormInput, LoadingSpinner, Modal, PageHeader, Toast } from '../../components/common/Ui'

export default function Categories() {
  const { isAdmin } = useAuth()
  const [categories, setCategories] = useState([])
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
      const response = await categoryService.list()
      setCategories(response.data)
    } catch (requestError) {
      setError(getApiErrorMessage(requestError))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { load() }, [])

  const save = async (event) => {
    event.preventDefault()
    const categoryName = modal.categoryName.trim()
    if (!categoryName) {
      setError('Category name is required.')
      return
    }
    setBusy(true)
    setError('')
    try {
      const payload = { categoryName, description: modal.description?.trim() || null }
      if (modal.categoryId) await categoryService.update(modal.categoryId, payload)
      else await categoryService.create(payload)
      setModal(null)
      setToast({ message: modal.categoryId ? 'Category updated.' : 'Category created.', type: 'success' })
      await load()
    } catch (requestError) {
      setError(getApiErrorMessage(requestError))
    } finally {
      setBusy(false)
    }
  }

  const remove = async () => {
    setBusy(true)
    try {
      await categoryService.remove(confirm.categoryId)
      setConfirm(null)
      setToast({ message: 'Category deleted.', type: 'success' })
      await load()
    } catch (requestError) {
      setToast({ message: getApiErrorMessage(requestError), type: 'error' })
    } finally {
      setBusy(false)
    }
  }

  return (
    <>
      <PageHeader title="Categories" description="Organize products into meaningful categories." actions={
        isAdmin && <Button onClick={() => setModal({ categoryName: '', description: '' })}>Add category</Button>
      } />
      {error && <ErrorMessage message={error} onRetry={load} />}
      {loading ? <LoadingSpinner /> : categories.length ? (
        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          {categories.map((category) => (
            <article key={category.categoryId} className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
              <div className="flex items-start justify-between gap-3">
                <div><h2 className="font-semibold text-slate-900">{category.categoryName}</h2><p className="mt-1 text-xs text-slate-500">Created {formatDate(category.createdAt)}</p></div>
                {isAdmin && <div className="flex"><Button variant="ghost" onClick={() => setModal(category)}>Edit</Button><Button variant="ghost" className="text-rose-600" onClick={() => setConfirm(category)}>Delete</Button></div>}
              </div>
              <p className="mt-4 text-sm text-slate-600">{category.description || 'No description provided.'}</p>
            </article>
          ))}
        </div>
      ) : <EmptyState title="No categories" description="Create a category before adding products." />}

      <Modal open={Boolean(modal)} title={modal?.categoryId ? 'Edit category' : 'Add category'} onClose={() => setModal(null)}>
        {modal && <form onSubmit={save} className="space-y-4">
          <FormInput label="Category name" value={modal.categoryName} onChange={(event) => setModal({ ...modal, categoryName: event.target.value })} maxLength={100} />
          <label className="block"><span className="mb-1.5 block text-sm font-medium text-slate-700">Description</span><textarea value={modal.description || ''} onChange={(event) => setModal({ ...modal, description: event.target.value })} maxLength={500} rows={4} className="w-full rounded-lg border border-slate-300 px-3 py-2.5 text-sm outline-none focus:border-teal-500" /></label>
          <div className="flex justify-end gap-2"><Button type="button" variant="secondary" onClick={() => setModal(null)}>Cancel</Button><Button type="submit" disabled={busy}>{busy ? 'Saving...' : 'Save category'}</Button></div>
        </form>}
      </Modal>
      <ConfirmationModal open={Boolean(confirm)} title="Delete category?" description="The backend will reject deletion if this category has products." confirmLabel="Delete" danger busy={busy} onConfirm={remove} onClose={() => setConfirm(null)} />
      <Toast message={toast?.message} type={toast?.type} onClose={() => setToast(null)} />
    </>
  )
}
