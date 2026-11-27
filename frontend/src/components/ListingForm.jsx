import { ErrorMessage, Field } from './ui'
import { useAction } from '../hooks/useAction'

const addressFields = [
  ['street', 'Street and number', 160, true],
  ['unit', 'Unit', 40, false],
  ['neighborhood', 'Neighborhood', 100, false],
  ['city', 'City', 100, true],
  ['region', 'State or region', 100, true],
  ['postalCode', 'Postal code', 24, true],
  ['country', 'Two-letter country code', 2, true],
]

export default function ListingForm({ listing, onSave, onClose }) {
  const action = useAction()
  return <form className="panel form-stack listing-form" onSubmit={event => {
    event.preventDefault()
    const data = Object.fromEntries(new FormData(event.currentTarget))
    const address = Object.fromEntries(addressFields.map(([key]) => [key, data[key]]))
    action.run(() => onSave({
      title: data.title, description: data.description, nightlyPrice: data.nightlyPrice,
      maxGuests: Number(data.maxGuests), timeZone: data.timeZone, address,
      photos: data.photos.split('\n').map(line => line.trim()).filter(Boolean),
    }))
  }}>
    <h2>{listing ? 'Edit listing' : 'Publish a listing'}</h2>
    <Field label="Listing title"><input name="title" required maxLength={120} defaultValue={listing?.title} /></Field>
    <Field label="Description"><textarea name="description" required maxLength={4000} rows={4}
      defaultValue={listing?.description} /></Field>
    <div className="form-grid">
      <Field label="Nightly price"><input name="nightlyPrice" type="number" min="0.01" max="99999999.99"
        step="0.01" required defaultValue={listing?.nightlyPrice} /></Field>
      <Field label="Maximum guests"><input name="maxGuests" type="number" min={1} max={100} required
        defaultValue={listing?.maxGuests ?? 2} /></Field>
      <Field label="Listing time zone"><input name="timeZone" required maxLength={100}
        placeholder="America/Sao_Paulo" defaultValue={listing?.timeZone ?? Intl.DateTimeFormat().resolvedOptions().timeZone} /></Field>
    </div>
    <fieldset>
      <legend>Property address</legend>
      <div className="form-grid">{addressFields.map(([key, label, length, required]) => <Field key={key} label={label}>
        <input name={key} required={required} maxLength={length} pattern={key === 'country' ? '[A-Za-z]{2}' : undefined}
          defaultValue={listing?.address[key] ?? ''} />
      </Field>)}</div>
    </fieldset>
    <Field label="Photos (one value per line)"><textarea name="photos" rows={4}
      defaultValue={listing?.photos.join('\n') ?? ''} /></Field>
    <ErrorMessage message={action.error} />
    <div className="row wrap">
      <button className="button primary" disabled={action.pending} type="submit">{listing ? 'Save changes' : 'Publish listing'}</button>
      <button className="button secondary" disabled={action.pending} type="button" onClick={onClose}>Cancel</button>
    </div>
  </form>
}
