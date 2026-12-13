import { useCallback, useEffect, useId, useState } from 'react'
import { EmptyState, ErrorState, LoadingState } from '../components/StateMessage'
import {
  addSeatsToEvent,
  createEvent,
  deleteEvent,
  getAllEventsForAdmin,
  updateEvent,
} from '../services/eventService'
import { formatCurrency, formatEventDateTime } from '../utils/formatters'

const EMPTY_FORM = {
  eventCode: '',
  name: '',
  venue: '',
  category: '',
  eventDateTime: '',
  ticketPrice: '',
  seatsAvailable: '',
}

function toDateTimeLocalValue(isoString) {
  if (!isoString) return ''
  return isoString.slice(0, 16)
}

function validateEventForm(form, isEditing) {
  const errors = {}
  if (!form.eventCode.trim()) errors.eventCode = 'Event code is required.'
  if (!form.name.trim()) errors.name = 'Event name is required.'
  if (!form.venue.trim()) errors.venue = 'Venue is required.'
  if (!form.category.trim()) errors.category = 'Category is required.'
  if (!form.eventDateTime) errors.eventDateTime = 'Event date and time are required.'

  const price = Number(form.ticketPrice)
  if (form.ticketPrice === '' || Number.isNaN(price) || price <= 0) {
    errors.ticketPrice = 'Ticket price must be greater than zero.'
  }

  const seats = Number(form.seatsAvailable)
  if (
    form.seatsAvailable === '' ||
    !Number.isInteger(seats) ||
    (isEditing ? seats < 0 : seats < 1)
  ) {
    errors.seatsAvailable = isEditing
      ? 'Available seats must be a whole number (0 or more).'
      : 'Available seats must be a whole number (at least 1).'
  }

  return errors
}

export default function AdminEventsPage() {
  const formId = useId()

  const [events, setEvents] = useState([])
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState('')

  const [formOpen, setFormOpen] = useState(false)
  const [editingEventId, setEditingEventId] = useState(null)
  const [form, setForm] = useState(EMPTY_FORM)
  const [fieldErrors, setFieldErrors] = useState({})
  const [formError, setFormError] = useState('')
  const [saving, setSaving] = useState(false)

  const [seatInputs, setSeatInputs] = useState({})
  const [addingSeatsId, setAddingSeatsId] = useState(null)
  const [confirmDeleteId, setConfirmDeleteId] = useState(null)
  const [deletingId, setDeletingId] = useState(null)

  const [bannerSuccess, setBannerSuccess] = useState('')
  const [bannerError, setBannerError] = useState('')

  const loadEvents = useCallback(async () => {
    setLoading(true)
    setLoadError('')
    try {
      const data = await getAllEventsForAdmin()
      setEvents(Array.isArray(data) ? data : [])
    } catch (err) {
      setLoadError(err.message || 'Failed to load events.')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    loadEvents()
  }, [loadEvents])

  const openCreateForm = () => {
    setEditingEventId(null)
    setForm(EMPTY_FORM)
    setFieldErrors({})
    setFormError('')
    setFormOpen(true)
  }

  const openEditForm = (event) => {
    setEditingEventId(event.id)
    setForm({
      eventCode: event.eventCode || '',
      name: event.name || '',
      venue: event.venue || '',
      category: event.category || '',
      eventDateTime: toDateTimeLocalValue(event.eventDateTime),
      ticketPrice: String(event.ticketPrice ?? ''),
      seatsAvailable: String(event.seatsAvailable ?? ''),
    })
    setFieldErrors({})
    setFormError('')
    setFormOpen(true)
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  const closeForm = () => {
    setFormOpen(false)
    setEditingEventId(null)
    setForm(EMPTY_FORM)
    setFieldErrors({})
    setFormError('')
  }

  const handleFieldChange = (field) => (e) => {
    setForm((prev) => ({ ...prev, [field]: e.target.value }))
    if (fieldErrors[field]) {
      setFieldErrors((prev) => ({ ...prev, [field]: '' }))
    }
  }

  const handleFormSubmit = async (e) => {
    e.preventDefault()
    setFormError('')
    setBannerSuccess('')
    setBannerError('')

    const isEditing = editingEventId !== null
    const errors = validateEventForm(form, isEditing)
    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors)
      return
    }

    const payload = {
      eventCode: form.eventCode.trim(),
      name: form.name.trim(),
      venue: form.venue.trim(),
      category: form.category.trim(),
      eventDateTime: form.eventDateTime,
      ticketPrice: Number(form.ticketPrice),
      seatsAvailable: Number(form.seatsAvailable),
    }

    setSaving(true)
    try {
      if (isEditing) {
        const updated = await updateEvent(editingEventId, payload)
        setBannerSuccess(`Updated event "${updated.name}" (${updated.eventCode}).`)
      } else {
        const created = await createEvent(payload)
        setBannerSuccess(`Created event "${created.name}" (${created.eventCode}).`)
      }
      closeForm()
      await loadEvents()
    } catch (err) {
      if (err.fieldErrors) {
        setFieldErrors(err.fieldErrors)
      }
      setFormError(err.message || 'Could not save event.')
    } finally {
      setSaving(false)
    }
  }

  const handleAddSeats = async (eventId) => {
    setBannerError('')
    setBannerSuccess('')

    const rawValue = seatInputs[eventId] ?? ''
    const seats = Number(rawValue)
    if (!Number.isInteger(seats) || seats < 1) {
      setBannerError('Enter a whole number of seats (at least 1) to add.')
      return
    }

    setAddingSeatsId(eventId)
    try {
      const updated = await addSeatsToEvent(eventId, seats)
      setSeatInputs((prev) => ({ ...prev, [eventId]: '' }))
      setBannerSuccess(
        `Added ${seats} seat(s) to "${updated.name}". Available seats: ${updated.seatsAvailable}.`
      )
      await loadEvents()
    } catch (err) {
      setBannerError(err.message || 'Failed to add seats.')
    } finally {
      setAddingSeatsId(null)
    }
  }

  const handleDeleteEvent = async (event) => {
    setBannerError('')
    setBannerSuccess('')
    setDeletingId(event.id)

    try {
      await deleteEvent(event.id)
      setConfirmDeleteId(null)
      setBannerSuccess(`Deleted event "${event.name}" (${event.eventCode}).`)
      await loadEvents()
    } catch (err) {
      setBannerError(err.message || 'Failed to delete event.')
    } finally {
      setDeletingId(null)
    }
  }

  const isEditing = editingEventId !== null

  return (
    <section className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900 sm:text-3xl">
            Admin Event Management
          </h1>
          <p className="mt-1 text-sm text-slate-600">
            Create, edit, delete events, and manage seat inventory.
          </p>
        </div>

        <button
          type="button"
          onClick={formOpen && !isEditing ? closeForm : openCreateForm}
          className="inline-flex items-center justify-center rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white shadow-sm hover:bg-indigo-700"
        >
          {formOpen && !isEditing ? 'Close form' : '+ Create event'}
        </button>
      </div>

      {bannerSuccess && (
        <div
          className="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-900"
          role="status"
        >
          {bannerSuccess}
        </div>
      )}

      {bannerError && (
        <div
          className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800"
          role="alert"
        >
          {bannerError}
        </div>
      )}

      {formOpen && (
        <form
          onSubmit={handleFormSubmit}
          noValidate
          className="rounded-2xl border border-indigo-200 bg-white p-6 shadow-sm"
        >
          <div className="flex items-center justify-between border-b border-slate-100 pb-4">
            <h2 className="text-lg font-semibold text-slate-900">
              {isEditing ? 'Edit event' : 'Create new event'}
            </h2>
            <button
              type="button"
              onClick={closeForm}
              className="text-sm font-medium text-slate-500 hover:text-slate-700"
            >
              Cancel
            </button>
          </div>

          {formError && (
            <div
              className="mt-4 rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800"
              role="alert"
            >
              {formError}
            </div>
          )}

          <div className="mt-5 grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
            <div>
              <label htmlFor={`${formId}-code`} className="block text-xs font-semibold text-slate-700">
                Event code
              </label>
              <input
                id={`${formId}-code`}
                type="text"
                required
                value={form.eventCode}
                onChange={handleFieldChange('eventCode')}
                placeholder="EVT-101"
                className="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900"
              />
              {fieldErrors.eventCode && (
                <p className="mt-1 text-xs font-medium text-rose-600">{fieldErrors.eventCode}</p>
              )}
            </div>

            <div>
              <label htmlFor={`${formId}-name`} className="block text-xs font-semibold text-slate-700">
                Event name
              </label>
              <input
                id={`${formId}-name`}
                type="text"
                required
                value={form.name}
                onChange={handleFieldChange('name')}
                placeholder="Summer Music Festival"
                className="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900"
              />
              {fieldErrors.name && (
                <p className="mt-1 text-xs font-medium text-rose-600">{fieldErrors.name}</p>
              )}
            </div>

            <div>
              <label htmlFor={`${formId}-venue`} className="block text-xs font-semibold text-slate-700">
                Venue
              </label>
              <input
                id={`${formId}-venue`}
                type="text"
                required
                value={form.venue}
                onChange={handleFieldChange('venue')}
                placeholder="Pune Stadium"
                className="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900"
              />
              {fieldErrors.venue && (
                <p className="mt-1 text-xs font-medium text-rose-600">{fieldErrors.venue}</p>
              )}
            </div>

            <div>
              <label htmlFor={`${formId}-category`} className="block text-xs font-semibold text-slate-700">
                Category
              </label>
              <input
                id={`${formId}-category`}
                type="text"
                required
                value={form.category}
                onChange={handleFieldChange('category')}
                placeholder="CONCERT"
                className="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900"
              />
              {fieldErrors.category && (
                <p className="mt-1 text-xs font-medium text-rose-600">{fieldErrors.category}</p>
              )}
            </div>

            <div>
              <label htmlFor={`${formId}-datetime`} className="block text-xs font-semibold text-slate-700">
                Date and time
              </label>
              <input
                id={`${formId}-datetime`}
                type="datetime-local"
                required
                value={form.eventDateTime}
                onChange={handleFieldChange('eventDateTime')}
                className="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900"
              />
              {fieldErrors.eventDateTime && (
                <p className="mt-1 text-xs font-medium text-rose-600">{fieldErrors.eventDateTime}</p>
              )}
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label htmlFor={`${formId}-price`} className="block text-xs font-semibold text-slate-700">
                  Ticket price
                </label>
                <input
                  id={`${formId}-price`}
                  type="number"
                  min="0.01"
                  step="0.01"
                  required
                  value={form.ticketPrice}
                  onChange={handleFieldChange('ticketPrice')}
                  placeholder="500.00"
                  className="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900"
                />
                {fieldErrors.ticketPrice && (
                  <p className="mt-1 text-xs font-medium text-rose-600">{fieldErrors.ticketPrice}</p>
                )}
              </div>

              <div>
                <label htmlFor={`${formId}-seats`} className="block text-xs font-semibold text-slate-700">
                  Available seats
                </label>
                <input
                  id={`${formId}-seats`}
                  type="number"
                  min={isEditing ? 0 : 1}
                  step={1}
                  required
                  value={form.seatsAvailable}
                  onChange={handleFieldChange('seatsAvailable')}
                  placeholder="100"
                  className="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900"
                />
                {fieldErrors.seatsAvailable && (
                  <p className="mt-1 text-xs font-medium text-rose-600">
                    {fieldErrors.seatsAvailable}
                  </p>
                )}
              </div>
            </div>
          </div>

          <div className="mt-5 flex justify-end gap-3 border-t border-slate-100 pt-4">
            <button
              type="button"
              onClick={closeForm}
              className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={saving}
              className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white shadow-xs hover:bg-indigo-700 disabled:opacity-60"
            >
              {saving
                ? 'Saving...'
                : isEditing
                  ? 'Save changes'
                  : 'Create event'}
            </button>
          </div>
        </form>
      )}

      {loading ? (
        <LoadingState message="Loading events..." />
      ) : loadError ? (
        <ErrorState
          title="Unable to load events"
          message={loadError}
          onRetry={loadEvents}
        />
      ) : events.length === 0 ? (
        <EmptyState
          title="No events created yet"
          description="Create your first event to start selling tickets."
          actionLabel="Create event"
          onAction={openCreateForm}
        />
      ) : (
        <div className="space-y-4">
          {events.map((event) => {
            const isPast = new Date(event.eventDateTime) <= new Date()
            const isConfirmingDelete = confirmDeleteId === event.id
            const isDeleting = deletingId === event.id
            const isAdding = addingSeatsId === event.id

            return (
              <article
                key={event.id}
                className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
              >
                <div className="flex flex-col gap-4 lg:flex-row lg:items-center lg:justify-between">
                  <div className="space-y-1">
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="font-mono text-xs font-semibold text-indigo-700">
                        {event.eventCode}
                      </span>
                      <span className="rounded-md bg-slate-100 px-2 py-0.5 text-xs font-medium text-slate-700">
                        {event.category}
                      </span>
                      <span
                        className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                          isPast
                            ? 'bg-slate-100 text-slate-600'
                            : 'bg-emerald-50 text-emerald-700'
                        }`}
                      >
                        {isPast ? 'Started / Past' : 'Upcoming'}
                      </span>
                    </div>

                    <h2 className="text-lg font-semibold text-slate-900">{event.name}</h2>
                    <p className="text-sm text-slate-600">
                      {event.venue} • {formatEventDateTime(event.eventDateTime)} •{' '}
                      <strong className="text-slate-900">
                        {formatCurrency(event.ticketPrice)}
                      </strong>{' '}
                      • <strong className="text-slate-900">{event.seatsAvailable}</strong> seats
                      available
                    </p>
                  </div>

                  <div className="flex flex-wrap items-center gap-2">
                    <div className="flex items-center gap-1.5 rounded-lg border border-slate-200 bg-slate-50 p-1">
                      <label htmlFor={`add-seats-${event.id}`} className="sr-only">
                        Seats to add for {event.name}
                      </label>
                      <input
                        id={`add-seats-${event.id}`}
                        type="number"
                        min={1}
                        step={1}
                        placeholder="+ Seats"
                        value={seatInputs[event.id] ?? ''}
                        onChange={(e) =>
                          setSeatInputs((prev) => ({
                            ...prev,
                            [event.id]: e.target.value,
                          }))
                        }
                        className="w-22 rounded-md border border-slate-300 bg-white px-2.5 py-1 text-xs text-slate-900"
                      />
                      <button
                        type="button"
                        disabled={isAdding}
                        onClick={() => handleAddSeats(event.id)}
                        className="rounded-md bg-slate-800 px-2.5 py-1 text-xs font-semibold text-white hover:bg-slate-900 disabled:opacity-60"
                      >
                        {isAdding ? 'Adding...' : 'Add seats'}
                      </button>
                    </div>

                    <button
                      type="button"
                      onClick={() => openEditForm(event)}
                      className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                    >
                      Edit
                    </button>

                    {isConfirmingDelete ? (
                      <div className="flex items-center gap-1.5">
                        <button
                          type="button"
                          disabled={isDeleting}
                          onClick={() => handleDeleteEvent(event)}
                          className="rounded-lg bg-rose-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-rose-700 disabled:opacity-60"
                        >
                          {isDeleting ? 'Deleting...' : 'Confirm delete'}
                        </button>
                        <button
                          type="button"
                          disabled={isDeleting}
                          onClick={() => setConfirmDeleteId(null)}
                          className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
                        >
                          Cancel
                        </button>
                      </div>
                    ) : (
                      <button
                        type="button"
                        onClick={() => {
                          setBannerError('')
                          setConfirmDeleteId(event.id)
                        }}
                        className="rounded-lg border border-rose-300 bg-white px-3 py-1.5 text-xs font-semibold text-rose-700 hover:bg-rose-50"
                      >
                        Delete
                      </button>
                    )}
                  </div>
                </div>
              </article>
            )
          })}
        </div>
      )}
    </section>
  )
}
