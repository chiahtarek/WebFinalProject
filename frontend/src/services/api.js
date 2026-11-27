export class ApiError extends Error {
  constructor(status, problem) {
    const fields = Object.entries(problem.fields ?? {}).map(([key, message]) => `${key}: ${message}`)
    super(fields.length ? fields.join(' · ') : problem.detail ?? `Request failed (${status}).`)
    this.status = status
    this.problem = problem
  }
}

async function request(path, options = {}) {
  const response = await fetch(`/api${path}`, {
    ...options,
    headers: { Accept: 'application/json', ...options.headers },
  })
  if (response.status === 204) return null
  const data = await response.json().catch(() => ({}))
  if (!response.ok) throw new ApiError(response.status, data)
  return data
}

export function read(path, query = {}, signal) {
  const params = new URLSearchParams()
  for (const [key, value] of Object.entries(query)) {
    if (value !== '' && value != null) params.set(key, value)
  }
  return request(params.size ? `${path}?${params}` : path, { signal })
}

export async function write(method, path, body) {
  const csrf = await request('/auth/csrf')
  const headers = { [csrf.header]: csrf.token }
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  return request(path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) })
}
