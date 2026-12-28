const ist = { timeZone: 'Asia/Kolkata' }

function dateValue(value: string) {
  return new Date(/[zZ]|[+-]\d{2}:\d{2}$/.test(value) ? value : value + 'Z')
}

export function dateTime(value: string) {
  return dateValue(value).toLocaleString(undefined, ist)
}

export function dateOnly(value: string) {
  return dateValue(value).toLocaleDateString(undefined, ist)
}
