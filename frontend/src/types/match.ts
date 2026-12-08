// Match the Spring Boot backend: ProfileController.ProfileResponse and JobMatchResponse.

export interface Profile {
  name: string
  email: string
  skills: string | null
  aiMatching: boolean // false when the server has no AI model set up
  aiModel: string | null
}

export interface JobMatch {
  jobId: string
  score: number // 0-100: share of the job's key requirements the profile meets
  verdict: 'Strong fit' | 'Good fit' | 'Partial fit' | 'Weak fit'
  matchingSkills: string[]
  missingSkills: string[]
  summary: string[]
  advice: string | null
  model: string
  analyzedAt: string
}
