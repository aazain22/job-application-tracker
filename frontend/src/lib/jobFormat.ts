import type { JobPosting } from '../types/job'

/** "₹15L – ₹25L / year", "$80 – $120 / hour", or null when the job lists no salary. */
export function formatSalary(job: JobPosting): string | null {
  const { salaryMin: min, salaryMax: max, salaryCurrency: currency, salaryPeriod: period } = job
  if (!currency || (min == null && max == null)) return null

  let format: Intl.NumberFormat
  try {
    format = new Intl.NumberFormat(currency === 'INR' ? 'en-IN' : 'en', {
      style: 'currency',
      currency,
      notation: 'compact',
      maximumFractionDigits: 1,
    })
  } catch {
    return null // unknown currency code
  }

  const range =
    min != null && max != null && min !== max
      ? `${format.format(min)} – ${format.format(max)}`
      : format.format((min ?? max)!)
  return period ? `${range} / ${period}` : range
}

/** "Today", "3 days ago", "2 weeks ago"... */
export function formatPosted(postedAt: string | null): string | null {
  if (!postedAt) return null
  const days = Math.floor((Date.now() - new Date(postedAt).getTime()) / 86_400_000)
  if (Number.isNaN(days)) return null
  if (days <= 0) return 'Today'
  if (days === 1) return 'Yesterday'
  if (days < 14) return `${days} days ago`
  if (days < 60) return `${Math.floor(days / 7)} weeks ago`
  return `${Math.floor(days / 30)} months ago`
}

export const WORK_MODE_COLORS: Record<JobPosting['workMode'], string> = {
  Remote: 'bg-teal-50 text-teal-700 ring-teal-200',
  Hybrid: 'bg-amber-50 text-amber-800 ring-amber-200',
  'On-site': 'bg-slate-100 text-slate-700 ring-slate-200',
}
