import { useId, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { registerUser } from '../services/authService'

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

function validateRegistration({ email, password }) {
  const errors = {}
  if (!email.trim()) {
    errors.email = 'Enter an email address.'
  } else if (!EMAIL_PATTERN.test(email.trim())) {
    errors.email = 'Enter an email address in the format you@example.com.'
  }

  if (!password) {
    errors.password = 'Enter a password.'
  } else if (password.length < 8) {
    errors.password = 'Password must contain at least 8 characters.'
  }
  return errors
}

export default function RegisterPage() {
  const formId = useId()
  const navigate = useNavigate()

  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [touched, setTouched] = useState({ email: false, password: false })
  const [submitted, setSubmitted] = useState(false)
  const [serverError, setServerError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  const errors = validateRegistration({ email, password })
  const showEmailError = (touched.email || submitted) && errors.email
  const showPasswordError = (touched.password || submitted) && errors.password

  const handleSubmit = async (event) => {
    event.preventDefault()
    setSubmitted(true)
    setServerError('')

    if (Object.keys(errors).length > 0) {
      return
    }

    setSubmitting(true)
    try {
      await registerUser({ email: email.trim(), password })
      navigate('/login', {
        replace: true,
        state: {
          registeredMessage: 'Account created successfully. Please sign in.',
        },
      })
    } catch (err) {
      setServerError(err.message || 'Registration failed. Please try again.')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="mx-auto max-w-md py-6 sm:py-10">
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
        <h1 className="text-2xl font-bold tracking-tight text-slate-900">
          Create your account
        </h1>
        <p className="mt-1.5 text-sm text-slate-600">
          Register to book upcoming events and manage your tickets.
        </p>

        {serverError && (
          <div
            className="mt-5 rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800"
            role="alert"
          >
            {serverError}
          </div>
        )}

        <form onSubmit={handleSubmit} noValidate className="mt-6 space-y-5">
          <div>
            <label htmlFor={`${formId}-email`} className="block text-sm font-medium text-slate-800">
              Email address
            </label>
            <span id={`${formId}-email-hint`} className="mt-0.5 block text-xs text-slate-500">
              Format: you@example.com
            </span>
            <input
              id={`${formId}-email`}
              name="email"
              type="email"
              required
              spellCheck={false}
              autoComplete="username"
              enterKeyHint="next"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              onBlur={() => setTouched((prev) => ({ ...prev, email: true }))}
              aria-invalid={Boolean(showEmailError)}
              aria-describedby={
                showEmailError
                  ? `${formId}-email-hint ${formId}-email-error`
                  : `${formId}-email-hint`
              }
              className="mt-1.5 block w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm text-slate-900 shadow-xs focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
            />
            {showEmailError && (
              <p id={`${formId}-email-error`} className="mt-1.5 text-xs font-medium text-rose-600">
                {errors.email}
              </p>
            )}
          </div>

          <div>
            <div className="flex items-center justify-between">
              <label htmlFor={`${formId}-password`} className="block text-sm font-medium text-slate-800">
                Password
              </label>
              <button
                type="button"
                aria-pressed={showPassword}
                onClick={() => setShowPassword((prev) => !prev)}
                className="text-xs font-medium text-indigo-600 hover:text-indigo-700"
              >
                {showPassword ? 'Hide password' : 'Show password'}
              </button>
            </div>
            <span id={`${formId}-password-hint`} className="mt-0.5 block text-xs text-slate-500">
              Must be at least 8 characters long.
            </span>
            <input
              id={`${formId}-password`}
              name="password"
              type={showPassword ? 'text' : 'password'}
              required
              minLength={8}
              autoComplete="new-password"
              enterKeyHint="done"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              onBlur={() => setTouched((prev) => ({ ...prev, password: true }))}
              aria-invalid={Boolean(showPasswordError)}
              aria-describedby={
                showPasswordError
                  ? `${formId}-password-hint ${formId}-password-error`
                  : `${formId}-password-hint`
              }
              className="mt-1.5 block w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm text-slate-900 shadow-xs focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
            />
            {showPasswordError && (
              <p id={`${formId}-password-error`} className="mt-1.5 text-xs font-medium text-rose-600">
                {errors.password}
              </p>
            )}
          </div>

          <button
            type="submit"
            disabled={submitting}
            className="w-full rounded-lg bg-indigo-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm transition-colors hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-60"
          >
            {submitting ? 'Creating account...' : 'Create account'}
          </button>
        </form>

        <p className="mt-6 text-center text-sm text-slate-600">
          Already have an account?{' '}
          <Link to="/login" className="font-semibold text-indigo-600 hover:text-indigo-700">
            Sign in
          </Link>
        </p>
      </div>
    </div>
  )
}
