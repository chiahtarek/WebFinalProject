export function browserLocation() {
  return new Promise((resolve, reject) => {
    if (!navigator.geolocation) {
      reject(new Error('Browser location is unavailable. Enter a location manually.'))
      return
    }
    navigator.geolocation.getCurrentPosition(({ coords }) => {
      resolve({ label: 'Current location', latitude: coords.latitude, longitude: coords.longitude })
    }, error => {
      const message = error.code === 1 ? 'Location access was denied.' : 'Could not find your current location.'
      reject(new Error(`${message} You can enter a city or neighborhood instead.`))
    }, { timeout: 10000 })
  })
}
