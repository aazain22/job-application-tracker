import type { JobApplication, JobApplicationInput } from '../types/application'
import { api } from './client'

// Calls the Spring Boot API: /api/applications (needs a logged-in user's token).

export async function getApplications(): Promise<JobApplication[]> {
  const { data } = await api.get<JobApplication[]>('/applications')
  return data
}

export async function getApplication(id: number): Promise<JobApplication> {
  const { data } = await api.get<JobApplication>(`/applications/${id}`)
  return data
}

export async function createApplication(input: JobApplicationInput): Promise<JobApplication> {
  const { data } = await api.post<JobApplication>('/applications', input)
  return data
}

export async function updateApplication(id: number, input: JobApplicationInput): Promise<JobApplication> {
  const { data } = await api.put<JobApplication>(`/applications/${id}`, input)
  return data
}

export async function deleteApplication(id: number): Promise<void> {
  await api.delete(`/applications/${id}`)
}
