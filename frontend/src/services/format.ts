export function date(value: string | Date, options: Intl.DateTimeFormatOptions = {}) {
  return new Intl.DateTimeFormat(undefined, { day: 'numeric', month: 'short', year: 'numeric', ...options }).format(new Date(value))
}
export const time = (value: string) => date(value, { day: undefined, month: undefined, year: undefined, hour: '2-digit', minute: '2-digit', second: '2-digit' })
export const number = (value: number) => new Intl.NumberFormat(undefined, { maximumFractionDigits: 2 }).format(value)
export const normalizeId = (value: string) => value.replace(/\s/g, '').toUpperCase()
export const initials = (name: string) => name.trim().split(/\s+/).slice(0, 2).map(part => part[0]).join('').toUpperCase()

