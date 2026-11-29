import { useState } from 'react'

export function usePasswordVisibility() {
  const [visible, setVisible] = useState(false)
  return {
    visible,
    toggleVisibility: () => setVisible((current) => !current),
  }
}
