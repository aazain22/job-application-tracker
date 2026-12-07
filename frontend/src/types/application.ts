// Matches ApplicationResponse / ApplicationRequest in the Spring Boot backend.
export const STATUSES = ['APPLIED', 'INTERVIEW', 'OFFER', 'REJECTED'] as const

export type ApplicationStatus = (typeof STATUSES)[number]

export interface JobApplication {
  id: number
  company: string
  role: string
  status: ApplicationStatus
  appliedDate: string // YYYY-MM-DD
  // Optional fields: the API returns null when they are empty.
  location?: string | null
  jobUrl?: string | null
  notes?: string | null
}

export type JobApplicationInput = Omit<JobApplication, 'id'>

// Passed in router state to /applications/new to pre-fill the form (e.g. "Track it" on the Jobs page).
export type ApplicationPrefill = Partial<Record<'company' | 'role' | 'location' | 'jobUrl' | 'notes', string>>
