import { apiRequest } from './apiClient'

function toIsoDateTime(dateValue, boundaryTime) {
  if (!dateValue) return ''
  if (dateValue.includes('T')) {
    return dateValue.length === 16 ? `${dateValue}:00` : dateValue
  }
  return `${dateValue}T${boundaryTime}`
}

export async function getUpcomingEvents() {
  return apiRequest('/api/events')
}

export async function getAllEventsForAdmin() {
  return apiRequest('/api/events/search?upcomingOnly=false')
}

export async function searchEvents(filters = {}) {
  const params = new URLSearchParams()

  if (filters.name?.trim()) params.set('name', filters.name.trim())
  if (filters.venue?.trim()) params.set('venue', filters.venue.trim())
  if (filters.category?.trim()) params.set('category', filters.category.trim())
  if (filters.startDate) params.set('startDate', toIsoDateTime(filters.startDate, '00:00:00'))
  if (filters.endDate) params.set('endDate', toIsoDateTime(filters.endDate, '23:59:59'))
  if (filters.minPrice !== '' && filters.minPrice !== undefined && filters.minPrice !== null) {
    params.set('minPrice', String(filters.minPrice))
  }
  if (filters.maxPrice !== '' && filters.maxPrice !== undefined && filters.maxPrice !== null) {
    params.set('maxPrice', String(filters.maxPrice))
  }

  const query = params.toString()
  return apiRequest(query ? `/api/events/search?${query}` : '/api/events')
}

export async function createEvent(payload) {
  return apiRequest('/api/events', {
    method: 'POST',
    body: {
      ...payload,
      eventDateTime: toIsoDateTime(payload.eventDateTime, '00:00:00'),
    },
    auth: true,
  })
}

export async function updateEvent(eventId, payload) {
  return apiRequest(`/api/events/${eventId}`, {
    method: 'PUT',
    body: {
      ...payload,
      eventDateTime: toIsoDateTime(payload.eventDateTime, '00:00:00'),
    },
    auth: true,
  })
}

export async function deleteEvent(eventId) {
  return apiRequest(`/api/events/${eventId}`, {
    method: 'DELETE',
    auth: true,
  })
}

export async function addSeatsToEvent(eventId, seats) {
  return apiRequest(`/api/events/${eventId}/add-seats`, {
    method: 'POST',
    body: { seats },
    auth: true,
  })
}
