export interface DateRange {
  from: string
  to: string
}

const clinicZone = 'Asia/Ho_Chi_Minh'

export function clinicDateInputValue(date: Date): string {
  return date.toLocaleDateString('sv-SE', { timeZone: clinicZone })
}

export function clinicApiDate(value: string): string {
  const [year, month, day] = value.split('-')
  return `${day}-${month}-${year}`
}

export function formatClinicTime(value: string): string {
  return new Intl.DateTimeFormat('vi-VN', {
    hour: '2-digit', minute: '2-digit', timeZone: clinicZone,
  }).format(new Date(value))
}

function toDateInputValue(date: Date): string {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

export function currentMonthRange(): DateRange {
  const now = new Date()
  return {
    from: toDateInputValue(new Date(now.getFullYear(), now.getMonth(), 1)),
    to: toDateInputValue(now),
  }
}

export function formatClinicDate(value: string): string {
  return new Intl.DateTimeFormat('vi-VN', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    timeZone: clinicZone,
  }).format(new Date(value))
}

export function formatClinicDateTime(value: string): string {
  return new Intl.DateTimeFormat('vi-VN', {
    day: '2-digit',
    month: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    timeZone: clinicZone,
  }).format(new Date(value))
}

export function formatVnd(value: number | string | null | undefined): string {
  return new Intl.NumberFormat('vi-VN', {
    style: 'currency',
    currency: 'VND',
    maximumFractionDigits: 0,
  }).format(Number(value || 0))
}
