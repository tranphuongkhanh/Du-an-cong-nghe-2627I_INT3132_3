export function isValidEmail(value: string): boolean {
  return /^\S+@\S+\.\S+$/.test(value.trim())
}

export function isValidVietnamesePhone(value: string): boolean {
  return /^0[0-9]{8,11}$/.test(value.trim())
}

export function isValidPassword(value: string): boolean {
  return value.length >= 6
}
