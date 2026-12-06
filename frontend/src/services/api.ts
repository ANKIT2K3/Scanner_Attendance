export class ApiError extends Error {
  constructor(message: string, public code: string, public status: number) { super(message) }
}

type RequestOptions = Omit<RequestInit, 'body'> & { body?: unknown; csrfToken?: string }
export async function api<T>(path: string, { body, csrfToken, ...options }: RequestOptions = {}): Promise<T> {
  let response: Response
  try {
    response = await fetch('/api' + path, {
      ...options, credentials: 'same-origin', cache: 'no-store',
      headers: { Accept: 'application/json', ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}), ...(csrfToken ? { 'X-CSRF-Token': csrfToken } : {}) },
      ...(body !== undefined ? { body: JSON.stringify(body) } : {}),
    })
  } catch (error) {
    if (error instanceof DOMException && error.name === 'AbortError') throw error
    throw new ApiError('Unable to connect. Please try again.', 'NETWORK_ERROR', 0)
  }
  let payload
  try { payload = await response.json() } catch { throw new ApiError('The server is unavailable. Please try again.', 'SERVER_ERROR', response.status) }
  if (!response.ok || !payload.success) throw new ApiError(payload.error?.message || 'Something went wrong.', payload.error?.code || 'REQUEST_FAILED', response.status)
  return payload.data as T
}
export const errorMessage = (error: unknown) => error instanceof Error ? error.message : 'Something went wrong. Please try again.'

