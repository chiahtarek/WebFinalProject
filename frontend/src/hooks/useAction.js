import { useState } from 'react'

export function useAction() {
  const [pending, setPending] = useState(false)
  const [error, setError] = useState('')

  async function run(task) {
    setPending(true)
    setError('')
    try {
      return await task()
    } catch (failure) {
      setError(failure.message)
    } finally {
      setPending(false)
    }
  }

  return { pending, error, setError, run }
}
