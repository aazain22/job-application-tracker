import { statusLabel } from '../lib/status'
import type { ApplicationStatus } from '../types/application'

// Same hues as STATUS_COLORS in lib/status.ts.
const styles: Record<ApplicationStatus, string> = {
  APPLIED: 'bg-blue-100 text-blue-800',
  INTERVIEW: 'bg-yellow-100 text-yellow-800',
  OFFER: 'bg-teal-100 text-teal-800',
  REJECTED: 'bg-red-100 text-red-800',
}

export default function StatusBadge({ status }: { status: ApplicationStatus }) {
  return (
    <span className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${styles[status]}`}>
      {statusLabel(status)}
    </span>
  )
}
