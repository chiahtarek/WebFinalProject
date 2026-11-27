import { useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import ListingCard from '../components/ListingCard'
import PropertyMap from '../components/PropertyMap'
import { Empty, Field, Pagination, ResourceState } from '../components/ui'
import { useAuth } from '../context/AuthContext'
import { useResource } from '../hooks/useResource'

const filters = [
  ['city', 'City', 'text', 'e.g. São Paulo'],
  ['neighborhood', 'Neighborhood', 'text', 'Any neighborhood'],
  ['checkIn', 'Check-in', 'date'],
  ['checkOut', 'Check-out', 'date'],
  ['guests', 'Guests', 'number', 'Any'],
  ['minPrice', 'Min. nightly price', 'number'],
  ['maxPrice', 'Max. nightly price', 'number'],
]

function SearchForm({ params, onSearch }) {
  return <form className="filter-panel" onSubmit={event => {
    event.preventDefault()
    const values = new FormData(event.currentTarget)
    onSearch(Object.fromEntries([...values].filter(([, value]) => value.trim())))
  }}>
    {filters.map(([name, label, type, placeholder]) => <Field key={name} label={label}>
      <input name={name} type={type} placeholder={placeholder} defaultValue={params.get(name) ?? ''}
        min={type === 'number' ? (name === 'guests' ? 1 : 0) : undefined}
        max={name === 'guests' ? 100 : undefined} maxLength={type === 'text' ? 100 : undefined}
        step={type === 'number' && name !== 'guests' ? '0.01' : undefined} />
    </Field>)}
    <button className="button primary" type="submit">Search stays</button>
    {filters.some(([name]) => params.has(name)) && <button type="button" className="button secondary"
      onClick={() => onSearch({})}>Clear filters</button>}
  </form>
}

export default function BrowsePage() {
  const [params, setParams] = useSearchParams()
  const [showMap, setShowMap] = useState(false)
  const { profile } = useAuth()
  const result = useResource('/properties', Object.fromEntries(params), profile?.id)
  const filterKey = JSON.stringify(filters.map(([name]) => params.get(name)))

  return <>
    <section className="hero">
      <div><h1>Find your next stay.</h1><p>Explore places to stay by city, neighborhood, or travel dates.</p></div>
    </section>
    <SearchForm key={filterKey} params={params} onSearch={setParams} />
    <ResourceState result={result}>{data => <>
      <div className="section-bar row spread">
        <div><h2>Explore stays</h2><p className="muted">{data.totalItems} {data.totalItems === 1 ? 'property' : 'properties'}</p></div>
        <div className="row wrap">
          {profile && <Link to="/profile">{profile.location ? 'Update location' : 'Set location for distances'}</Link>}
          {!!data.items.length && <button className="button secondary" aria-pressed={showMap}
            onClick={() => setShowMap(value => !value)}>{showMap ? 'Hide map' : 'Show map'}</button>}
        </div>
      </div>
      {showMap && !!data.items.length && <PropertyMap listings={data.items} />}
      {data.items.length ? <div className="listing-grid">
        {data.items.map(listing => <ListingCard key={listing.id} listing={listing} />)}
      </div> : <Empty title="No stays found">
        <p>{params.size ? 'Try clearing a filter or choosing different dates.' : 'Published listings will appear here.'}</p>
        {profile?.role === 'OWNER' && <Link className="button primary" to="/host">Publish a listing</Link>}
      </Empty>}
      <Pagination data={data} onChange={page => {
        const next = new URLSearchParams(params)
        next.set('page', String(page))
        setParams(next)
      }} />
    </>}</ResourceState>
  </>
}
