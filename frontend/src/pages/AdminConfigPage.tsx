import { useEffect, useState } from 'react'
import AdminLayout from '../layouts/AdminLayout'
import ActionToast from '../components/ui/ActionToast'
import Spinner from '../components/ui/Spinner'
import { WorkspaceHeading, WorkspaceLoading, WorkspaceStatus } from '../components/admin/AdminWorkspace'
import { useAuthSession } from '../hooks/useAuthSession'
import { adminWorkspaceService } from '../services/adminWorkspaceService'
import type { SystemConfig } from '../services/adminWorkspaceService'
import { formatClinicDateTime } from '../utils/dates'
import { getErrorMessage } from '../utils/apiErrors'

const configLabels: Record<string, { title: string; group: string; hint: string; input: 'text' | 'number'; min?: number; max?: number; suffix?: string }> = {
  reminder_hours_before: { title: 'Mốc nhắc lịch', group: 'Lịch hẹn', hint: 'Nhập các mốc cách nhau bằng dấu phẩy, ví dụ 24,2.', input: 'text', suffix: 'giờ' },
  cancel_deadline_hours: { title: 'Hạn hủy lịch', group: 'Lịch hẹn', hint: 'Bệnh nhân có thể hủy trước giờ khám tối thiểu khoảng thời gian này.', input: 'number', min: 0, max: 8760, suffix: 'giờ' },
  reschedule_deadline_hours: { title: 'Hạn đổi lịch', group: 'Lịch hẹn', hint: 'Bệnh nhân có thể đổi lịch trước giờ khám tối thiểu khoảng thời gian này.', input: 'number', min: 0, max: 8760, suffix: 'giờ' },
  slot_hold_minutes: { title: 'Thời gian giữ chỗ', group: 'Lịch hẹn', hint: 'Thời gian giữ slot trong lúc chờ thanh toán.', input: 'number', min: 1, max: 120, suffix: 'phút' },
  refund_full_hours: { title: 'Mốc hoàn đủ', group: 'Hoàn tiền', hint: 'Hủy trước mốc này được hoàn toàn bộ phí.', input: 'number', min: 0, max: 8760, suffix: 'giờ' },
  refund_partial_percent: { title: 'Tỷ lệ hoàn một phần', group: 'Hoàn tiền', hint: 'Tỷ lệ hoàn khi hủy sau mốc hoàn đủ.', input: 'number', min: 0, max: 100, suffix: '%' },
  require_doctor_confirm: { title: 'Bác sĩ xác nhận lịch', group: 'Quy trình duyệt', hint: 'Khóa cấu hình này chưa được API cho phép chỉnh sửa.', input: 'text' },
}

export default function AdminConfigPage() {
  const { session } = useAuthSession()
  const [configs, setConfigs] = useState<SystemConfig[]>([])
  const [drafts, setDrafts] = useState<Record<string, string>>({})
  const [savingKey, setSavingKey] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState<{ kind: 'success' | 'error'; text: string } | null>(null)
  const [refreshKey, setRefreshKey] = useState(0)
  const accessToken = session?.accessToken || ''

  useEffect(() => {
    if (!accessToken) return
    let current = true
    setLoading(true)
    setError('')
    adminWorkspaceService.listConfigs(accessToken).then((response) => {
      if (!current) return
      const items = response.data || []
      setConfigs(items)
      setDrafts(Object.fromEntries(items.map((item) => [item.configKey, item.configValue])))
    }).catch((reason: unknown) => { if (current) setError(getErrorMessage(reason)) })
      .finally(() => { if (current) setLoading(false) })
    return () => { current = false }
  }, [accessToken, refreshKey])

  async function save(config: SystemConfig) {
    const definition = configLabels[config.configKey]
    const value = (drafts[config.configKey] ?? config.configValue).trim()
    if (definition?.input === 'number') {
      const number = Number(value)
      if (!Number.isInteger(number) || (definition.min !== undefined && number < definition.min) || (definition.max !== undefined && number > definition.max)) {
        setNotice({ kind: 'error', text: 'Giá trị của “' + definition.title + '” nằm ngoài giới hạn cho phép.' })
        return
      }
    }
    if (config.configKey === 'reminder_hours_before') {
      const values = value.split(',').map((item) => Number(item.trim()))
      if (!value || values.length > 10 || values.some((item) => !Number.isInteger(item) || item < 1 || item > 8760) || new Set(values).size !== values.length) {
        setNotice({ kind: 'error', text: 'Nhập từ 1 đến 10 mốc nhắc duy nhất, mỗi mốc từ 1 đến 8760 giờ.' })
        return
      }
    }
    setSavingKey(config.configKey)
    setNotice(null)
    try {
      const response = await adminWorkspaceService.updateConfig(accessToken, config.configKey, value)
      const saved = response.data
      if (saved) {
        setConfigs((current) => current.map((item) => item.configKey === saved.configKey ? saved : item))
        setDrafts((current) => ({ ...current, [saved.configKey]: saved.configValue }))
      }
      setNotice({ kind: 'success', text: 'Đã lưu “' + (definition?.title || config.configKey) + '”.' })
    } catch (reason) { setNotice({ kind: 'error', text: getErrorMessage(reason) }) }
    finally { setSavingKey('') }
  }

  const groups = ['Lịch hẹn', 'Hoàn tiền', 'Quy trình duyệt']

  return <AdminLayout title="Cấu hình" activePage="config">
    <WorkspaceHeading title="Cấu hình hệ thống" description="Điều chỉnh nhắc lịch, thời hạn lịch hẹn và chính sách hoàn tiền." />
    <ActionToast notice={notice} setNotice={setNotice} />
    <WorkspaceLoading error={error} loading={loading} onRetry={() => setRefreshKey((value) => value + 1)} />
    {!loading && !error && configs.length === 0 && <div className="workspace-panel workspace-empty"><strong>Chưa có cấu hình</strong><span>Không nhận được cấu hình từ máy chủ.</span></div>}
    {!loading && !error && groups.map((group) => {
      const items = configs.filter((item) => (configLabels[item.configKey]?.group || 'Khác') === group)
      if (items.length === 0) return null
      return <section className="workspace-config-section" key={group}><div className="workspace-section-title"><h2>{group}</h2><p>{group === 'Quy trình duyệt' ? 'Thông tin trạng thái được cung cấp từ cấu hình hiện tại.' : 'Mỗi thay đổi được lưu riêng.'}</p></div><div className="workspace-config-grid">{items.map((config) => {
        const definition = configLabels[config.configKey] || { title: config.configKey, group, hint: config.description, input: 'text' as const }
        const readOnly = config.configKey === 'require_doctor_confirm'
        return <article className="workspace-config-card" key={config.configKey}><div className="workspace-config-heading"><div><h3>{definition.title}</h3><p>{config.description || definition.hint}</p></div>{readOnly && <WorkspaceStatus value={config.configValue} />}</div>
          {readOnly ? <p className="workspace-config-readonly">{config.configValue === 'true' ? 'Đang yêu cầu bác sĩ hoặc lễ tân xác nhận lịch.' : 'Lịch được xác nhận tự động sau thanh toán.'} Cập nhật chưa được hỗ trợ qua API.</p> : <><label className="workspace-config-input"><span>{definition.title}</span><div><input type={definition.input} min={definition.min} max={definition.max} step="1" value={drafts[config.configKey] ?? config.configValue} onChange={(event) => setDrafts((current) => ({ ...current, [config.configKey]: event.target.value }))} /><small>{definition.suffix || ''}</small></div></label><p className="workspace-config-hint">{definition.hint}</p><div className="workspace-config-footer"><span>{config.updatedAt ? 'Cập nhật ' + formatClinicDateTime(config.updatedAt) : 'Chưa cập nhật'}</span><button className="workspace-quiet-button" type="button" onClick={() => void save(config)} disabled={savingKey === config.configKey || (drafts[config.configKey] ?? config.configValue) === config.configValue}>{savingKey === config.configKey ? <><Spinner dark /> Đang lưu</> : 'Lưu thay đổi'}</button></div></>}
        </article>
      })}</div></section>
    })}
  </AdminLayout>
}
