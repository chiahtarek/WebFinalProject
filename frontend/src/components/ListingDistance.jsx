import { useEffect, useState } from 'react'
import { useAuth } from '../context/AuthContext'

const refreshInterval = 15_000

export default function ListingDistance({ listingId }) {
  const { profile, setProfile } = useAuth()
  const viewerId = profile?.id
  const [label, setLabel] = useState('Finding your location…')

  useEffect(() => {
    const geolocation = navigator.geolocation
    if (!geolocation) return

    let stopped = false
    let socket
    const url = new URL('/api/listing-distance', window.location.href)
    url.protocol = url.protocol === 'https:' ? 'wss:' : 'ws:'

    function update() {
      geolocation.getCurrentPosition(({ coords }) => {
        if (stopped) return
        const message = JSON.stringify({
          listingId,
          latitude: coords.latitude,
          longitude: coords.longitude,
        })
        if (socket?.readyState === WebSocket.OPEN) {
          socket.send(message)
          return
        }
        if (socket?.readyState === WebSocket.CONNECTING) return

        const connection = new WebSocket(url)
        socket = connection
        connection.onopen = () => {
          if (!stopped) connection.send(message)
        }
        connection.onmessage = event => {
          if (stopped) return
          const { distanceKm, savedLocation, error } = JSON.parse(event.data)
          if (savedLocation && viewerId != null) {
            setProfile(current => current?.id === viewerId ? { ...current, location: savedLocation } : current)
          }
          setLabel(error ?? (distanceKm == null
            ? 'Distance unavailable for this listing.'
            : `${distanceKm.toFixed(1)} km away (straight-line distance)`))
        }
        connection.onclose = () => {
          if (!stopped) setLabel('Live distance disconnected. Retrying shortly…')
        }
      }, error => {
        if (stopped) return
        setLabel(error.code === 1
          ? 'Allow browser location access to see your distance.'
          : 'Could not get your current location. Retrying shortly…')
      }, { timeout: 10_000 })
    }

    update()
    const timer = window.setInterval(update, refreshInterval)
    return () => {
      stopped = true
      window.clearInterval(timer)
      socket?.close()
    }
  }, [listingId, viewerId, setProfile])

  return <p className="muted" role="status">{navigator.geolocation ? label : 'Browser location is unavailable.'}</p>
}
