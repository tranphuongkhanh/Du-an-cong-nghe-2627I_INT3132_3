export default function Spinner({ dark = false }: { dark?: boolean }) {
  return <span aria-hidden="true" className={`spinner${dark ? ' spinner-dark' : ''}`} />
}
