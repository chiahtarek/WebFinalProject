import { useState } from 'react'
import ListingPhoto from './ListingPhoto'

export default function PhotoGallery({ listing }) {
  const [selected, setSelected] = useState(0)
  const value = listing.photos[selected]
  return <div className="gallery">
    <div className="gallery-main">
      <ListingPhoto key={value} value={value} alt={`${listing.title}, photo ${selected + 1}`} />
    </div>
    {listing.photos.length > 1 && <div className="gallery-thumbs">
      {listing.photos.map((url, index) => <button key={index} type="button"
        aria-label={`Show photo ${index + 1}`} aria-pressed={index === selected} onClick={() => setSelected(index)}>
        <ListingPhoto key={url} value={url} alt="" loading="lazy" />
      </button>)}
    </div>}
  </div>
}
