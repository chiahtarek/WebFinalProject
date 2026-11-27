import { useState } from 'react'
import { money } from './format'
import { ErrorMessage, Field } from './ui'
import { useAction } from '../hooks/useAction'
import { write } from '../services/api'

function ReviewForm({ stay, refresh, close }) {
  const action = useAction()
  return <form className="form-stack" onSubmit={event => {
    event.preventDefault()
    const values = new FormData(event.currentTarget)
    action.run(async () => {
      await write('POST', `/me/reservations/${stay.id}/review`, {
        rating: Number(values.get('rating')), comment: values.get('comment'),
      })
      close()
      refresh()
    })
  }}>
    <Field label="Rating">
      <select name="rating" required defaultValue="">
        <option value="" disabled>Choose a rating</option>
        {[5, 4, 3, 2, 1].map(value => <option key={value} value={value}>{value} out of 5</option>)}
      </select>
    </Field>
    <Field label="Comment (optional)"><textarea name="comment" maxLength={2000} rows={3} /></Field>
    <ErrorMessage message={action.error} />
    <div className="row wrap">
      <button className="button primary" disabled={action.pending}>Publish review</button>
      <button className="button secondary" type="button" disabled={action.pending} onClick={close}>Close</button>
    </div>
  </form>
}

export default function StayCard({ stay, host, refresh }) {
  const [review, setReview] = useState(false)
  const [cancel, setCancel] = useState(false)
  const action = useAction()
  const status = { CONFIRMED: 'Confirmed', CANCELLED: 'Cancelled', COMPLETED: 'Completed' }[stay.status]

  return <article className="panel stay-card">
    <div className="row spread wrap"><h3>{stay.propertyTitle}</h3><span className="status">{status}</span></div>
    <p className="muted">{stay.propertyAddress}</p>
    <dl className="stay-meta">
      <div><dt>Check-in</dt><dd>{stay.checkIn}</dd></div>
      <div><dt>Check-out</dt><dd>{stay.checkOut}</dd></div>
      <div><dt>Guests</dt><dd>{stay.guests}</dd></div>
      {host && <div><dt>Booked by</dt><dd>{stay.guestName}</dd></div>}
      <div><dt>Total</dt><dd>{money(stay.total, stay.currency)}</dd></div>
    </dl>
    {!host && stay.reviewed && <p className="muted">Review submitted</p>}
    {stay.canReview && !review && <button className="button secondary" onClick={() => setReview(true)}>Leave a review</button>}
    {stay.canReview && review && <ReviewForm stay={stay} refresh={refresh} close={() => setReview(false)} />}
    {stay.canCancel && (cancel ? <div className="row wrap">
      <span>Cancel this reservation?</span>
      <button className="button danger" disabled={action.pending} onClick={() => action.run(async () => {
        await write('POST', `/me/reservations/${stay.id}/cancel`)
        setCancel(false)
        refresh()
      })}>Confirm cancellation</button>
      <button className="button secondary" disabled={action.pending} onClick={() => setCancel(false)}>Keep reservation</button>
    </div> : <button className="button secondary" onClick={() => setCancel(true)}>Cancel reservation</button>)}
    <ErrorMessage message={action.error} />
  </article>
}
