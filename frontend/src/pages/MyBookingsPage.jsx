import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { EmptyState, ErrorState, LoadingState } from '../components/StateMessage'
import { cancelBooking, getMyBookings } from '../services/bookingService'
import { formatCurrency, formatEventDateTime } from '../utils/formatters'

export default function MyBookingsPage() {
  const [bookings, setBookings] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [actionError, setActionError] = useState('')
  const [successMessage, setSuccessMessage] = useState('')
  const [confirmingId, setConfirmingId] = useState(null)
  const [cancellingId, setCancellingId] = useState(null)

  const loadBookings = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const data = await getMyBookings()
      setBookings(Array.isArray(data) ? data : [])
    } catch (err) {
      setError(err.message || 'Failed to load your bookings.')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    loadBookings()
  }, [loadBookings])

  const handleConfirmCancel = async (bookingId) => {
    setActionError('')
    setSuccessMessage('')
    setCancellingId(bookingId)

    try {
      const updated = await cancelBooking(bookingId)
      setConfirmingId(null)
      setSuccessMessage(
        `Booking #${updated.bookingId} cancelled and ${updated.ticketCount} seat(s) restored.`
      )
      await loadBookings()
    } catch (err) {
      setActionError(err.message || 'Failed to cancel booking.')
    } finally {
      setCancellingId(null)
    }
  }

  return (
    <section className="space-y-6">
      <div className="flex flex-col gap-2 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900 sm:text-3xl">
            My Bookings
          </h1>
          <p className="mt-1 text-sm text-slate-600">
            Review your ticket purchases and cancel eligible upcoming bookings.
          </p>
        </div>

        <Link
          to="/"
          className="inline-flex items-center rounded-lg border border-slate-300 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
        >
          Browse events
        </Link>
      </div>

      {successMessage && (
        <div
          className="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-900"
          role="status"
        >
          {successMessage}
        </div>
      )}

      {actionError && (
        <div
          className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800"
          role="alert"
        >
          {actionError}
        </div>
      )}

      {loading ? (
        <LoadingState message="Loading your bookings..." />
      ) : error ? (
        <ErrorState
          title="Unable to load bookings"
          message={error}
          onRetry={loadBookings}
        />
      ) : bookings.length === 0 ? (
        <EmptyState
          title="No bookings yet"
          description="When you book tickets for an upcoming event, your booking history will appear here."
        />
      ) : (
        <div className="space-y-4">
          {bookings.map((booking) => {
            const isConfirmed = booking.status === 'CONFIRMED'
            const eventStarted = new Date(booking.eventDateTime) <= new Date()
            const canCancel = isConfirmed && !eventStarted
            const isConfirming = confirmingId === booking.bookingId
            const isCancelling = cancellingId === booking.bookingId

            return (
              <article
                key={booking.bookingId}
                className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
              >
                <div className="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
                  <div className="space-y-1.5">
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="font-mono text-xs font-semibold text-slate-500">
                        Booking #{booking.bookingId}
                      </span>
                      <span className="font-mono text-xs text-slate-400">•</span>
                      <span className="font-mono text-xs text-indigo-700">
                        {booking.eventCode}
                      </span>
                      <span
                        className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                          isConfirmed
                            ? 'bg-emerald-100 text-emerald-800'
                            : 'bg-slate-100 text-slate-600'
                        }`}
                      >
                        {booking.status}
                      </span>
                    </div>

                    <h2 className="text-lg font-semibold text-slate-900">
                      {booking.eventName}
                    </h2>

                    <p className="text-sm text-slate-600">
                      {booking.venue} • Event: {formatEventDateTime(booking.eventDateTime)}
                    </p>
                  </div>

                  <div className="flex flex-col items-start gap-2 sm:items-end">
                    {canCancel ? (
                      isConfirming ? (
                        <div className="flex items-center gap-2">
                          <button
                            type="button"
                            disabled={isCancelling}
                            onClick={() => handleConfirmCancel(booking.bookingId)}
                            className="rounded-lg bg-rose-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-rose-700 disabled:opacity-60"
                          >
                            {isCancelling ? 'Cancelling...' : 'Confirm cancel'}
                          </button>
                          <button
                            type="button"
                            disabled={isCancelling}
                            onClick={() => setConfirmingId(null)}
                            className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
                          >
                            Keep booking
                          </button>
                        </div>
                      ) : (
                        <button
                          type="button"
                          onClick={() => {
                            setActionError('')
                            setConfirmingId(booking.bookingId)
                          }}
                          className="rounded-lg border border-rose-300 bg-white px-3.5 py-1.5 text-xs font-semibold text-rose-700 hover:bg-rose-50"
                        >
                          Cancel booking
                        </button>
                      )
                    ) : (
                      <span className="text-xs font-medium text-slate-500">
                        {!isConfirmed
                          ? 'Already cancelled'
                          : 'Cannot cancel after event start'}
                      </span>
                    )}
                  </div>
                </div>

                <dl className="mt-4 grid grid-cols-2 gap-4 border-t border-slate-100 pt-4 text-sm sm:grid-cols-4">
                  <div>
                    <dt className="text-xs font-medium text-slate-500">Tickets</dt>
                    <dd className="mt-0.5 font-semibold text-slate-900">
                      {booking.ticketCount}
                    </dd>
                  </div>
                  <div>
                    <dt className="text-xs font-medium text-slate-500">Price / ticket</dt>
                    <dd className="mt-0.5 font-semibold text-slate-900">
                      {formatCurrency(booking.ticketPriceAtBooking)}
                    </dd>
                  </div>
                  <div>
                    <dt className="text-xs font-medium text-slate-500">Total price</dt>
                    <dd className="mt-0.5 font-bold text-slate-900">
                      {formatCurrency(booking.totalPrice)}
                    </dd>
                  </div>
                  <div>
                    <dt className="text-xs font-medium text-slate-500">Booked at</dt>
                    <dd className="mt-0.5 text-slate-700">
                      {formatEventDateTime(booking.bookedAt)}
                    </dd>
                  </div>
                </dl>
              </article>
            )
          })}
        </div>
      )}
    </section>
  )
}
