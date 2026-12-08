import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import toast from 'react-hot-toast'
import { Link } from 'react-router'
import { getErrorMessage } from '../api/client'
import { getProfile, updateProfile } from '../api/profile'
import { inputClass } from '../lib/styles'
import type { Profile as ProfileData } from '../types/match'

const MAX_LENGTH = 2000

export default function Profile() {
  const { data: profile, isLoading, isError } = useQuery({ queryKey: ['profile'], queryFn: getProfile })

  if (isLoading) return <p className="text-slate-500">Loading profile...</p>
  if (isError || !profile) return <p className="text-red-600">Failed to load your profile.</p>

  // Keyed so the form starts from the saved text once it has loaded.
  return <ProfileForm key={profile.skills ?? ''} profile={profile} />
}

function ProfileForm({ profile }: { profile: ProfileData }) {
  const queryClient = useQueryClient()
  const [skills, setSkills] = useState(profile.skills ?? '')

  const saveMutation = useMutation({
    mutationFn: () => updateProfile(skills),
    onSuccess: (saved) => {
      queryClient.setQueryData(['profile'], saved)
      toast.success('Profile saved')
    },
    onError: (error) => toast.error(getErrorMessage(error, 'Could not save profile')),
  })

  const unchanged = skills.trim() === (profile.skills ?? '')

  return (
    <div className="mx-auto max-w-2xl space-y-6">
      <div>
        <h1 className="text-2xl font-bold">Profile</h1>
        <p className="mt-1 text-sm text-slate-500">
          {profile.name} · {profile.email}
        </p>
      </div>

      <form
        onSubmit={(e) => {
          e.preventDefault()
          saveMutation.mutate()
        }}
        className="space-y-4 rounded-lg border border-slate-200 bg-white p-6 shadow-sm"
      >
        <label className="block space-y-1">
          <span className="text-sm font-medium text-slate-700">Skills and experience</span>
          <textarea
            value={skills}
            onChange={(e) => setSkills(e.target.value)}
            rows={8}
            maxLength={MAX_LENGTH}
            className={inputClass}
            placeholder={
              'e.g. Java developer with 1 year of experience.\nSkills: Java, Spring Boot, PostgreSQL, React, Git.\nB.Tech in Computer Science.'
            }
          />
          <span className="flex justify-between text-xs text-slate-500">
            <span>Used by "Analyze match" on the Find Jobs page. Skills, tools, years of experience, education.</span>
            <span>
              {skills.length}/{MAX_LENGTH}
            </span>
          </span>
        </label>

        <div className="flex justify-end">
          <button
            type="submit"
            disabled={saveMutation.isPending || unchanged}
            className="rounded-md bg-indigo-600 px-4 py-2 text-sm font-medium text-white hover:bg-indigo-700 disabled:opacity-50"
          >
            {saveMutation.isPending ? 'Saving...' : 'Save'}
          </button>
        </div>
      </form>

      <div className="rounded-lg border border-slate-200 bg-white p-4 text-sm text-slate-600">
        {profile.aiMatching ? (
          <>
            <p>
              <span className="font-medium text-slate-800">AI matching is on</span> ({profile.aiModel}). On{' '}
              <Link to="/jobs" className="text-indigo-600 hover:underline">Find Jobs</Link>, click{' '}
              <span className="font-medium">Analyze match</span> on any job.
            </p>
            <p className="mt-1 text-xs text-slate-500">
              Your skills text and the job description are sent to the AI model when you analyze a job.
            </p>
          </>
        ) : (
          <p>
            <span className="font-medium text-slate-800">AI matching is off on this server.</span> Your profile is
            still saved, ready for when it's turned on.
          </p>
        )}
      </div>
    </div>
  )
}
