import { useEffect, useState } from 'react'
import { read } from '../services/api'

export function useResource(path, query = {}, revision = 0) {
  const serialized = JSON.stringify(query)
  const key = JSON.stringify([path, serialized, revision])
  const [result, setResult] = useState({ key: null })
  useEffect(() => {
    const controller = new AbortController()
    read(path, JSON.parse(serialized), controller.signal)
      .then(data => setResult({ key, data }))
      .catch(error => {
        if (!controller.signal.aborted) setResult({ key, error: error.message })
      })
    return () => controller.abort()
  }, [path, serialized, key])
  return result.key === key ? result : { loading: true }
}
