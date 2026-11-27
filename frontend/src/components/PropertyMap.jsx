import { useEffect, useRef, useState } from 'react'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import { ErrorMessage } from './ui'

const tileUrl = import.meta.env.VITE_MAP_TILE_URL || 'https://tile.openstreetmap.org/{z}/{x}/{y}.png'
const attribution = import.meta.env.VITE_MAP_ATTRIBUTION ||
  '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
const pin = L.divIcon({ className: 'map-marker', iconSize: [22, 22], iconAnchor: [11, 11] })

export default function PropertyMap({ listings }) {
  const container = useRef(null)
  const [tileError, setTileError] = useState(false)

  useEffect(() => {
    if (!listings.length) return
    const map = L.map(container.current, { scrollWheelZoom: false })
    const layers = L.tileLayer(tileUrl, { attribution, maxZoom: 19 }).addTo(map)
    layers.on('loading', () => setTileError(false))
    layers.on('tileerror', () => setTileError(true))
    const points = listings.map(listing => {
      const point = [listing.coordinates.latitude, listing.coordinates.longitude]
      const link = document.createElement('a')
      link.href = `/properties/${listing.id}`
      link.textContent = listing.title
      L.marker(point, { icon: pin, title: listing.title, alt: listing.title }).bindPopup(link).addTo(map)
      return point
    })
    if (points.length === 1) map.setView(points[0], 15)
    else map.fitBounds(points, { padding: [30, 30], maxZoom: 15 })
    return () => map.remove()
  }, [listings])

  return <div className="map-wrap">
    <div ref={container} className="property-map" aria-label="Interactive map of property locations" />
    <ErrorMessage message={tileError ? 'Some map tiles could not load. Property addresses are still available.' : ''} />
  </div>
}
