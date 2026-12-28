import { useEffect, useState } from 'react'

const MOBILE = '(max-width: 767px)'

/** True below Tailwind's `md`, where the sidebar becomes a drawer. */
export function useIsMobile() {
  const [mobile, setMobile] = useState(() => window.matchMedia(MOBILE).matches)
  useEffect(() => {
    const query = window.matchMedia(MOBILE)
    const onChange = () => setMobile(query.matches)
    query.addEventListener('change', onChange)
    return () => query.removeEventListener('change', onChange)
  }, [])
  return mobile
}
