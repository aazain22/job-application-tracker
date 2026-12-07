import type { JobMarket, JobSearchPage } from '../types/job'
import { api } from './client'

// Calls the Spring Boot API: GET /api/jobs (needs a logged-in user's token).

export async function searchJobs(market: JobMarket, query: string, page: number): Promise<JobSearchPage> {
  const { data } = await api.get<JobSearchPage>('/jobs', {
    params: { market, q: query || undefined, page },
  })
  return data
}
