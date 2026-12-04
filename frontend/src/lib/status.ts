import type { ApplicationStatus } from '../types/application'

// Chart colours for each status. Checked to stay distinct for colour-blind users;
// StatusBadge uses the same hues so the list and the dashboard match.
export const STATUS_COLORS: Record<ApplicationStatus, string> = {
  APPLIED: '#2563eb', // blue-600
  INTERVIEW: '#ca8a04', // yellow-600
  OFFER: '#0d9488', // teal-600
  REJECTED: '#dc2626', // red-600
}

export const statusLabel = (s: ApplicationStatus) => s.charAt(0) + s.slice(1).toLowerCase()
