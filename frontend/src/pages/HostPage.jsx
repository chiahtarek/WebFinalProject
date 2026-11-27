import { useState } from 'react'
import ListingCard from '../components/ListingCard'
import ListingForm from '../components/ListingForm'
import { Empty, ErrorMessage, Pagination, ResourceState } from '../components/ui'
import { useAction } from '../hooks/useAction'
import { useResource } from '../hooks/useResource'
import { write } from '../services/api'

export default function HostPage() {
  const [page, setPage] = useState(0)
  const [revision, refresh] = useState(0)
  const [editor, setEditor] = useState(null)
  const [remove, setRemove] = useState(null)
  const action = useAction()
  const result = useResource('/owner/properties', { page }, revision)

  return <>
    <div className="section-bar row spread"><h2>Your listings</h2>
      {!editor && <button className="button primary" onClick={() => setEditor({})}>New listing</button>}
    </div>
    {editor && <ListingForm key={editor.listing?.id ?? 'new'} listing={editor.listing} onClose={() => setEditor(null)}
      onSave={async data => {
        const id = editor.listing?.id
        await write(id ? 'PATCH' : 'POST', id ? `/owner/properties/${id}` : '/owner/properties', data)
        setEditor(null)
        if (!id) setPage(0)
        refresh(value => value + 1)
      }} />}
    <ErrorMessage message={action.error} />
    <ResourceState result={result}>{data => <>
      {data.items.length ? <div className="listing-grid">
        {data.items.map(listing => <ListingCard key={listing.id} listing={listing}>
          {remove === listing.id ? <>
            <p className="muted">Remove from search and stop new bookings? Existing stays are kept.</p>
            <button className="button danger" disabled={action.pending} onClick={() => action.run(async () => {
              await write('DELETE', `/owner/properties/${listing.id}`)
              if (editor?.listing?.id === listing.id) setEditor(null)
              setRemove(null)
              if (page > 0 && data.items.length === 1) setPage(page - 1)
              refresh(value => value + 1)
            })}>Remove listing</button>
            <button className="button secondary" disabled={action.pending} onClick={() => setRemove(null)}>Keep listing</button>
          </> : <>
            <button className="button secondary" onClick={() => {
              setEditor({ listing })
              window.scrollTo({ top: 0, behavior: 'smooth' })
            }}>Edit</button>
            <button className="button text" onClick={() => {
              action.setError('')
              setRemove(listing.id)
            }}>Remove</button>
          </>}
        </ListingCard>)}
      </div> : !editor && <Empty title="No published listings"><p>Use New listing to publish your first property.</p></Empty>}
      <Pagination data={data} onChange={setPage} />
    </>}</ResourceState>
  </>
}
