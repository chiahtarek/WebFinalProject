export function ErrorMessage({ message }) {
  return message ? <p className="feedback error" role="alert">{message}</p> : null
}

export function ResourceState({ result, children }) {
  if (result.loading) return <p className="feedback" role="status">Loading…</p>
  if (result.error) return <ErrorMessage message={result.error} />
  return children(result.data)
}

export function Pagination({ data, onChange }) {
  if (data.totalPages < 2 && !data.page) return null
  return <nav className="pagination" aria-label="Page controls">
    <button className="button secondary" disabled={!data.page} onClick={() => onChange(data.page - 1)}>Previous</button>
    <span>Page {data.page + 1} of {Math.max(data.totalPages, 1)}</span>
    <button className="button secondary" disabled={data.page + 1 >= data.totalPages}
      onClick={() => onChange(data.page + 1)}>Next</button>
  </nav>
}

export function Field({ label, children }) {
  return <label className="field"><span>{label}</span>{children}</label>
}

export function Empty({ title, children }) {
  return <div className="empty"><h2>{title}</h2>{children}</div>
}
