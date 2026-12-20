import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import AdminLayout from '../layouts/AdminLayout'
import SpecialtyFormDialog from '../components/admin/SpecialtyFormDialog'
import NoticeBox from '../components/ui/NoticeBox'
import ActionToast from '../components/ui/ActionToast'
import Spinner from '../components/ui/Spinner'
import { useAuthSession } from '../hooks/useAuthSession'
import { specialtyService } from '../services/specialtyService'
import type { Specialty } from '../services/specialtyService'
import { formatClinicDate } from '../utils/dates'
import { getErrorMessage } from '../utils/apiErrors'
import '../styles/specialties.css'

export default function AdminSpecialtiesPage() {
  const { session } = useAuthSession()
  const accessToken = session?.accessToken || ''
  const [specialties, setSpecialties] = useState<Specialty[]>([])
  const [keywordDraft, setKeywordDraft] = useState('')
  const [activeDraft, setActiveDraft] = useState('')
  const [keyword, setKeyword] = useState('')
  const [activeFilter, setActiveFilter] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState<{ kind: 'success' | 'error'; text: string } | null>(null)
  const [dialogOpen, setDialogOpen] = useState(false)
  const [editingSpecialty, setEditingSpecialty] = useState<Specialty | null>(null)
  const [updatingId, setUpdatingId] = useState<number | null>(null)
  const [refreshKey, setRefreshKey] = useState(0)

  useEffect(() => {
    if (!session) return
    let active = true
    setLoading(true)
    setError('')
    specialtyService.list(accessToken, keyword, activeFilter)
      .then((response) => {
        if (active) setSpecialties(response.data || [])
      })
      .catch((requestError: unknown) => {
        if (active) setError(getErrorMessage(requestError))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [session, keyword, activeFilter, refreshKey])

  if (!session) return null

  function search(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setKeyword(keywordDraft.trim())
    setActiveFilter(activeDraft)
    setNotice(null)
  }

  function openCreate() {
    setEditingSpecialty(null)
    setDialogOpen(true)
  }

  function openEdit(specialty: Specialty) {
    setEditingSpecialty(specialty)
    setDialogOpen(true)
  }

  function handleSaved(message: string) {
    setDialogOpen(false)
    setEditingSpecialty(null)
    setNotice({ kind: 'success', text: message })
    setRefreshKey((key) => key + 1)
  }

  async function toggleActive(specialty: Specialty) {
    setUpdatingId(specialty.id)
    setNotice(null)
    try {
      await specialtyService.setActive(accessToken, specialty.id, !specialty.active)
      setNotice({ kind: 'success', text: specialty.active ? 'Đã tạm ẩn chuyên khoa.' : 'Đã kích hoạt chuyên khoa.' })
      setRefreshKey((key) => key + 1)
    } catch (requestError) {
      setNotice({ kind: 'error', text: getErrorMessage(requestError) })
    } finally {
      setUpdatingId(null)
    }
  }

  const activeCount = specialties.filter((specialty) => specialty.active).length
  const inactiveCount = specialties.length - activeCount

  return (
    <AdminLayout title="Chuyên khoa" activePage="specialties">
      <div className="specialties-heading">
        <div>
          <h1>Chuyên khoa</h1>
          <p>Quản lý danh mục chuyên khoa hiển thị trong hệ thống đặt lịch.</p>
        </div>
        <button className="specialty-create-button" type="button" onClick={openCreate}><span aria-hidden="true">＋</span> Thêm chuyên khoa</button>
      </div>

      <ActionToast notice={notice} setNotice={setNotice} />
      {error && <NoticeBox notice={{ kind: 'error', text: error }} />}

      <div className="specialty-metrics">
        <article className="specialty-metric"><span>Tổng kết quả</span><strong>{specialties.length}</strong><small>Theo điều kiện lọc hiện tại</small></article>
        <article className="specialty-metric specialty-metric-active"><span>Đang hoạt động</span><strong>{activeCount}</strong><small>Được phép hiển thị cho bệnh nhân</small></article>
        <article className="specialty-metric specialty-metric-inactive"><span>Đang tạm ẩn</span><strong>{inactiveCount}</strong><small>Không xuất hiện trong tra cứu công khai</small></article>
      </div>

      <section className="specialty-list-panel">
        <div className="specialty-list-header">
          <div><h2>Danh mục chuyên khoa</h2><p>{loading ? 'Đang tải dữ liệu...' : `${specialties.length} chuyên khoa`}</p></div>
          <form className="specialty-filters" onSubmit={search}>
            <label className="specialty-search-box">
              <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7"><circle cx="10.8" cy="10.8" r="6.8" /><path d="M16 16l5 5" /></svg>
              <input aria-label="Tìm theo tên hoặc mô tả" value={keywordDraft} onChange={(event) => setKeywordDraft(event.target.value)} />
            </label>
            <select aria-label="Lọc theo trạng thái" value={activeDraft} onChange={(event) => {
              const value = event.target.value
              setActiveDraft(value)
              setActiveFilter(value)
              setKeyword(keywordDraft.trim())
            }}>
              <option value="">Tất cả trạng thái</option>
              <option value="true">Đang hoạt động</option>
              <option value="false">Đang tạm ẩn</option>
            </select>
            <button className="specialty-filter-button" type="submit">Lọc</button>
          </form>
        </div>

        {loading && specialties.length === 0 ? (
          <div className="specialty-loading"><Spinner dark /> Đang tải danh mục...</div>
        ) : specialties.length ? (
          <div className="specialty-table-scroll">
            <table className="specialty-table">
              <thead><tr><th scope="col" className="table-row-number">STT</th><th>CHUYÊN KHOA</th><th>NGÀY TẠO</th><th>TRẠNG THÁI</th><th>THAO TÁC</th></tr></thead>
              <tbody>
                {specialties.map((specialty, rowIndex) => (
                  <tr key={specialty.id}>
                    <td className="table-row-number">{rowIndex + 1}</td><td>
                      <div className="specialty-table-name"><span className="specialty-row-mark">{String(specialty.id).padStart(2, '0')}</span><span><strong>{specialty.name}</strong><small>{specialty.description?.trim() || 'Chưa có mô tả'}</small></span></div>
                    </td>
                    <td>{specialty.createdAt ? formatClinicDate(specialty.createdAt) : '—'}</td>
                    <td><span className={`specialty-status ${specialty.active ? 'is-active' : 'is-inactive'}`}><i />{specialty.active ? 'Đang hoạt động' : 'Tạm ẩn'}</span></td>
                    <td>
                      <div className="specialty-row-actions">
                        <button className="specialty-edit-button" type="button" onClick={() => openEdit(specialty)} aria-label={`Sửa ${specialty.name}`}>Sửa</button>
                        <button className={`specialty-toggle-button${specialty.active ? ' is-disable-action' : ''}`} type="button" onClick={() => toggleActive(specialty)} disabled={updatingId === specialty.id}>
                          {updatingId === specialty.id ? <Spinner dark /> : specialty.active ? 'Tạm ẩn' : 'Kích hoạt'}
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="specialty-empty"><span aria-hidden="true">＋</span><strong>Chưa có chuyên khoa phù hợp</strong><p>Thử đổi từ khóa hoặc tạo chuyên khoa mới.</p></div>
        )}
      </section>

      {dialogOpen && <SpecialtyFormDialog accessToken={accessToken} specialty={editingSpecialty} onClose={() => setDialogOpen(false)} onSaved={handleSaved} />}
    </AdminLayout>
  )
}
