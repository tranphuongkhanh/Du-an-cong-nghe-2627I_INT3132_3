import { Link } from 'react-router-dom'
import clinicMark from '../assets/clinic-mark.svg'
import { ROUTES } from '../constants/routes'

export default function BrandMark({ to = ROUTES.LOGIN }: { to?: string }) {
  return (
    <Link aria-label="BỆNH VIỆN ĐHQG, về tổng quan" className="brand" to={to}>
      <span className="brand-mark" aria-hidden="true"><img src={clinicMark} alt="" /></span>
      <span>BỆNH VIỆN ĐHQG</span>
    </Link>
  )
}
