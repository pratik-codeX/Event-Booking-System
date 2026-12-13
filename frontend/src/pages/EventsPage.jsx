import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import EventCard from '../components/EventCard'
import EventFilters, { INITIAL_FILTERS } from '../components/EventFilters'
import { EmptyState, ErrorState, LoadingState } from '../components/StateMessage'
import { getUpcomingEvents, searchEvents } from '../services/eventService'
import { formatCurrency } from '../utils/formatters'

export default function EventsPage() {
  const [events, setEvents] = useState([])
  const [filters, setFilters] = useState(INITIAL_FILTERS)
  const [appliedFilters, setAppliedFilters] = useState(INITIAL_FILTERS)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [bookingSuccess, setBookingSuccess] = useState(null)

  const loadEvents = useCallback(async (activeFilters) => {
    setLoading(true)
    setError('')

    try {
      const hasFilters = Object.values(activeFilters).some(
        (value) => String(value).trim() !== ''
      )
      const data = hasFilters
        ? await searchEvents(activeFilters)
        : await getUpcomingEvents()
      setEvents(Array.isArray(data) ? data : [])
    } catch (err) {
      setError(err.message || 'Failed to load upcoming events.')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    loadEvents(appliedFilters)
  }, [appliedFilters, loadEvents])

  const handleSearch = () => {
    if (
      filters.minPrice !== '' &&
      filters.maxPrice !== '' &&
      Number(filters.minPrice) > Number(filters.maxPrice)
    ) {
      setError('Minimum price cannot be greater than maximum price.')
      return
    }
    if (filters.startDate && filters.endDate && filters.startDate > filters.endDate) {
      setError('From date cannot be after To date.')
      return
    }
    setAppliedFilters({ ...filters })
  }

  const handleReset = () => {
    setFilters(INITIAL_FILTERS)
    setAppliedFilters(INITIAL_FILTERS)
  }

  const handleBooked = (booking) => {
    setBookingSuccess(booking)
    loadEvents(appliedFilters)
  }

  const hasFiltersApplied = Object.values(appliedFilters).some(
    (value) => String(value).trim() !== ''
  )

  return (
    <section className="space-y-6">
      <div className="flex flex-col gap-2 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900 sm:text-3xl">
            Upcoming Events
          </h1>
          <p className="mt-1 text-sm text-slate-600">
            Browse live concerts, conferences, and shows with real-time seat availability.
          </p>
        </div>

        {!loading && !error && (
          <p className="text-sm font-medium text-slate-500">
            {events.length} {events.length === 1 ? 'event' : 'events'} found
          </p>
        )}
      </div>

      {bookingSuccess && (
        <div
          className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-900"
          role="status"
        >
          <span>
            Booking <strong>#{bookingSuccess.bookingId}</strong> confirmed for{' '}
            <strong>{bookingSuccess.eventName}</strong> ({bookingSuccess.ticketCount} ticket
            {bookingSuccess.ticketCount > 1 ? 's' : ''}, total{' '}
            {formatCurrency(bookingSuccess.totalPrice)}).
          </span>
          <div className="flex items-center gap-3">
            <Link to="/bookings" className="font-semibold text-emerald-800 underline">
              View My Bookings
            </Link>
            <button
              type="button"
              onClick={() => setBookingSuccess(null)}
              className="text-xs font-medium text-emerald-700 hover:text-emerald-900"
            >
              Dismiss
            </button>
          </div>
        </div>
      )}

      <EventFilters
        filters={filters}
        onChange={setFilters}
        onSubmit={handleSearch}
        onReset={handleReset}
        loading={loading}
      />

      {loading ? (
        <LoadingState message="Loading upcoming events..." />
      ) : error ? (
        <ErrorState
          title="Unable to load events"
          message={error}
          onRetry={() => loadEvents(appliedFilters)}
        />
      ) : events.length === 0 ? (
        <EmptyState
          title={hasFiltersApplied ? 'No matching events found' : 'No upcoming events yet'}
          description={
            hasFiltersApplied
              ? 'Try clearing or widening your search filters to see more upcoming events.'
              : 'There are currently no upcoming events scheduled. Check back soon.'
          }
          actionLabel={hasFiltersApplied ? 'Clear filters' : undefined}
          onAction={hasFiltersApplied ? handleReset : undefined}
        />
      ) : (
        <div className="grid grid-cols-1 gap-5 md:grid-cols-2 lg:grid-cols-3">
          {events.map((event) => (
            <EventCard key={event.id} event={event} onBooked={handleBooked} />
          ))}
        </div>
      )}
    </section>
  )
}
