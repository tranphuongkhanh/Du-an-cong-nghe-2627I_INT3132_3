import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import AdminLayout from '../layouts/AdminLayout'
import NoticeBox from '../components/ui/NoticeBox'
import ActionToast from '../components/ui/ActionToast'
import Spinner from '../components/ui/Spinner'
import { WorkspaceHeading, WorkspaceLoading, WorkspaceStatus } from '../components/admin/AdminWorkspace'
import { useAuthSession } from '../hooks/useAuthSession'
import { adminWorkspaceService } from '../services/adminWorkspaceService'
import type { ClinicService } from '../services/adminWorkspaceService'
import { specialtyService } from '../services/specialtyService'
import type { Specialty } from '../services/specialtyService'
import { formatClinicDate, formatVnd } from '../utils/dates'
import { getErrorMessage } from '../utils/apiErrors'

function ServiceDialog({ token, specialties, service, onClose, onSaved }: { token: string; specialties: Specialty[]; service: ClinicService | null; onClose: () => void; onSaved: (message: string) => void }) {
  const [specialtyId, setSpecialtyId] = useState(service ? String(service.specialtyId) : '')
  const [name, setName] = useState(service?.name || '')
  const [description, setDescription] = useState(service?.description || '')
  const [price, setPrice] = useState(service ? String(service.price) : '')
  const [active, setActive] = useState(service?.active ?? true)
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!specialtyId || !name.trim() || !Number.isFinite(Number(price)) || Number(price) < 0) {
      setError('Nhập tên, chuyên khoa và giá hợp lệ.')
      return
    }
    setSaving(true)
    setError('')
    const input = { specialtyId: Number(specialtyId), name: name.trim(), description: description.trim(), price: Number(price), active }
    try {
      if (service) await adminWorkspaceService.updateService(token, service.id, input)
      else await adminWorkspaceService.createService(token, input)
      onSaved(service ? 'Đã cập nhật dịch vụ.' : 'Đã thêm dịch vụ mới.')
    } catch (reason) { setError(getErrorMessage(reason)); setSaving(false) }
  }

  return <div className="team-modal-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget && !saving) onClose() }}><section className="team-dialog workspace-dialog" role="dialog" aria-modal="true" aria-labelledby="service-dialog-title">
    <div className="team-dialog-heading"><div><p className="team-dialog-kicker">DỊCH VỤ KHÁM</p><h2 id="service-dialog-title">{service ? 'Cập nhật dịch vụ' : 'Thêm dịch vụ'}</h2></div><button className="dialog-close" type="button" onClick={onClose} disabled={saving} aria-label="Đóng">×</button></div>
    {error && <NoticeBox notice={{ kind: 'error', text: error }} />}
    <form className="team-form" onSubmit={submit}>
      <div className="team-field"><label htmlFor="service-name">Tên dịch vụ</label><input id="service-name" value={name} onChange={(event) => setName(event.target.value)} maxLength={150} required /></div>
      <div className="team-field-grid"><div className="team-field"><label htmlFor="service-specialty">Chuyên khoa</label><select id="service-specialty" value={specialtyId} onChange={(event) => setSpecialtyId(event.target.value)} required><option value="">Chọn chuyên khoa</option>{specialties.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select></div><div className="team-field"><label htmlFor="service-price">Giá (VND)</label><input id="service-price" type="number" min="0" step="1000" value={price} onChange={(event) => setPrice(event.target.value)} required /></div></div>
      <div className="team-field"><label htmlFor="service-description">Mô tả</label><textarea id="service-description" value={description} onChange={(event) => setDescription(event.target.value)} rows={3} /></div>
      <label className="team-active-toggle"><input type="checkbox" checked={active} onChange={(event) => setActive(event.target.checked)} /> Hiển thị dịch vụ cho bệnh nhân</label>
      <div className="team-dialog-actions"><button className="team-edit-button" type="button" onClick={onClose} disabled={saving}>Hủy</button><button className="team-create-button" type="submit" disabled={saving}>{saving ? <Spinner /> : 'Lưu dịch vụ'}</button></div>
    </form>
  </section></div>
}

export default function AdminServicesPage() {
  const { session } = useAuthSession()
  const [services, setServices] = useState<ClinicService[]>([])
  const [specialties, setSpecialties] = useState<Specialty[]>([])
  const [keywordDraft, setKeywordDraft] = useState('')
  const [specialtyDraft, setSpecialtyDraft] = useState('')
  const [activeDraft, setActiveDraft] = useState('')
  const [filters, setFilters] = useState({ keyword: '', specialtyId: '', active: '' })
  const [selectedService, setSelectedService] = useState<ClinicService | null>(null)
  const [dialogOpen, setDialogOpen] = useState(false)
  const [updatingId, setUpdatingId] = useState<number | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [lookupError, setLookupError] = useState('')
  const [notice, setNotice] = useState<{ kind: 'success' | 'error'; text: string } | null>(null)
  const [refreshKey, setRefreshKey] = useState(0)
  const accessToken = session?.accessToken || ''

  useEffect(() => {
    if (!accessToken) return
    let current = true
    specialtyService.list(accessToken, '', '').then((response) => { if (current) setSpecialties(response.data || []) })
      .catch((reason: unknown) => { if (current) setLookupError(getErrorMessage(reason)) })
    return () => { current = false }
  }, [accessToken])

  useEffect(() => {
    if (!accessToken) return
    let current = true
    setLoading(true)
    setError('')
    adminWorkspaceService.listServices(accessToken, filters)
      .then((response) => { if (current) setServices(response.data || []) })
      .catch((reason: unknown) => { if (current) setError(getErrorMessage(reason)) })
      .finally(() => { if (current) setLoading(false) })
    return () => { current = false }
  }, [accessToken, filters, refreshKey])

  function applyFilters(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setFilters({ keyword: keywordDraft.trim(), specialtyId: specialtyDraft, active: activeDraft })
  }

  async function toggleService(service: ClinicService) {
    setUpdatingId(service.id)
    setNotice(null)
    try {
      await adminWorkspaceService.setServiceActive(accessToken, service.id, !service.active)
      setNotice({ kind: 'success', text: service.active ? 'Đã ẩn dịch vụ.' : 'Đã kích hoạt dịch vụ.' })
      setRefreshKey((value) => value + 1)
    } catch (reason) { setNotice({ kind: 'error', text: getErrorMessage(reason) }) }
    finally { setUpdatingId(null) }
  }

  function saved(message: string) {
    setDialogOpen(false)
    setSelectedService(null)
    setNotice({ kind: 'success', text: message })
    setRefreshKey((value) => value + 1)
  }

  return <AdminLayout title="Dịch vụ & bảng giá" activePage="services">
    <WorkspaceHeading title="Dịch vụ & bảng giá" description="Cập nhật danh mục khám và mức phí theo chuyên khoa." action={<button className="workspace-primary-button" type="button" onClick={() => { setSelectedService(null); setDialogOpen(true) }}>＋ Thêm dịch vụ</button>} />
    <ActionToast notice={notice} setNotice={setNotice} />
    {lookupError && <NoticeBox notice={{ kind: 'error', text: lookupError }} />}
    <section className="workspace-panel workspace-filter-panel"><form className="workspace-filters" onSubmit={applyFilters}>
      <label className="workspace-search-field"><span>Tìm dịch vụ</span><input value={keywordDraft} onChange={(event) => setKeywordDraft(event.target.value)} placeholder="Tên hoặc mô tả dịch vụ" /></label>
      <label><span>Chuyên khoa</span><select value={specialtyDraft} onChange={(event) => setSpecialtyDraft(event.target.value)}><option value="">Tất cả chuyên khoa</option>{specialties.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select></label>
      <label><span>Trạng thái</span><select value={activeDraft} onChange={(event) => setActiveDraft(event.target.value)}><option value="">Tất cả</option><option value="true">Đang hiển thị</option><option value="false">Đang ẩn</option></select></label>
      <button className="workspace-primary-button" type="submit">Lọc dịch vụ</button>
    </form></section>
    <section className="workspace-panel workspace-table-panel">
      <div className="workspace-panel-heading"><div><h2>Danh mục dịch vụ</h2><p>{services.length} dịch vụ</p></div></div>
      <WorkspaceLoading error={error} loading={loading} onRetry={() => setRefreshKey((value) => value + 1)} />
      {!loading && !error && services.length === 0 && <div className="workspace-empty"><strong>Chưa có dịch vụ phù hợp</strong><span>Thử đổi bộ lọc hoặc thêm dịch vụ mới.</span></div>}
      {!loading && !error && services.length > 0 && <div className="workspace-table-scroll"><table className="workspace-table"><thead><tr><th scope="col" className="table-row-number">STT</th><th>Tên dịch vụ</th><th>Chuyên khoa</th><th>Giá niêm yết</th><th>Cập nhật</th><th>Trạng thái</th><th>Thao tác</th></tr></thead><tbody>{services.map((service, rowIndex) => <tr key={service.id}>
        <td className="table-row-number">{rowIndex + 1}</td><td><strong>{service.name}</strong><small className="workspace-cell-secondary">{service.description || 'Chưa có mô tả'}</small></td><td>{service.specialtyName}</td><td className="workspace-amount">{formatVnd(service.price)}</td><td>{formatClinicDate(service.updatedAt || service.createdAt)}</td><td><WorkspaceStatus value={String(service.active)} /></td><td><div className="workspace-actions"><button className="workspace-quiet-button" type="button" onClick={() => { setSelectedService(service); setDialogOpen(true) }}>Sửa</button><button className="workspace-link-button" type="button" disabled={updatingId === service.id} onClick={() => void toggleService(service)}>{updatingId === service.id ? 'Đang lưu…' : service.active ? 'Ẩn dịch vụ' : 'Kích hoạt'}</button></div></td>
      </tr>)}</tbody></table></div>}
    </section>
    {dialogOpen && <ServiceDialog token={accessToken} specialties={specialties} service={selectedService} onClose={() => setDialogOpen(false)} onSaved={saved} />}
  </AdminLayout>
}
