import type { JobMatch, Profile } from '../types/match'
import { api } from './client'

// Calls the Spring Boot API: /api/profile and /api/jobs/match (need a logged-in user's token).

export async function getProfile(): Promise<Profile> {
  const { data } = await api.get<Profile>('/profile')
  return data
}

export async function updateProfile(skills: string): Promise<Profile> {
  const { data } = await api.put<Profile>('/profile', { skills })
  return data
}

/** Asks the AI model how well a job fits the profile. A local model can take a minute or two. */
export async function analyzeJob(jobId: string): Promise<JobMatch> {
  const { data } = await api.post<JobMatch>('/jobs/match', { jobId })
  return data
}
