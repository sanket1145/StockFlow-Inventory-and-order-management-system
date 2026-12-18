/* eslint-disable react-hooks/set-state-in-effect */
import { useEffect, useState } from 'react'
import { Button, FormInput, SelectInput } from '../../components/common/Ui'

const emptyForm = {
  productCode: '',
  productName: '',
  description: '',
  price: '',
  stockQuantity: '0',
  reorderLevel: '10',
  categoryId: '',
  isActive: true,
}

export default function ProductForm({ initial, categories, onSubmit, onCancel, busy }) {
  const [form, setForm] = useState(emptyForm)
  const [errors, setErrors] = useState({})

  useEffect(() => {
    setForm(initial ? {
      productCode: initial.productCode || '',
      productName: initial.productName || '',
      description: initial.description || '',
      price: initial.price ?? '',
      stockQuantity: initial.stockQuantity ?? 0,
      reorderLevel: initial.reorderLevel ?? 10,
      categoryId: initial.categoryId || '',
      isActive: initial.isActive !== false,
    } : emptyForm)
  }, [initial])

  const change = (field, value) => setForm({ ...form, [field]: value })
  const submit = (event) => {
    event.preventDefault()
    const nextErrors = {}
    if (!form.productCode.trim()) nextErrors.productCode = 'Product code is required.'
    if (!form.productName.trim()) nextErrors.productName = 'Product name is required.'
    if (form.price === '' || Number(form.price) < 0) nextErrors.price = 'Price must be zero or greater.'
    if (form.stockQuantity === '' || Number(form.stockQuantity) < 0) nextErrors.stockQuantity = 'Stock must be zero or greater.'
    if (form.reorderLevel !== '' && Number(form.reorderLevel) < 0) nextErrors.reorderLevel = 'Reorder level must be zero or greater.'
    if (!form.categoryId) nextErrors.categoryId = 'Select a category.'
    setErrors(nextErrors)
    if (Object.keys(nextErrors).length) return
    onSubmit({
      productCode: form.productCode.trim(),
      productName: form.productName.trim(),
      description: form.description.trim() || null,
      price: Number(form.price),
      stockQuantity: Number(form.stockQuantity),
      reorderLevel: form.reorderLevel === '' ? null : Number(form.reorderLevel),
      categoryId: Number(form.categoryId),
      isActive: Boolean(form.isActive),
    })
  }

  return (
    <form onSubmit={submit} className="space-y-4">
      <div className="grid gap-4 sm:grid-cols-2">
        <FormInput label="Product code" value={form.productCode} onChange={(e) => change('productCode', e.target.value)} error={errors.productCode} maxLength={50} />
        <FormInput label="Product name" value={form.productName} onChange={(e) => change('productName', e.target.value)} error={errors.productName} maxLength={150} />
      </div>
      <label className="block">
        <span className="mb-1.5 block text-sm font-medium text-slate-700">Description</span>
        <textarea value={form.description} onChange={(e) => change('description', e.target.value)} maxLength={500} rows={3} className="w-full rounded-lg border border-slate-300 px-3 py-2.5 text-sm outline-none focus:border-teal-500 focus:ring-2 focus:ring-teal-500/30" />
      </label>
      <div className="grid gap-4 sm:grid-cols-2">
        <FormInput label="Price (INR)" type="number" min="0" step="0.01" value={form.price} onChange={(e) => change('price', e.target.value)} error={errors.price} />
        <FormInput label="Stock quantity" type="number" min="0" value={form.stockQuantity} onChange={(e) => change('stockQuantity', e.target.value)} error={errors.stockQuantity} />
        <FormInput label="Reorder level" type="number" min="0" value={form.reorderLevel} onChange={(e) => change('reorderLevel', e.target.value)} error={errors.reorderLevel} />
        <SelectInput label="Category" value={form.categoryId} onChange={(e) => change('categoryId', e.target.value)} error={errors.categoryId}>
          <option value="">Select category</option>
          {categories.map((category) => <option key={category.categoryId} value={category.categoryId}>{category.categoryName}</option>)}
        </SelectInput>
      </div>
      <label className="flex items-center gap-2 text-sm text-slate-700">
        <input type="checkbox" checked={form.isActive} onChange={(e) => change('isActive', e.target.checked)} />
        Product is active
      </label>
      <div className="flex justify-end gap-2 pt-2">
        <Button type="button" variant="secondary" onClick={onCancel}>Cancel</Button>
        <Button type="submit" disabled={busy}>{busy ? 'Saving...' : 'Save product'}</Button>
      </div>
    </form>
  )
}
