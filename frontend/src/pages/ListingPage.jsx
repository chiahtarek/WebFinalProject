import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { Rating } from '../components/ListingCard'
import BookingForm from '../components/BookingForm'
import ListingDistance from '../components/ListingDistance'
import PhotoGallery from '../components/PhotoGallery'
import PropertyMap from '../components/PropertyMap'
import { addressLine } from '../components/format'
import { Pagination, ResourceState } from '../components/ui'
import { useAuth } from '../context/AuthContext'
import { useResource } from '../hooks/useResource'

function Reviews({ id, listing }) {
  const [page, setPage] = useState(0)
  const result = useResource(`/properties/${id}/reviews`, { page })
  return <section className="detail-section">
    <div className="row spread"><h2>Guest reviews</h2><Rating listing={listing} /></div>
    <ResourceState result={result}>{data => <>
      {data.items.length ? data.items.map(review => <article key={review.id} className="review">
        <div className="row spread">
          <strong>{review.guestName}</strong><span className="rating" aria-label={`${review.rating} out of 5`}>
            <span aria-hidden="true">{'★'.repeat(review.rating)}</span>
          </span>
        </div>
        {review.comment && <p className="long-text">{review.comment}</p>}
        <small className="muted">{new Date(review.createdAt).toLocaleDateString()}</small>
      </article>) : <p className="muted">No guest reviews yet.</p>}
      <Pagination data={data} onChange={setPage} />
    </>}</ResourceState>
  </section>
}

export default function ListingPage() {
  const { id } = useParams()
  const { profile, loading } = useAuth()
  const result = useResource(`/properties/${id}`, {}, profile?.id)
  return <article className="listing-details">
    <Link to="/" className="back-link">All stays</Link>
    <ResourceState result={result}>{listing => <>
      <header className="detail-heading">
        <h1>{listing.title}</h1>
        <div className="row wrap"><Rating listing={listing} /><p>{addressLine(listing.address)}</p>
          {!loading && <ListingDistance key={`${listing.id}:${profile?.id ?? 'guest'}`} listingId={listing.id} />}
        </div>
      </header>
      <PhotoGallery key={listing.id} listing={listing} />
      <div className="detail-grid">
        <div>
          <section className="detail-section">
            <h2>About this stay</h2><p className="long-text">{listing.description}</p>
          </section>
          <section className="detail-section">
            <h2>Location</h2><p>{addressLine(listing.address)}</p><PropertyMap listings={[listing]} />
          </section>
          <Reviews key={id} id={id} listing={listing} />
        </div>
        <BookingForm key={listing.id} listing={listing} />
      </div>
    </>}</ResourceState>
  </article>
}
