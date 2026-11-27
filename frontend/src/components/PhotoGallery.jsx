import { useState } from 'react'

export default function PhotoGallery({ listing }) {
  const [selected, setSelected] = useState(0)
  return <div className="gallery">
    <div className="gallery-main">
      <img src={listing.photos[selected]} alt={`${listing.title}, photo ${selected + 1}`} referrerPolicy="no-referrer" />
    </div>
    {listing.photos.length > 1 && <div className="gallery-thumbs">
      {listing.photos.map((url, index) => <button key={index} type="button"
        aria-label={`Show photo ${index + 1}`} aria-pressed={index === selected} onClick={() => setSelected(index)}>
        <img src={url} alt="" loading="lazy" referrerPolicy="no-referrer" />
      </button>)}
    </div>}
  </div>
}
