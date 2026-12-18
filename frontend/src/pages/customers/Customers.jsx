/* eslint-disable react-hooks/set-state-in-effect */
import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { customerService } from '../../services/customerService'
import { getApiErrorMessage } from '../../utils/apiError'
import { Button, EmptyState, ErrorMessage, FormInput, LoadingSpinner, Modal, PageHeader, Toast } from '../../components/common/Ui'

export default function Customers() {
  const [customers, setCustomers] = useState([])
  const [query, setQuery] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [modal, setModal] = useState(null)
  const [busy, setBusy] = useState(false)
  const [toast, setToast] = useState(null)

  const load = async () => {
    setLoading(true)
    setError('')
    try {
      const response = await customerService.list()
      setCustomers(response.data)
    } catch (requestError) {
      setError(getApiErrorMessage(requestError))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { load() }, [])

  const save = async (event) => {
    event.preventDefault()
    if (!modal.customerName.trim()) {
      setError('Customer name is required.')
      return
    }
    setBusy(true)
    setError('')
    try {
      const payload = {
        customerName: modal.customerName.trim(),
        email: modal.email?.trim() || null,
        phone: modal.phone?.trim() || null,
        address: modal.address?.trim() || null,
      }
      if (modal.customerId) await customerService.update(modal.customerId, payload)
      else await customerService.create(payload)
      setModal(null)
      setToast({ message: modal.customerId ? 'Customer updated.' : 'Customer created.', type: 'success' })
      await load()
    } catch (requestError) {
      setError(getApiErrorMessage(requestError))
    } finally {
      setBusy(false)
    }
  }

  const filtered = customers.filter((customer) => {
    const value = query.toLowerCase()
    return !value || [customer.customerName, customer.email, customer.phone].some((field) => String(field || '').toLowerCase().includes(value))
  })

  return (
    <>
      <PageHeader title="Customers" description="Manage customer records and order history." actions={<Button onClick={() => setModal({ customerName: '', email: '', phone: '', address: '' })}>Add customer</Button>} />
      <input value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Search loaded customers" className="mb-5 w-full max-w-md rounded-lg border border-slate-300 px-3 py-2.5 text-sm outline-none focus:border-teal-500" />
      {error && <ErrorMessage message={error} onRetry={load} />}
      {loading ? <LoadingSpinner /> : filtered.length ? (
        <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white shadow-sm">
          <table className="min-w-[760px] w-full text-sm"><thead className="bg-slate-50 text-left text-xs uppercase text-slate-500"><tr><th className="px-5 py-3">Customer</th><th className="px-5 py-3">Email</th><th className="px-5 py-3">Phone</th><th className="px-5 py-3 text-right">Actions</th></tr></thead>
            <tbody>{filtered.map((customer) => <tr key={customer.customerId} className="border-t border-slate-100"><td className="px-5 py-4"><Link to={`/customers/${customer.customerId}`} className="font-medium text-teal-700 hover:underline">{customer.customerName}</Link></td><td className="px-5 py-4">{customer.email || '—'}</td><td className="px-5 py-4">{customer.phone || '—'}</td><td className="px-5 py-4 text-right"><Button variant="ghost" onClick={() => setModal(customer)}>Edit</Button></td></tr>)}</tbody>
          </table>
        </div>
      ) : <EmptyState title="No customers found" description="Add a customer or adjust the local search." />}

      <Modal open={Boolean(modal)} title={modal?.customerId ? 'Edit customer' : 'Add customer'} onClose={() => setModal(null)}>
        {modal && <form onSubmit={save} className="space-y-4">
          <FormInput label="Customer name" value={modal.customerName} onChange={(event) => setModal({ ...modal, customerName: event.target.value })} maxLength={120} />
          <FormInput label="Email" type="email" value={modal.email || ''} onChange={(event) => setModal({ ...modal, email: event.target.value })} maxLength={120} />
          <FormInput label="Phone" value={modal.phone || ''} onChange={(event) => setModal({ ...modal, phone: event.target.value })} maxLength={20} />
          <label className="block"><span className="mb-1.5 block text-sm font-medium text-slate-700">Address</span><textarea value={modal.address || ''} onChange={(event) => setModal({ ...modal, address: event.target.value })} maxLength={500} rows={3} className="w-full rounded-lg border border-slate-300 px-3 py-2.5 text-sm outline-none focus:border-teal-500" /></label>
          <div className="flex justify-end gap-2"><Button type="button" variant="secondary" onClick={() => setModal(null)}>Cancel</Button><Button type="submit" disabled={busy}>{busy ? 'Saving...' : 'Save customer'}</Button></div>
        </form>}
      </Modal>
      <Toast message={toast?.message} type={toast?.type} onClose={() => setToast(null)} />
    </>
  )
}
