import { apiRequest } from './apiClient'

export async function registerUser({ email, password }) {
  return apiRequest('/api/auth/register', {
    method: 'POST',
    body: { email, password },
  })
}

export async function loginUser({ email, password }) {
  return apiRequest('/api/auth/login', {
    method: 'POST',
    body: { email, password },
  })
}
