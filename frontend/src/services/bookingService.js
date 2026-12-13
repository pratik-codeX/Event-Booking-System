import { apiRequest } from './apiClient'

export async function bookTickets(eventId, tickets) {
  return apiRequest(`/api/events/${eventId}/book`, {
    method: 'POST',
    body: { tickets },
    auth: true,
  })
}

export async function getMyBookings() {
  return apiRequest('/api/bookings/me', {
    auth: true,
  })
}

export async function cancelBooking(bookingId) {
  return apiRequest(`/api/bookings/${bookingId}/cancel`, {
    method: 'POST',
    auth: true,
  })
}
