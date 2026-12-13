import { useId } from 'react'

export const INITIAL_FILTERS = {
  name: '',
  venue: '',
  category: '',
  startDate: '',
  endDate: '',
  minPrice: '',
  maxPrice: '',
}

export default function EventFilters({
  filters,
  onChange,
  onSubmit,
  onReset,
  loading,
}) {
  const formId = useId()

  const hasActiveFilters = Object.values(filters).some((value) => String(value).trim() !== '')

  const handleFieldChange = (field) => (event) => {
    onChange({ ...filters, [field]: event.target.value })
  }

  return (
    <form
      onSubmit={(event) => {
        event.preventDefault()
        onSubmit()
      }}
      className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
      aria-label="Search and filter upcoming events"
    >
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <div>
          <label htmlFor={`${formId}-name`} className="block text-xs font-semibold text-slate-700">
            Event name
          </label>
          <input
            id={`${formId}-name`}
            name="name"
            type="search"
            enterKeyHint="search"
            value={filters.name}
            onChange={handleFieldChange('name')}
            placeholder="Search by title..."
            className="mt-1.5 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
          />
        </div>

        <div>
          <label htmlFor={`${formId}-venue`} className="block text-xs font-semibold text-slate-700">
            Venue
          </label>
          <input
            id={`${formId}-venue`}
            name="venue"
            type="text"
            value={filters.venue}
            onChange={handleFieldChange('venue')}
            placeholder="City or arena..."
            className="mt-1.5 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
          />
        </div>

        <div>
          <label htmlFor={`${formId}-category`} className="block text-xs font-semibold text-slate-700">
            Category
          </label>
          <input
            id={`${formId}-category`}
            name="category"
            type="text"
            value={filters.category}
            onChange={handleFieldChange('category')}
            placeholder="e.g. CONCERT, TECH"
            className="mt-1.5 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
          />
        </div>

        <div className="grid grid-cols-2 gap-2">
          <div>
            <label htmlFor={`${formId}-minPrice`} className="block text-xs font-semibold text-slate-700">
              Min price
            </label>
            <input
              id={`${formId}-minPrice`}
              name="minPrice"
              type="number"
              min="0"
              step="0.01"
              inputMode="decimal"
              value={filters.minPrice}
              onChange={handleFieldChange('minPrice')}
              placeholder="0"
              className="mt-1.5 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
            />
          </div>
          <div>
            <label htmlFor={`${formId}-maxPrice`} className="block text-xs font-semibold text-slate-700">
              Max price
            </label>
            <input
              id={`${formId}-maxPrice`}
              name="maxPrice"
              type="number"
              min="0"
              step="0.01"
              inputMode="decimal"
              value={filters.maxPrice}
              onChange={handleFieldChange('maxPrice')}
              placeholder="5000"
              className="mt-1.5 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
            />
          </div>
        </div>

        <div>
          <label htmlFor={`${formId}-startDate`} className="block text-xs font-semibold text-slate-700">
            From date
          </label>
          <input
            id={`${formId}-startDate`}
            name="startDate"
            type="date"
            value={filters.startDate}
            onChange={handleFieldChange('startDate')}
            className="mt-1.5 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900 focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
          />
        </div>

        <div>
          <label htmlFor={`${formId}-endDate`} className="block text-xs font-semibold text-slate-700">
            To date
          </label>
          <input
            id={`${formId}-endDate`}
            name="endDate"
            type="date"
            value={filters.endDate}
            onChange={handleFieldChange('endDate')}
            className="mt-1.5 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900 focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
          />
        </div>

        <div className="flex items-end gap-2 sm:col-span-2">
          <button
            type="submit"
            disabled={loading}
            className="inline-flex flex-1 items-center justify-center rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white shadow-sm transition-colors hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-60 sm:flex-none"
          >
            {loading ? 'Searching...' : 'Search events'}
          </button>

          {hasActiveFilters && (
            <button
              type="button"
              onClick={onReset}
              disabled={loading}
              className="inline-flex items-center justify-center rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 transition-colors hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-60"
            >
              Reset
            </button>
          )}
        </div>
      </div>
    </form>
  )
}
