import { useId, useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { bookTickets } from '../services/bookingService'
import { formatCurrency, formatEventDateTime } from '../utils/formatters'

export default function EventCard({ event, onBooked }) {
  const qtyId = useId()
  const navigate = useNavigate()
  const location = useLocation()
  const { isAuthenticated } = useAuth()

  const [tickets, setTickets] = useState(1)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')

  const isSoldOut = event.seatsAvailable <= 0
  const isPast = new Date(event.eventDateTime) <= new Date()
  const isUnavailable = isSoldOut || isPast
  const isLowSeats = !isSoldOut && event.seatsAvailable <= 10

  let statusBadge = {
    text: `${event.seatsAvailable} seats left`,
    classes: 'bg-emerald-50 text-emerald-700 ring-emerald-200',
  }

  if (isPast) {
    statusBadge = {
      text: 'Event started',
      classes: 'bg-slate-100 text-slate-600 ring-slate-200',
    }
  } else if (isSoldOut) {
    statusBadge = {
      text: 'Sold out',
      classes: 'bg-rose-50 text-rose-700 ring-rose-200',
    }
  } else if (isLowSeats) {
    statusBadge = {
      text: `Only ${event.seatsAvailable} left`,
      classes: 'bg-amber-50 text-amber-800 ring-amber-200',
    }
  }

  const parsedTickets = Number.isInteger(Number(tickets)) ? Number(tickets) : 0
  const calculatedTotal =
    parsedTickets >= 1 ? Number(event.ticketPrice) * parsedTickets : 0

  const handleBook = async (e) => {
    e.preventDefault()
    setError('')

    if (isUnavailable) return

    if (!isAuthenticated) {
      navigate('/login', { state: { from: location } })
      return
    }

    const count = Number(tickets)
    if (!Number.isInteger(count) || count < 1) {
      setError('Enter a whole number of tickets (at least 1).')
      return
    }
    if (count > event.seatsAvailable) {
      setError(`Only ${event.seatsAvailable} seat(s) available.`)
      return
    }

    setSubmitting(true)
    try {
      const booking = await bookTickets(event.id, count)
      setTickets(1)
      onBooked?.(booking)
    } catch (err) {
      setError(err.message || 'Could not complete booking.')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <article className="flex flex-col justify-between rounded-2xl border border-slate-200 bg-white p-5 shadow-sm transition-shadow hover:shadow-md">
      <div>
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="inline-flex items-center rounded-md bg-indigo-50 px-2.5 py-1 text-xs font-semibold tracking-wide text-indigo-700 uppercase">
            {event.category}
          </span>
          <span className="font-mono text-xs text-slate-500">{event.eventCode}</span>
        </div>

        <h3 className="mt-3 text-lg font-semibold leading-snug text-slate-900">
          {event.name}
        </h3>

        <dl className="mt-4 space-y-2 text-sm text-slate-600">
          <div className="flex items-start gap-2">
            <dt className="sr-only">Venue</dt>
            <svg
              className="mt-0.5 h-4 w-4 shrink-0 text-slate-400"
              fill="none"
              viewBox="0 0 24 24"
              strokeWidth="1.8"
              stroke="currentColor"
              aria-hidden="true"
            >
              <path
                strokeLinecap="round"
                strokeLinejoin="round"
                d="M15 10.5a3 3 0 1 1-6 0 3 3 0 0 1 6 0Z"
              />
              <path
                strokeLinecap="round"
                strokeLinejoin="round"
                d="M19.5 10.5c0 7.142-7.5 11.25-7.5 11.25S4.5 17.642 4.5 10.5a7.5 7.5 0 1 1 15 0Z"
              />
            </svg>
            <dd>{event.venue}</dd>
          </div>

          <div className="flex items-start gap-2">
            <dt className="sr-only">Date and time</dt>
            <svg
              className="mt-0.5 h-4 w-4 shrink-0 text-slate-400"
              fill="none"
              viewBox="0 0 24 24"
              strokeWidth="1.8"
              stroke="currentColor"
              aria-hidden="true"
            >
              <path
                strokeLinecap="round"
                strokeLinejoin="round"
                d="M6.75 3v2.25M17.25 3v2.25M3 18.75V7.5a2.25 2.25 0 0 1 2.25-2.25h13.5A2.25 2.25 0 0 1 21 7.5v11.25m-18 0A2.25 2.25 0 0 0 5.25 21h13.5A2.25 2.25 0 0 0 21 18.75m-18 0v-7.5A2.25 2.25 0 0 1 5.25 9h13.5A2.25 2.25 0 0 1 21 11.25v7.5"
              />
            </svg>
            <dd>{formatEventDateTime(event.eventDateTime)}</dd>
          </div>
        </dl>
      </div>

      <div className="mt-5 space-y-4 border-t border-slate-100 pt-4">
        <div className="flex items-center justify-between">
          <div>
            <p className="text-xs font-medium text-slate-500">Ticket price</p>
            <p className="text-lg font-bold text-slate-900">
              {formatCurrency(event.ticketPrice)}
            </p>
          </div>

          <span
            className={`inline-flex items-center rounded-full px-3 py-1 text-xs font-semibold ring-1 ring-inset ${statusBadge.classes}`}
          >
            {statusBadge.text}
          </span>
        </div>

        <form onSubmit={handleBook} noValidate className="space-y-3">
          <div className="flex items-end justify-between gap-3">
            <div className="w-24">
              <label htmlFor={qtyId} className="block text-xs font-semibold text-slate-700">
                Tickets
              </label>
              <input
                id={qtyId}
                type="number"
                min={1}
                max={Math.max(1, event.seatsAvailable)}
                step={1}
                disabled={isUnavailable || submitting}
                value={tickets}
                onChange={(e) => {
                  setTickets(e.target.value)
                  if (error) setError('')
                }}
                className="mt-1 block w-full rounded-lg border border-slate-300 px-2.5 py-1.5 text-sm text-slate-900 disabled:bg-slate-100 disabled:text-slate-500"
              />
            </div>

            <div className="text-right">
              <p className="text-xs font-medium text-slate-500">Total</p>
              <p className="text-sm font-bold text-slate-900">
                {formatCurrency(calculatedTotal)}
              </p>
            </div>
          </div>

          {error && (
            <p className="text-xs font-medium text-rose-600" role="alert">
              {error}
            </p>
          )}

          <button
            type="submit"
            disabled={isUnavailable || submitting}
            className="w-full rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white shadow-xs transition-colors hover:bg-indigo-700 disabled:cursor-not-allowed disabled:bg-slate-300 disabled:text-slate-600"
          >
            {isPast
              ? 'Event started'
              : isSoldOut
                ? 'Sold out'
                : submitting
                  ? 'Booking...'
                  : isAuthenticated
                    ? 'Book tickets'
                    : 'Sign in to book'}
          </button>
        </form>
      </div>
    </article>
  )
}
