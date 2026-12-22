import { useRef } from 'react'
import Spinner from './Spinner'

type Props = { busy: boolean; onSignOut: (allDevices: boolean) => Promise<void> }

export default function LogoutActions({ busy, onSignOut }: Props) {
  const dialog = useRef<HTMLDialogElement>(null)

  function signOut(allDevices: boolean) {
    dialog.current?.close()
    void onSignOut(allDevices)
  }

  return <>
    <button className="admin-logout" type="button" onClick={() => dialog.current?.showModal()} disabled={busy}>
      {busy ? <Spinner dark /> : <span aria-hidden="true">↗</span>} Đăng xuất
    </button>
    <dialog className="confirmation-dialog" ref={dialog} aria-labelledby="logout-title">
      <h2 id="logout-title">Bạn muốn đăng xuất ở đâu?</h2>
      <p>Nếu chọn mọi thiết bị, các phiên khác sẽ không được gia hạn và có thể tiếp tục hoạt động đến khi hết hạn truy cập.</p>
      <div className="confirmation-actions">
        <button type="button" onClick={() => dialog.current?.close()}>Hủy</button>
        <button type="button" onClick={() => signOut(true)}>Mọi thiết bị</button>
        <button type="button" className="confirmation-primary" onClick={() => signOut(false)}>Thiết bị này</button>
      </div>
    </dialog>
  </>
}
