import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { useAction } from '../hooks/useAction'
import { write } from '../services/api'
import { localDate, money, stayLength } from './format'
import { ErrorMessage, Field } from './ui'

export default function BookingForm({ listing }) {
  const { profile, loading } = useAuth()
  const location = useLocation()
  const navigate = useNavigate()
  const action = useAction()
  const [checkIn, setCheckIn] = useState('')
  const [checkOut, setCheckOut] = useState('')
  const [guests, setGuests] = useState(1)
  const [nightlyPrice, setNightlyPrice] = useState(listing.nightlyPrice)
  const today = localDate(listing.timeZone)
  const nights = stayLength(checkIn, checkOut)
  const totalCents = Math.round(nightlyPrice * 100) * nights
  const total = totalCents / 100
  const ownListing = profile?.id === listing.ownerId

  return <aside className="panel booking-panel">
    <h2>{money(nightlyPrice, listing.currency)} <small className="muted">/ night</small></h2>
    <p className="muted">Up to {listing.maxGuests} guests</p>
    {ownListing ? <p>You host this listing.</p> : <form className="form-stack" onSubmit={event => {
      event.preventDefault()
      action.run(async () => {
        try {
          await write('POST', `/properties/${listing.id}/reservations`, { checkIn, checkOut, guests, expectedTotal: total })
          navigate('/stays')
        } catch (error) {
          if (error.problem?.code === 'PRICE_CHANGED') setNightlyPrice(error.problem.nightlyPrice)
          throw error
        }
      })
    }}>
      <div className="form-grid">
        <Field label="Check-in"><input name="checkIn" type="date" value={checkIn} min={today}
          onChange={event => setCheckIn(event.target.value)} required /></Field>
        <Field label="Check-out"><input name="checkOut" type="date" value={checkOut} min={checkIn || today}
          onChange={event => setCheckOut(event.target.value)} required /></Field>
      </div>
      <Field label="Guests"><input name="guests" type="number" value={guests} min={1} max={listing.maxGuests}
        onChange={event => setGuests(event.target.valueAsNumber || '')} required /></Field>
      {!!nights && <div className="row spread booking-total">
        <span>{nights} {nights === 1 ? 'night' : 'nights'}</span>
        <strong>{money(total, listing.currency)} total</strong>
      </div>}
      <ErrorMessage message={action.error} />
      {loading ? <p role="status">Loading session…</p> : profile
        ? <button className="button primary" disabled={action.pending || !nights || nights > 365} type="submit">
          Confirm reservation
        </button>
        : <Link to="/login" className="button primary" state={{ from: location.pathname }}>Sign in to book</Link>}
    </form>}
  </aside>
}
