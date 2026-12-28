/** An API request that failed, with a message that can be shown to the user. */
export class ApiError extends Error {
  /** HTTP status, or null if the server couldn't be reached. */
  readonly status: number | null
  /** A message for each invalid field, by field name. Empty unless validation failed. */
  readonly fieldErrors: Record<string, string>

  constructor(message: string, status: number | null, fieldErrors: Record<string, string> = {}) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

type ApiRequest = {
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE'
  /** Sent as JSON. */
  body?: unknown
  signal?: AbortSignal
}

/** The parts of the backend's ProblemDetail that the app uses. */
type ProblemDetail = {
  detail?: string
  errors?: Record<string, string>
}

let onUnauthorized: () => void = () => {}

/** Sets what happens when the API answers 401. Sign-in will use this to send the user to log in. */
export function setUnauthorizedHandler(handler: () => void) {
  onUnauthorized = handler
}

/**
 * Sends a request to the API and returns the parsed JSON, or undefined for 204 No Content.
 * Every API call goes through here. Throws ApiError if the request fails, except when it was
 * aborted, which keeps the browser's own AbortError.
 */
export async function apiFetch<T>(path: string, { method = 'GET', body, signal }: ApiRequest = {}): Promise<T> {
  const response = await send(path, {
    method,
    signal,
    headers: body === undefined ? undefined : { 'Content-Type': 'application/json' },
    body: body === undefined ? undefined : JSON.stringify(body),
  })
  if (response.status === 401) {
    onUnauthorized()
  }
  if (!response.ok) {
    throw await toApiError(response)
  }
  return response.status === 204 ? (undefined as T) : response.json()
}

async function send(path: string, init: RequestInit): Promise<Response> {
  try {
    return await fetch(path, init)
  } catch (error) {
    if (init.signal?.aborted) throw error
    throw new ApiError("Couldn't reach BookTree. Check your connection and try again.", null)
  }
}

async function toApiError(response: Response): Promise<ApiError> {
  // The body may not be a ProblemDetail, for example when a proxy answers instead of the backend.
  const problem: ProblemDetail | null = await response.json().catch(() => null)
  const message = problem?.detail ?? `Something went wrong (HTTP ${response.status}). Please try again.`
  return new ApiError(message, response.status, problem?.errors)
}

/** The message to show the user for anything a request can throw. */
export function errorMessage(error: unknown): string {
  return error instanceof Error ? error.message : String(error)
}
