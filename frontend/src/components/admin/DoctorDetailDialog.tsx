import type { Doctor } from '../../services/doctorService'
import { formatClinicDate } from '../../utils/dates'

export default function DoctorDetailDialog({ doctor, onClose, onEdit }: {
  doctor: Doctor
  onClose: () => void
  onEdit: () => void
}) {
  return (
    <div className="team-modal-backdrop doctor-detail-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}>
      <section className="doctor-detail-dialog" role="dialog" aria-modal="true" aria-labelledby="doctor-detail-title">
        <div className="doctor-detail-dialog-heading">
          <div><h2 id="doctor-detail-title">Chi tiết bác sĩ</h2></div>
          <button className="dialog-close" type="button" onClick={onClose} aria-label="Đóng">×</button>
        </div>
        <div className="doctor-detail-identity">
          <span className="team-avatar doctor-detail-avatar">{doctor.fullName.trim().charAt(0).toLocaleUpperCase('vi')}</span>
          <div><h3>{doctor.fullName}</h3><span className={`team-status ${doctor.active ? 'is-active' : 'is-inactive'}`}><i />{doctor.active ? 'Đang hoạt động' : 'Tạm ẩn'}</span></div>
        </div>
        <div className="doctor-detail-dialog-metrics">
          <article><span>Chuyên khoa</span><strong>{doctor.specialtyName}</strong></article>
          <article><span>Kinh nghiệm</span><strong>{doctor.experienceYears ?? 0} năm</strong></article>
          <article><span>Đánh giá</span><strong>{doctor.ratingAvg?.toFixed(1) || 'Chưa có'} / 5 <small>({doctor.ratingCount || 0})</small></strong></article>
        </div>
        <dl className="doctor-dialog-info-grid">
          <div><dt>Email</dt><dd>{doctor.email || 'Chưa cập nhật'}</dd></div>
          <div><dt>Số điện thoại</dt><dd>{doctor.phone || 'Chưa cập nhật'}</dd></div>
          <div><dt>Ngày tạo hồ sơ</dt><dd>{doctor.createdAt ? formatClinicDate(doctor.createdAt) : '—'}</dd></div>
          <div><dt>Mã hồ sơ</dt><dd>#{doctor.id}</dd></div>
        </dl>
        <div className="doctor-dialog-bio"><h3>Giới thiệu chuyên môn</h3><p>{doctor.bio?.trim() || 'Bác sĩ chưa cập nhật phần giới thiệu chuyên môn.'}</p></div>
        <div className="team-dialog-actions">
          <button className="specialty-cancel-button" type="button" onClick={onClose}>Đóng</button>
          <button className="specialty-save-button" type="button" onClick={onEdit}>Cập nhật bác sĩ</button>
        </div>
      </section>
    </div>
  )
}
