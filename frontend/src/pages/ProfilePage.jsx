import { useState } from 'react'
import { ErrorMessage, Field } from '../components/ui'
import { useAuth } from '../context/AuthContext'
import { useAction } from '../hooks/useAction'
import { write } from '../services/api'
import { browserLocation } from '../services/browserLocation'

export default function ProfilePage() {
  const { profile, setProfile } = useAuth()
  const [name, setName] = useState(profile.name)
  const [label, setLabel] = useState('')
  const [saved, setSaved] = useState('')
  const profileAction = useAction()
  const locationAction = useAction()

  async function saveLocation(values) {
    const updated = await write('PUT', '/me/location', values)
    setProfile(updated)
    setLabel('')
    setSaved('Location saved.')
  }

  return <div className="profile-grid">
    <section className="panel">
      <h2>Profile</h2>
      <p className="muted">{profile.email} · {profile.role === 'OWNER' ? 'Owner' : 'Guest'}</p>
      <form className="form-stack" onSubmit={event => {
        event.preventDefault()
        profileAction.run(async () => {
          const updated = await write('PATCH', '/me', { name })
          setProfile(updated)
          setName(updated.name)
          setSaved('Profile saved.')
        })
      }}>
        <Field label="Display name"><input value={name} required maxLength={100}
          onChange={event => setName(event.target.value)} /></Field>
        <ErrorMessage message={profileAction.error} />
        <button className="button primary" disabled={profileAction.pending || locationAction.pending}>Save profile</button>
      </form>
    </section>
    <section className="panel">
      <h2>Preferred location</h2>
      <p className="muted">Used to show your distance from each property.</p>
      {profile.location && <p>Saved location <strong>{profile.location.label || 'Current location'}</strong></p>}
      <form className="form-stack" onSubmit={event => {
        event.preventDefault()
        locationAction.run(() => saveLocation({ label }))
      }}>
        <Field label="City or neighborhood"><input value={label} placeholder="e.g. Pinheiros, São Paulo"
          required maxLength={200} onChange={event => setLabel(event.target.value)} /></Field>
        <div className="row wrap">
          <button className="button primary" disabled={locationAction.pending || profileAction.pending}>Save location</button>
          <button className="button secondary" type="button" disabled={locationAction.pending || profileAction.pending}
            onClick={() => locationAction.run(async () => saveLocation(await browserLocation()))}>Use my location</button>
          {profile.location && <button className="button text" type="button"
            disabled={locationAction.pending || profileAction.pending} onClick={() => locationAction.run(async () => {
              await write('DELETE', '/me/location')
              setProfile({ ...profile, location: null })
              setSaved('Location cleared.')
            })}>Clear location</button>}
        </div>
        <ErrorMessage message={locationAction.error} />
      </form>
    </section>
    {saved && <p className="feedback" role="status">{saved}</p>}
  </div>
}
