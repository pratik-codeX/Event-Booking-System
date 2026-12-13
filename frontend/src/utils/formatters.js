const currencyFormatter = new Intl.NumberFormat('en-IN', {
  style: 'currency',
  currency: 'INR',
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
})

const dateTimeFormatter = new Intl.DateTimeFormat('en-IN', {
  dateStyle: 'medium',
  timeStyle: 'short',
})

export function formatCurrency(amount) {
  const numeric = Number(amount)
  if (Number.isNaN(numeric)) return '₹0.00'
  return currencyFormatter.format(numeric)
}

export function formatEventDateTime(isoDateTime) {
  if (!isoDateTime) return ''
  const parsed = new Date(isoDateTime)
  if (Number.isNaN(parsed.getTime())) return isoDateTime
  return dateTimeFormatter.format(parsed)
}
