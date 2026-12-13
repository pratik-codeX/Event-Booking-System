import { isTokenExpired } from '../utils/jwt'

const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080').replace(/\/$/, '')
const TOKEN_STORAGE_KEY = 'stagepass_jwt'

export class ApiError extends Error {
  constructor(message, status, fieldErrors = null) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

export function getStoredToken() {
  return localStorage.getItem(TOKEN_STORAGE_KEY)
}

export function setStoredToken(token) {
  localStorage.setItem(TOKEN_STORAGE_KEY, token)
}

export function clearStoredToken() {
  localStorage.removeItem(TOKEN_STORAGE_KEY)
}

function notifySessionExpired() {
  clearStoredToken()
  window.dispatchEvent(new CustomEvent('auth:expired'))
}

export async function apiRequest(path, options = {}) {
  const { method = 'GET', body, auth = false, headers = {} } = options

  const requestHeaders = { ...headers }
  if (body !== undefined) {
    requestHeaders['Content-Type'] = 'application/json'
  }

  const token = getStoredToken()
  if (auth || token) {
    if (token && isTokenExpired(token)) {
      notifySessionExpired()
      if (auth) {
        throw new ApiError('Your session has expired. Please sign in again.', 401)
      }
    } else if (token && auth) {
      requestHeaders.Authorization = `Bearer ${token}`
    }
  }

  let response
  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      method,
      headers: requestHeaders,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    })
  } catch {
    throw new ApiError(
      'Unable to reach the server. Please verify the backend is running.',
      0
    )
  }

  if (response.status === 401 && auth) {
    notifySessionExpired()
  }

  if (response.status === 204) {
    return null
  }

  const contentType = response.headers.get('content-type') || ''
  let data = null
  if (contentType.includes('application/json')) {
    data = await response.json().catch(() => null)
  } else {
    const text = await response.text().catch(() => '')
    data = text ? { message: text } : null
  }

  if (!response.ok) {
    const message =
      data?.message ||
      (response.status === 401
        ? 'Authentication required. Please sign in.'
        : response.status === 403
          ? 'You do not have permission to perform this action.'
          : `Request failed with status ${response.status}`)
    throw new ApiError(message, response.status, data?.errors ?? null)
  }

  return data
}
