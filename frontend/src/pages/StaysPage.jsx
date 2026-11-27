import { useState } from 'react'
import { Link } from 'react-router-dom'
import StayCard from '../components/StayCard'
import { Empty, Pagination, ResourceState } from '../components/ui'
import { useResource } from '../hooks/useResource'

export default function StaysPage({ host = false }) {
  const [page, setPage] = useState(0)
  const [revision, refresh] = useState(0)
  const result = useResource(host ? '/owner/reservations' : '/me/reservations', { page }, revision)
  return <>
    <div className="section-bar"><h2>{host ? 'Incoming reservations' : 'My stays'}</h2></div>
    <ResourceState result={result}>{data => <>
      {data.items.length ? <div className="stays">
        {data.items.map(stay => <StayCard key={stay.id} stay={stay} host={host}
          refresh={() => refresh(value => value + 1)} />)}
      </div> : <Empty title={host ? 'No incoming reservations' : 'No reservations yet'}>
        {!host && <Link className="button primary" to="/">Explore stays</Link>}
      </Empty>}
      <Pagination data={data} onChange={setPage} />
    </>}</ResourceState>
  </>
}
