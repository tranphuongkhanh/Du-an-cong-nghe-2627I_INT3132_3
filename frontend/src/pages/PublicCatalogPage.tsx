import { useEffect, useState } from 'react'
import type { FormEvent, ReactNode } from 'react'
import { Link, NavLink, Outlet, Route, Routes, useLocation, useParams, useSearchParams } from 'react-router-dom'
import BrandMark from '../components/BrandMark'
import { ROUTES } from '../constants/routes'
import { useAuthSession } from '../hooks/useAuthSession'
import { get } from '../services/apiClient'
import type { BookingLookup, Doctor, PageData, Specialty, TimeSlot } from '../services/patientService'
import { getErrorMessage } from '../utils/apiErrors'
import { clinicApiDate, clinicDateInputValue, formatClinicTime } from '../utils/dates'
import '../styles/public-catalog.css'

type RequestResult<T> = { path: string; data?: T; error?: string }

function useCatalogData<T>(path: string) {
  const [result, setResult] = useState<RequestResult<T>>()
  const [attempt, setAttempt] = useState(0)
  useEffect(() => {
    if (!path) return
    let active = true
    get<T>(path)
      .then(({ data }) => { if (active) setResult({ path, data }) })
      .catch((error: unknown) => { if (active) setResult({ path, error: getErrorMessage(error) }) })
    return () => { active = false }
  }, [path, attempt])
  const current = result?.path === path ? result : undefined
  return {
    data: current?.data,
    error: current?.error,
    loading: !!path && !current,
    retry: () => { setResult(undefined); setAttempt(value => value + 1) },
  }
}

function CatalogFeedback({ loading, error, retry }: { loading: boolean; error?: string; retry: () => void }) {
  if (loading) return <p className="catalog-feedback" role="status">Đang tải dữ liệu…</p>
  if (!error) return null
  return <div className="catalog-feedback" role="alert"><p>{error}</p><button type="button" className="catalog-secondary" onClick={retry}>Thử lại</button></div>
}

export default function PublicCatalogPage() {
  return <Routes>
    <Route element={<PublicCatalogLayout />}>
      <Route path={ROUTES.PUBLIC_HOME} element={<PublicHomePage />} />
      <Route path={ROUTES.PUBLIC_SPECIALTIES} element={<PublicSpecialtiesPage />} />
      <Route path={ROUTES.PUBLIC_DOCTORS} element={<PublicDoctorsPage />} />
      <Route path={`${ROUTES.PUBLIC_DOCTORS}/:id`} element={<PublicDoctorPage />} />
    </Route>
  </Routes>
}

function PublicCatalogLayout() {
  const { session } = useAuthSession()
  const { pathname } = useLocation()
  useEffect(() => {
    const previousTitle = document.title
    const section = pathname === ROUTES.PUBLIC_HOME ? 'Tra cứu lịch khám'
      : pathname.startsWith(ROUTES.PUBLIC_SPECIALTIES) ? 'Chuyên khoa' : 'Bác sĩ'
    document.title = `${section} | BỆNH VIỆN ĐHQG`
    return () => { document.title = previousTitle }
  }, [pathname])
  return <div className="public-catalog">
    <header className="catalog-header">
      <div className="catalog-container catalog-header-inner">
        <BrandMark to={ROUTES.PUBLIC_HOME} />
        <nav aria-label="Tra cứu khám bệnh">
          <NavLink to={ROUTES.PUBLIC_SPECIALTIES}>Chuyên khoa</NavLink>
          <NavLink to={ROUTES.PUBLIC_DOCTORS}>Bác sĩ</NavLink>
        </nav>
        <Link className="catalog-secondary" to={ROUTES.LOGIN}>{session ? 'Vào trang cá nhân' : 'Đăng nhập'}</Link>
      </div>
    </header>
    <main className="catalog-container catalog-main"><Outlet /></main>
  </div>
}

function PublicHomePage() {
  return <section className="catalog-home">
    <div className="catalog-hero">
      <h1>Tìm bác sĩ và xem lịch khám</h1>
      <p>Tra cứu theo chuyên khoa hoặc tên bác sĩ, rồi xem ca làm việc và các khung giờ còn trống.</p>
      <Link className="catalog-primary" to={ROUTES.PUBLIC_DOCTORS}>Tìm bác sĩ</Link>
    </div>
    <div className="catalog-home-specialties">
      <h2>Chuyên khoa</h2>
      <p>Tìm bác sĩ theo chuyên khoa bạn quan tâm.</p>
      <Link className="catalog-link" to={ROUTES.PUBLIC_SPECIALTIES}>Xem danh sách chuyên khoa <span aria-hidden="true">→</span></Link>
    </div>
  </section>
}

function PublicSpecialtiesPage() {
  const specialties = useCatalogData<Specialty[]>('/specialties')
  return <>
    <div className="catalog-heading"><h1>Chuyên khoa</h1></div>
    <CatalogFeedback {...specialties} />
    {specialties.data?.length === 0 && <p className="catalog-feedback">Chưa có chuyên khoa để hiển thị.</p>}
    {!!specialties.data?.length && <ul className="catalog-grid">
      {specialties.data.map(specialty => <li className="catalog-card" key={specialty.id}>
        <h2>{specialty.name}</h2>
        {specialty.description && <p>{specialty.description}</p>}
        <Link className="catalog-link" to={`${ROUTES.PUBLIC_DOCTORS}?specialtyId=${specialty.id}`}>Xem bác sĩ <span aria-hidden="true">→</span></Link>
      </li>)}
    </ul>}
  </>
}

function DoctorIdentity({ doctor, children }: { doctor: Doctor; children: ReactNode }) {
  return <div className="catalog-doctor-identity">
    <div className="catalog-avatar" aria-hidden="true">
      {doctor.avatarUrl ? <img src={doctor.avatarUrl} alt="" /> : doctor.fullName.trim().slice(0, 1)}
    </div>
    <div>
      {children}
      <p className="catalog-specialty">{doctor.specialtyName}</p>
      {doctor.experienceYears != null && <p>{doctor.experienceYears} năm kinh nghiệm</p>}
    </div>
  </div>
}

function PublicDoctorsPage() {
  const [params, setParams] = useSearchParams()
  const specialtyId = params.get('specialtyId') ?? ''
  const keyword = params.get('q') ?? ''
  const page = Math.max(0, Math.floor(Number(params.get('page')) || 0))
  const query = new URLSearchParams({ page: String(page), size: '12' })
  if (specialtyId) query.set('specialtyId', specialtyId)
  if (keyword) query.set('q', keyword)
  const specialties = useCatalogData<Specialty[]>('/specialties')
  const doctors = useCatalogData<PageData<Doctor>>(`/doctors?${query}`)

  function search(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const next = new URLSearchParams()
    const name = String(form.get('q') ?? '').trim()
    const specialty = String(form.get('specialtyId') ?? '')
    if (name) next.set('q', name)
    if (specialty) next.set('specialtyId', specialty)
    setParams(next)
  }

  function changePage(nextPage: number) {
    const next = new URLSearchParams(params)
    next.set('page', String(nextPage))
    setParams(next)
  }

  return <>
    <div className="catalog-heading"><h1>Bác sĩ</h1></div>
    <form key={JSON.stringify([keyword, specialtyId])} className="catalog-filters" onSubmit={search}>
      <label>Tên bác sĩ <input name="q" type="search" defaultValue={keyword} placeholder="Nhập tên bác sĩ" /></label>
      <label>Chuyên khoa <select key={specialties.data ? 'loaded' : 'pending'} name="specialtyId" defaultValue={specialtyId}>
        <option value="">Tất cả chuyên khoa</option>
        {specialtyId && !specialties.data?.some(item => String(item.id) === specialtyId) &&
          <option value={specialtyId}>{specialties.loading ? 'Đang tải chuyên khoa…' : 'Chuyên khoa đã chọn'}</option>}
        {specialties.data?.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}
      </select></label>
      <button className="catalog-primary" type="submit">Tìm bác sĩ</button>
    </form>
    {specialties.error && <CatalogFeedback {...specialties} />}
    <CatalogFeedback {...doctors} />
    {doctors.data?.content.length === 0 && <p className="catalog-feedback">Không tìm thấy bác sĩ. Hãy thử tên hoặc chuyên khoa khác.</p>}
    {!!doctors.data?.content.length && <ul className="catalog-grid">
      {doctors.data.content.map(doctor => <li key={doctor.id} className="catalog-card">
        <DoctorIdentity doctor={doctor}><h2>{doctor.fullName}</h2></DoctorIdentity>
        <Link className="catalog-link" to={`${ROUTES.PUBLIC_DOCTORS}/${doctor.id}`} state={{ doctorFilters: params.toString() }}>Xem lịch khám <span aria-hidden="true">→</span></Link>
      </li>)}
    </ul>}
    {!!doctors.data && (page > 0 || doctors.data.totalPages > 1) && <nav className="catalog-pagination" aria-label="Phân trang bác sĩ">
      <button className="catalog-secondary" type="button" disabled={page === 0} onClick={() => changePage(page - 1)}>Trang trước</button>
      {page < doctors.data.totalPages && <span>Trang {page + 1} / {doctors.data.totalPages}</span>}
      <button className="catalog-secondary" type="button" disabled={page + 1 >= doctors.data.totalPages} onClick={() => changePage(page + 1)}>Trang sau</button>
    </nav>}
  </>
}

interface PublicShift {
  id: number
  workDate: string
  shiftStart: string | null
  shiftEnd: string | null
  dayOff: boolean
}

function DoctorAvailability({ doctor }: { doctor: Doctor }) {
  const { session } = useAuthSession()
  const { state } = useLocation()
  const [params, setParams] = useSearchParams()
  const today = clinicDateInputValue(new Date())
  const requestedDate = params.get('ngay') ?? ''
  const validDate = /^\d{4}-\d{2}-\d{2}$/.test(requestedDate) &&
    Number.isFinite(Date.parse(requestedDate)) &&
    new Date(requestedDate).toISOString().slice(0, 10) === requestedDate
  const date = validDate && requestedDate >= today ? requestedDate : today
  const apiDate = clinicApiDate(date)
  const range = `from=${apiDate}&to=${apiDate}`
  const shifts = useCatalogData<PublicShift[]>(`/doctors/${doctor.id}/schedules?${range}`)
  const slots = useCatalogData<TimeSlot[]>(`/doctors/${doctor.id}/slots?${range}`)
  const dayOff = shifts.data?.some(shift => shift.dayOff)
  const bookingLookup: BookingLookup = { specialtyId: doctor.specialtyId, doctorId: doctor.id, visitDate: date }

  function changeDate(value: string) {
    if (value >= today) setParams({ ngay: value }, { replace: true, state })
  }

  function moveDate(days: number) {
    const next = new Date(date)
    next.setUTCDate(next.getUTCDate() + days)
    changeDate(next.toISOString().slice(0, 10))
  }

  return <section className="catalog-schedule" aria-labelledby="catalog-schedule-title">
    <div className="catalog-schedule-heading">
      <h2 id="catalog-schedule-title">Lịch khám</h2>
      <div className="catalog-date-nav">
        <button className="catalog-secondary" type="button" aria-label="Ngày trước" disabled={date === today} onClick={() => moveDate(-1)}>‹</button>
        <label>Ngày khám <input type="date" min={today} value={date} onChange={event => changeDate(event.target.value)} /></label>
        <button className="catalog-secondary" type="button" aria-label="Ngày sau" onClick={() => moveDate(1)}>›</button>
      </div>
    </div>
    <div className="catalog-schedule-columns">
      <section>
        <h3>Ca làm việc</h3>
        <CatalogFeedback {...shifts} />
        {dayOff && <p>Bác sĩ nghỉ trong ngày này.</p>}
        {shifts.data?.length === 0 && <p>Chưa có ca khám trong ngày này.</p>}
        {!!shifts.data?.length && !dayOff && <ul className="catalog-shifts">
          {shifts.data.map(shift => <li key={shift.id}>{shift.shiftStart?.slice(0, 5)} – {shift.shiftEnd?.slice(0, 5)}</li>)}
        </ul>}
      </section>
      <section>
        <h3>Khung giờ còn trống</h3>
        <CatalogFeedback {...slots} />
        {(dayOff || slots.data?.length === 0) && <p>Không còn khung giờ trống trong ngày này.</p>}
        {!dayOff && !!slots.data?.length && <ul className="catalog-slots">
          {slots.data.map(slot => <li key={slot.id}>{formatClinicTime(slot.startTime)} – {formatClinicTime(slot.endTime)}</li>)}
        </ul>}
      </section>
    </div>
    {(!session || session.user.role === 'PATIENT') && <div className="catalog-schedule-footer">
      <Link className="catalog-primary" to={session ? ROUTES.PATIENT_APPOINTMENTS : ROUTES.LOGIN} state={{ bookingLookup }}>
        {session ? 'Đặt lịch khám' : 'Đăng nhập để đặt lịch'}
      </Link>
    </div>}
  </section>
}

function PublicDoctorPage() {
  const { id } = useParams()
  const { state } = useLocation()
  const filters = state?.doctorFilters as string | undefined
  const validId = !!id && /^[1-9]\d*$/.test(id)
  const doctor = useCatalogData<Doctor>(validId ? `/doctors/${id}` : '')
  return <>
    <Link className="catalog-link catalog-back" to={{ pathname: ROUTES.PUBLIC_DOCTORS, search: filters }}>‹ Danh sách bác sĩ</Link>
    {!validId && <h1>Không tìm thấy bác sĩ</h1>}
    <CatalogFeedback {...doctor} />
    {doctor.data && <>
      <div className="catalog-profile">
        <DoctorIdentity doctor={doctor.data}><h1>{doctor.data.fullName}</h1></DoctorIdentity>
        {doctor.data.bio && <p className="catalog-bio">{doctor.data.bio}</p>}
      </div>
      <DoctorAvailability key={doctor.data.id} doctor={doctor.data} />
    </>}
  </>
}
