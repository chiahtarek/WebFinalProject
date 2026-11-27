import { useState } from 'react'

export default function ListingPhoto({ value, alt, loading }) {
  const [failed, setFailed] = useState(false)
  const source = value?.trim()
  const isImageSource = /^(https?:\/\/|data:image\/)/i.test(source ?? '')

  return !failed && isImageSource
    ? <img src={source} alt={alt} loading={loading} referrerPolicy="no-referrer" onError={() => setFailed(true)} />
    : <span className="photo-placeholder">Photo unavailable</span>
}
