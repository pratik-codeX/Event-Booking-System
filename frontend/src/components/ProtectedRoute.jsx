import { Link, useLocation } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'

export default function ProtectedRoute({ children, requireAdmin = false }) {
  const { isAuthenticated, isAdmin } = useAuth()
  const location = useLocation()

  if (!isAuthenticated) {
    return (
      <div className="mx-auto max-w-md py-10">
        <div className="rounded-2xl border border-slate-200 bg-white p-6 text-center shadow-sm">
          <h1 className="text-lg font-bold text-slate-900">Sign in required</h1>
          <p className="mt-1.5 text-sm text-slate-600">
            Please sign in to access this page.
          </p>
          <Link
            to="/login"
            state={{ from: location }}
            className="mt-4 inline-flex items-center rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700"
          >
            Go to sign in
          </Link>
        </div>
      </div>
    )
  }

  if (requireAdmin && !isAdmin) {
    return (
      <div className="mx-auto max-w-md py-10">
        <div className="rounded-2xl border border-rose-200 bg-rose-50 p-6 text-center">
          <h1 className="text-lg font-bold text-rose-900">Administrator access required</h1>
          <p className="mt-1.5 text-sm text-rose-700">
            Your account does not have permission to manage events.
          </p>
          <Link
            to="/"
            className="mt-4 inline-flex items-center rounded-lg border border-rose-300 bg-white px-4 py-2 text-sm font-semibold text-rose-800 hover:bg-rose-100"
          >
            Back to events
          </Link>
        </div>
      </div>
    )
  }

  return children
}
