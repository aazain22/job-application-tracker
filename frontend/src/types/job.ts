// Matches JobSearchPage / JobPosting in the Spring Boot backend.
export const MARKETS = ['REMOTE', 'INDIA'] as const

export type JobMarket = (typeof MARKETS)[number]

export interface JobPosting {
  id: string
  title: string
  company: string
  companyLogo: string | null
  location: string | null
  workMode: 'Remote' | 'Hybrid' | 'On-site'
  employmentType: string | null
  salaryMin: number | null
  salaryMax: number | null
  salaryCurrency: string | null
  salaryPeriod: 'year' | 'month' | 'week' | 'day' | 'hour' | null
  postedAt: string | null // ISO date-time
  summary: string | null
  applyUrl: string
  source: string // job site name, e.g. "Himalayas"
}

export interface JobSearchPage {
  jobs: JobPosting[]
  page: number
  hasMore: boolean
  source: string
  sourceUrl: string
}
