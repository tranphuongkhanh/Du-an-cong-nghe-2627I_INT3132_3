import { useConfirmation } from '../context/ConfirmationContext'
import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import AdminLayout from '../layouts/AdminLayout'
import TeamMemberDialog from '../components/admin/TeamMemberDialog'
import DoctorDetailDialog from '../components/admin/DoctorDetailDialog'
import AdminPasswordResetDialog from '../components/admin/AdminPasswordResetDialog'
import NoticeBox from '../components/ui/NoticeBox'
import ActionToast from '../components/ui/ActionToast'
import Spinner from '../components/ui/Spinner'
import { useAuthSession } from '../hooks/useAuthSession'
import { doctorService } from '../services/doctorService'
import type { Doctor } from '../services/doctorService'
import { adminUserService } from '../services/adminUserService'
import type { AdminAccount } from '../services/adminUserService'
import { specialtyService } from '../services/specialtyService'
import type { Specialty } from '../services/specialtyService'
import { getErrorMessage } from '../utils/apiErrors'
import '../styles/team.css'

export default function AdminDoctorsPage() {
  const { confirm } = useConfirmation()
  const { session } = useAuthSession()
  const accessToken = session?.accessToken || ''
  const [doctors, setDoctors] = useState<Doctor[]>([])
  const [specialties, setSpecialties] = useState<Specialty[]>([])
  const [doctorAccounts, setDoctorAccounts] = useState<AdminAccount[]>([])
  const [keywordDraft, setKeywordDraft] = useState('')
  const [keyword, setKeyword] = useState('')
  const [activeDraft, setActiveDraft] = useState('')
  const [activeFilter, setActiveFilter] = useState('')
  const [specialtyDraft, setSpecialtyDraft] = useState('')
  const [specialtyFilter, setSpecialtyFilter] = useState('')
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [totalElements, setTotalElements] = useState(0)
  const pageSize = 10
  const [loading, setLoading] = useState(true)
  const [specialtyError, setSpecialtyError] = useState('')
  const [accountError, setAccountError] = useState('')
  const [error, setError] = useState('')
  const [notice, setNotice] = useState<{ kind: 'success' | 'error'; text: string } | null>(null)
  const [dialogOpen, setDialogOpen] = useState(false)
  const [detailDoctor, setDetailDoctor] = useState<Doctor | null>(null)
  const [resetAccount, setResetAccount] = useState<AdminAccount | null>(null)
  const [editingDoctor, setEditingDoctor] = useState<Doctor | null>(null)
  const [updatingId, setUpdatingId] = useState<number | null>(null)
  const [refreshKey, setRefreshKey] = useState(0)

  useEffect(() => {
    if (!session) return
    let active = true
    setSpecialtyError('')
    specialtyService.list(accessToken, '', '')
      .then((response) => { if (active) setSpecialties(response.data || []) })
      .catch((requestError: unknown) => { if (active) setSpecialtyError(getErrorMessage(requestError)) })
    return () => { active = false }
  }, [session?.accessToken])

  useEffect(() => {
    if (!session) return
    let active = true
    setAccountError('')
    adminUserService.listAccounts(accessToken, 'DOCTOR', keyword)
      .then((response) => { if (active) setDoctorAccounts(response.data || []) })
      .catch((requestError: unknown) => { if (active) setAccountError(getErrorMessage(requestError)) })
    return () => { active = false }
  }, [session?.accessToken, keyword, refreshKey])

  useEffect(() => {
    if (!session) return
    let active = true
    setLoading(true)
    setError('')
    doctorService.list(accessToken, keyword, activeFilter, specialtyFilter, page, pageSize)
      .then((response) => {
        if (!active) return
        setDoctors(response.data?.content || [])
        setTotalPages(response.data?.totalPages || 0)
        setTotalElements(response.data?.totalElements || 0)
      })
      .catch((requestError: unknown) => { if (active) setError(getErrorMessage(requestError)) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [session?.accessToken, keyword, activeFilter, specialtyFilter, page, pageSize, refreshKey])

  if (!session) return null

  function search(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setKeyword(keywordDraft.trim())
    setActiveFilter(activeDraft)
    setSpecialtyFilter(specialtyDraft)
    setPage(0)
    setNotice(null)
  }

  function openCreate() {
    setEditingDoctor(null)
    setDialogOpen(true)
  }

  function openEdit(doctor: Doctor) {
    setEditingDoctor(doctor)
    setDialogOpen(true)
  }

  function editFromDetail() {
    if (!detailDoctor) return
    setEditingDoctor(detailDoctor)
    setDetailDoctor(null)
    setDialogOpen(true)
  }

  function handleSaved(message: string) {
    setDialogOpen(false)
    setEditingDoctor(null)
    setNotice({ kind: 'success', text: message })
    setPage(0)
    setRefreshKey((key) => key + 1)
  }

  async function toggleActive(doctor: Doctor) {
    setUpdatingId(doctor.id)
    setNotice(null)
    try {
      await doctorService.update(accessToken, doctor.id, {
        fullName: doctor.fullName,
        phone: doctor.phone,
        specialtyId: doctor.specialtyId,
        experienceYears: doctor.experienceYears,
        bio: doctor.bio || '',
        avatarUrl: doctor.avatarUrl || undefined,
        active: !doctor.active,
      })
      setNotice({ kind: 'success', text: doctor.active ? 'Đã tạm ẩn hồ sơ bác sĩ.' : 'Đã kích hoạt hồ sơ bác sĩ.' })
      setPage(0)
      setRefreshKey((key) => key + 1)
    } catch (requestError) {
      setNotice({ kind: 'error', text: getErrorMessage(requestError) })
    } finally {
      setUpdatingId(null)
    }
  }

  async function toggleAccountStatus(doctor: Doctor) {
    const account = doctorAccounts.find((item) => item.id === doctor.accountId)
    if (!account) return
    const nextStatus = account.status === 'ACTIVE' ? 'LOCKED' : 'ACTIVE'
    if (!await confirm({
      title: nextStatus === 'LOCKED' ? 'Khóa tài khoản bác sĩ?' : 'Mở khóa tài khoản bác sĩ?',
      message: nextStatus === 'LOCKED' ? 'Các phiên đăng nhập đang mở sẽ bị thu hồi.' : undefined,
      action: nextStatus === 'LOCKED' ? 'Khóa tài khoản' : 'Mở khóa',
      danger: nextStatus === 'LOCKED',
    })) return
    setUpdatingId(doctor.id)
    setNotice(null)
    try {
      await adminUserService.setStatus(accessToken, account.id, nextStatus)
      setNotice({ kind: 'success', text: nextStatus === 'LOCKED' ? 'Đã khóa tài khoản bác sĩ.' : 'Đã mở khóa tài khoản bác sĩ.' })
      setRefreshKey((key) => key + 1)
    } catch (requestError) { setNotice({ kind: 'error', text: getErrorMessage(requestError) }) }
    finally { setUpdatingId(null) }
  }

  const activeCount = doctors.filter((doctor) => doctor.active).length
  const averageRating = doctors.length
    ? doctors.reduce((total, doctor) => total + (doctor.ratingAvg || 0), 0) / doctors.length
    : 0

  return (
    <AdminLayout title="Bác sĩ" activePage="doctors">
      <div className="team-heading">
        <div><h1>Bác sĩ</h1><p>Quản lý hồ sơ chuyên môn, chuyên khoa và trạng thái hoạt động.</p></div>
        <button className="team-create-button" type="button" onClick={openCreate}><span aria-hidden="true">＋</span> Thêm bác sĩ</button>
      </div>

      <ActionToast notice={notice} setNotice={setNotice} />
      {error && <NoticeBox notice={{ kind: 'error', text: error }} />}
      {specialtyError && <NoticeBox notice={{ kind: 'error', text: specialtyError }} />}
      {accountError && <NoticeBox notice={{ kind: 'error', text: accountError }} />}

      <div className="team-metrics">
        <article className="team-metric"><span className="team-metric-icon"><TeamMetricIcon kind="doctor" /></span><span className="team-metric-label">Tổng bác sĩ</span><strong>{loading ? '—' : totalElements}</strong><small>Theo bộ lọc hiện tại</small></article>
        <article className="team-metric"><span className="team-metric-icon team-metric-staff"><TeamMetricIcon kind="active" /></span><span className="team-metric-label">Đang hoạt động</span><strong>{loading ? '—' : activeCount}</strong><small>Trong {doctors.length} bác sĩ của trang này</small></article>
        <article className="team-metric"><span className="team-metric-icon team-metric-rating"><TeamMetricIcon kind="rating" /></span><span className="team-metric-label">Đánh giá trung bình</span><strong>{loading ? '—' : `${averageRating.toFixed(1)} / 5`}</strong><small>{doctors.reduce((total, doctor) => total + (doctor.ratingCount || 0), 0)} lượt đánh giá trên trang</small></article>
      </div>

      <section className="team-list-panel">
        <div className="team-list-header">
          <div><h2>Danh sách bác sĩ</h2><p>{loading ? 'Đang tải dữ liệu...' : `${totalElements} bác sĩ`}</p></div>
          <form className="team-filters team-doctor-filters" onSubmit={search}>
            <label className="team-search-box">
              <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7"><circle cx="10.8" cy="10.8" r="6.8" /><path d="M16 16l5 5" /></svg>
              <input aria-label="Tìm bác sĩ theo tên" value={keywordDraft} onChange={(event) => setKeywordDraft(event.target.value)} />
            </label>
            <select aria-label="Lọc theo chuyên khoa" value={specialtyDraft} onChange={(event) => {
              const value = event.target.value
              setSpecialtyDraft(value)
              setSpecialtyFilter(value)
              setKeyword(keywordDraft.trim())
              setPage(0)
            }}>
              <option value="">Tất cả chuyên khoa</option>
              {specialties.map((specialty) => <option key={specialty.id} value={specialty.id}>{specialty.name}</option>)}
            </select>
            <select aria-label="Lọc theo trạng thái" value={activeDraft} onChange={(event) => {
              const value = event.target.value
              setActiveDraft(value)
              setActiveFilter(value)
              setKeyword(keywordDraft.trim())
              setPage(0)
            }}>
              <option value="">Tất cả trạng thái</option>
              <option value="true">Đang hoạt động</option>
              <option value="false">Tạm ẩn</option>
            </select>
            <button className="team-filter-button" type="submit">Lọc</button>
          </form>
        </div>

        {loading && doctors.length === 0 ? (
          <div className="team-state"><Spinner dark /> Đang tải danh sách bác sĩ...</div>
        ) : doctors.length ? (
          <div className="team-table-scroll">
            <table className="team-table team-doctor-table">
              <thead><tr><th scope="col" className="table-row-number">STT</th><th>BÁC SĨ</th><th>CHUYÊN KHOA</th><th>SỐ ĐIỆN THOẠI</th><th>KINH NGHIỆM & ĐÁNH GIÁ</th><th>HỒ SƠ</th><th>TÀI KHOẢN</th><th>THAO TÁC</th></tr></thead>
              <tbody>
                {doctors.map((doctor, rowIndex) => {
                  const account = doctorAccounts.find((item) => item.id === doctor.accountId)
                  return (
                  <tr key={doctor.id} className="team-clickable-row" tabIndex={0} aria-label={`Xem chi tiết bác sĩ ${doctor.fullName}`} onClick={() => setDetailDoctor(doctor)} onKeyDown={(event) => { if (event.target === event.currentTarget && (event.key === 'Enter' || event.key === ' ')) { event.preventDefault(); setDetailDoctor(doctor) } }}>
                    <td className="table-row-number">{page * pageSize + rowIndex + 1}</td><td><div className="team-person"><span className="team-avatar">{doctor.fullName.trim().charAt(0).toLocaleUpperCase('vi')}</span><span><strong>{doctor.fullName}</strong><small>{doctor.email}</small></span></div></td>
                    <td><span className="team-role">{doctor.specialtyName}</span></td>
                    <td>{doctor.phone || '—'}</td>
                    <td><span className="team-role">{doctor.experienceYears ?? 0} năm</span><small className="team-secondary">★ {doctor.ratingAvg?.toFixed(1) || 'Chưa có'} · {doctor.ratingCount || 0} lượt đánh giá</small></td>
                    <td><span className={`team-status ${doctor.active ? 'is-active' : 'is-inactive'}`}><i />{doctor.active ? 'Đang hoạt động' : 'Tạm ẩn'}</span></td>
                    <td><span className={`team-status ${account?.status === 'ACTIVE' ? 'is-active' : 'is-inactive'}`}><i />{account ? account.status === 'ACTIVE' ? 'Được phép đăng nhập' : account.status === 'LOCKED' ? 'Đã khóa' : 'Chờ xác thực' : 'Đang tải…'}</span></td>
                    <td><div className="team-row-actions">
                      <button className="team-edit-button" type="button" onClick={(event) => { event.stopPropagation(); openEdit(doctor) }}>Sửa</button>
                      <button className={`team-toggle-button${doctor.active ? ' is-disable-action' : ''}`} type="button" onClick={(event) => { event.stopPropagation(); void toggleActive(doctor) }} disabled={updatingId === doctor.id}>
                        {updatingId === doctor.id ? <Spinner dark /> : doctor.active ? 'Tạm ẩn' : 'Kích hoạt'}
                      </button>
                      <button className="team-edit-button" type="button" onClick={(event) => { event.stopPropagation(); if (account) setResetAccount(account) }} disabled={!account}>Đặt lại mật khẩu</button>
                      {account && <button className={`team-toggle-button${account.status === 'ACTIVE' ? ' is-disable-action' : ''}`} type="button" onClick={(event) => { event.stopPropagation(); void toggleAccountStatus(doctor) }} disabled={updatingId === doctor.id}>{account.status === 'LOCKED' ? 'Mở khóa' : 'Khóa TK'}</button>}
                    </div></td>
                  </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="team-state team-empty"><strong>Chưa có bác sĩ phù hợp</strong><span>Thử đổi bộ lọc hoặc thêm hồ sơ bác sĩ mới.</span></div>
        )}
        <div className="team-pagination">
          <span>{totalElements === 0 ? 'Không có bác sĩ' : `Hiển thị ${page * pageSize + 1}–${Math.min((page + 1) * pageSize, totalElements)} trong ${totalElements} bác sĩ`}</span>
          <div>
            <button type="button" onClick={() => setPage((current) => Math.max(current - 1, 0))} disabled={page === 0 || loading}>Trước</button>
            <span>Trang {totalPages === 0 ? 0 : page + 1} / {totalPages}</span>
            <button type="button" onClick={() => setPage((current) => Math.min(current + 1, totalPages - 1))} disabled={page >= totalPages - 1 || loading}>Sau</button>
          </div>
        </div>
      </section>

      {dialogOpen && <TeamMemberDialog accessToken={accessToken} specialties={specialties} doctor={editingDoctor} mode="doctor" onClose={() => setDialogOpen(false)} onSaved={handleSaved} />}
      {resetAccount && <AdminPasswordResetDialog accessToken={accessToken} accountId={resetAccount.id} accountName={resetAccount.fullName} onClose={() => setResetAccount(null)} onSaved={() => { setResetAccount(null); setNotice({ kind: 'success', text: 'Đã đặt lại mật khẩu và thu hồi các phiên đăng nhập.' }); setRefreshKey((key) => key + 1) }} />}
      {detailDoctor && <DoctorDetailDialog doctor={detailDoctor} onClose={() => setDetailDoctor(null)} onEdit={editFromDetail} />}
    </AdminLayout>
  )
}

function TeamMetricIcon({ kind }: { kind: 'doctor' | 'active' | 'rating' }) {
  const paths = {
    doctor: <><path d="M8 4h8M10 4v4a2 2 0 004 0V4M7 8v2a5 5 0 0010 0V8M12 15v2a4 4 0 004 4h1" /><circle cx="19" cy="21" r="1" /></>,
    active: <><path d="m5 12 4 4L19 6" /></>,
    rating: <><path d="m12 3 2.8 5.7 6.2.9-4.5 4.4 1.1 6.2-5.6-3-5.6 3 1.1-6.2L3 9.6l6.2-.9L12 3z" /></>,
  }
  return <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round">{paths[kind]}</svg>
}
