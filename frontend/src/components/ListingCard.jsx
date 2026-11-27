import { Link } from 'react-router-dom'
import { addressLine, money } from './format'
import ListingPhoto from './ListingPhoto'

export function Rating({ listing }) {
  return listing.reviewCount
    ? <span className="rating" aria-label={`${listing.averageRating.toFixed(1)} out of 5`}>
      <span aria-hidden="true">★</span> {listing.averageRating.toFixed(1)} <small>({listing.reviewCount})</small>
    </span>
    : <span className="muted">No reviews</span>
}

export default function ListingCard({ listing, children }) {
  return <article className="listing-card">
    <Link to={`/properties/${listing.id}`} className="card-link">
      <div className="card-image">
        <ListingPhoto key={listing.photos[0]} value={listing.photos[0]} loading="lazy" alt="" />
      </div>
      <div className="card-body">
        <div className="row spread"><h3>{listing.title}</h3><Rating listing={listing} /></div>
        <p className="muted address">{addressLine(listing.address)}</p>
        {listing.distanceKm != null && <p className="muted">{listing.distanceKm.toFixed(1)} km away</p>}
        <p className="rate"><strong>{money(listing.nightlyPrice, listing.currency)}</strong> <span> / night</span></p>
      </div>
    </Link>
    {children && <div className="card-actions">{children}</div>}
  </article>
}
