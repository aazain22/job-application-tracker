// Keep this in sync with the Spring Boot DTO later.
export const STATUSES = ['APPLIED', 'INTERVIEW', 'OFFER', 'REJECTED'] as const

export type ApplicationStatus = (typeof STATUSES)[number]

export interface JobApplication {
  id: number
  company: string
  role: string
  status: ApplicationStatus
  appliedDate: string // YYYY-MM-DD
  location?: string
  jobUrl?: string
  notes?: string
}

export type JobApplicationInput = Omit<JobApplication, 'id'>
