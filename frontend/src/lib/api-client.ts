import type { AuthResponse, ProblemDetailError } from '@/types/api'

const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL as string | undefined) || '/api/v1'

let inMemoryAccessToken: string | null = null
let refreshPromise: Promise<AuthResponse | null> | null = null
let onSessionExpired: (() => void) | null = null

/**
 * Lightweight DB-free pre-warm ping so Render starts waking up while the user
 * types their credentials (does not wake Neon PostgreSQL).
 */
export function warmUpBackend(): void {
  void fetch(`${API_BASE_URL}/ping`, {
    method: 'GET',
    headers: { Accept: 'application/json' },
  }).catch(() => {
    // Silent best-effort pre-warm
  })
}

export function setAccessToken(token: string | null) {
  inMemoryAccessToken = token
}

export function getAccessToken(): string | null {
  return inMemoryAccessToken
}

export function registerSessionExpiredHandler(handler: () => void) {
  onSessionExpired = handler
}

export class ApiError extends Error {
  status: number
  code?: string
  fieldErrors?: Record<string, string>

  constructor(status: number, message: string, code?: string, fieldErrors?: Record<string, string>) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.code = code
    this.fieldErrors = fieldErrors
  }
}

async function parseError(response: Response): Promise<ApiError> {
  try {
    const body = (await response.json()) as ProblemDetailError
    return new ApiError(
      response.status,
      body.detail || body.title || `Request failed (${response.status})`,
      body.code,
      body.errors,
    )
  } catch {
    const friendly =
      response.status >= 500
        ? 'Backend server is still starting or unreachable. Please wait a few seconds and try again.'
        : `Request failed (${response.status})`
    return new ApiError(response.status, friendly)
  }
}

/**
 * Single-flight refresh token rotation.
 * Safe against React StrictMode double-mounts and concurrent API 401s so the same
 * refresh cookie is NEVER sent twice in parallel (which would trigger replay revocation).
 */
export function refreshAccessToken(): Promise<AuthResponse | null> {
  if (refreshPromise) {
    return refreshPromise
  }
  refreshPromise = (async () => {
    try {
      const response = await fetch(`${API_BASE_URL}/auth/refresh`, {
        method: 'POST',
        credentials: 'include',
        headers: { Accept: 'application/json' },
      })
      if (response.status === 401 || response.status === 403) {
        setAccessToken(null)
        return null
      }
      if (!response.ok) {
        // Transient server error (5xx) — do NOT wipe current token or log user out.
        throw new Error(`Refresh returned ${response.status}`)
      }
      const data = (await response.json()) as AuthResponse
      setAccessToken(data.accessToken)
      return data
    } finally {
      // Keep the promise briefly clearable on next call
      refreshPromise = null
    }
  })()
  return refreshPromise
}

interface RequestOptions extends Omit<RequestInit, 'body'> {
  body?: unknown
  skipAuth?: boolean
}

export async function apiRequest<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { body, skipAuth = false, headers: customHeaders, ...rest } = options

  const makeFetch = async (token: string | null) => {
    const headers = new Headers(customHeaders)
    headers.set('Accept', 'application/json')
    if (body !== undefined && !(body instanceof FormData)) {
      headers.set('Content-Type', 'application/json')
    }
    if (!skipAuth && token) {
      headers.set('Authorization', `Bearer ${token}`)
    }
    return fetch(`${API_BASE_URL}${path}`, {
      ...rest,
      credentials: 'include',
      headers,
      body:
        body === undefined
          ? undefined
          : body instanceof FormData
            ? body
            : JSON.stringify(body),
    })
  }

  let response = await makeFetch(inMemoryAccessToken)

  if (response.status === 401 && !skipAuth && !path.startsWith('/auth/')) {
    try {
      const refreshed = await refreshAccessToken()
      if (refreshed?.accessToken) {
        response = await makeFetch(refreshed.accessToken)
      } else if (onSessionExpired) {
        onSessionExpired()
      }
    } catch {
      // Network/5xx hiccup while refreshing — do not force logout
    }
  }

  if (!response.ok) {
    throw await parseError(response)
  }

  if (response.status === 204) {
    return undefined as T
  }

  return (await response.json()) as T
}
