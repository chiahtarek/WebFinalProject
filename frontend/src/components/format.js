export function money(amount, currency) {
  return new Intl.NumberFormat(undefined, { style: 'currency', currency }).format(amount)
}

export function addressLine(address) {
  return [address.street, address.unit, address.neighborhood, address.city, address.region,
    address.postalCode, address.country].filter(Boolean).join(', ')
}

export function localDate(timeZone) {
  const parts = new Intl.DateTimeFormat('en-CA', {
    timeZone, year: 'numeric', month: '2-digit', day: '2-digit',
  }).formatToParts()
  const byType = Object.fromEntries(parts.map(({ type, value }) => [type, value]))
  return `${byType.year}-${byType.month}-${byType.day}`
}

export function stayLength(start, end) {
  if (!start || !end) return 0
  return Math.max(0, (Date.parse(end) - Date.parse(start)) / 86400000)
}
