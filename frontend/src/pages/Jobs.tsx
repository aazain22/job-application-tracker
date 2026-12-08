import { useInfiniteQuery, useMutation, useQuery } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'
import { searchJobs } from '../api/jobs'
import { getErrorMessage, getStatus } from '../api/client'
import { analyzeJob, getProfile } from '../api/profile'
import MatchPanel from '../components/MatchPanel'
import { formatPosted, formatSalary, WORK_MODE_COLORS } from '../lib/jobFormat'
import { inputClass } from '../lib/styles'
import type { ApplicationPrefill } from '../types/application'
import type { JobMarket, JobPosting } from '../types/job'

const TABS: { market: JobMarket; label: string; hint: string }[] = [
  { market: 'REMOTE', label: 'Remote', hint: 'Remote jobs open to candidates in India, including work-from-anywhere roles.' },
  { market: 'INDIA', label: 'India: on-site & hybrid', hint: 'Jobs at offices in India. On-site/hybrid is a best guess from the job text.' },
]

export default function Jobs() {
  const [market, setMarket] = useState<JobMarket>('REMOTE')
  const [input, setInput] = useState('')
  const [query, setQuery] = useState('') // the submitted search

  // Only to know whether this server has AI matching (hides "Analyze match" when it doesn't).
  const { data: profile } = useQuery({ queryKey: ['profile'], queryFn: getProfile, staleTime: 5 * 60 * 1000 })
  const aiMatching = profile?.aiMatching ?? false

  const { data, error, isLoading, isError, fetchNextPage, hasNextPage, isFetchingNextPage } = useInfiniteQuery({
    queryKey: ['jobs', market, query],
    queryFn: ({ pageParam }) => searchJobs(market, query, pageParam),
    initialPageParam: 1,
    getNextPageParam: (last) => (last.hasMore ? last.page + 1 : undefined),
    staleTime: 10 * 60 * 1000,
  })

  // Results can shift between pages on the job site, so drop repeats.
  const seen = new Set<string>()
  const jobs = (data?.pages ?? []).flatMap((p) => p.jobs).filter((j) => !seen.has(j.id) && seen.add(j.id))
  const source = data?.pages[0]

  const onSearch = (e: FormEvent) => {
    e.preventDefault()
    setQuery(input.trim())
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold">Find Jobs</h1>
        <p className="mt-1 text-sm text-slate-500">
          Apply on the job's page, then click <span className="font-medium">Track it</span> to add it to your applications.
        </p>
      </div>

      {/* Market tabs */}
      <div className="flex flex-wrap gap-2" role="tablist">
        {TABS.map((tab) => (
          <button
            key={tab.market}
            role="tab"
            aria-selected={market === tab.market}
            onClick={() => setMarket(tab.market)}
            className={`rounded-full px-4 py-1.5 text-sm font-medium ${
              market === tab.market ? 'bg-indigo-600 text-white' : 'bg-white text-slate-600 ring-1 ring-slate-300 hover:bg-slate-100'
            }`}
          >
            {tab.label}
          </button>
        ))}
      </div>
      <p className="-mt-3 text-xs text-slate-500">{TABS.find((t) => t.market === market)?.hint}</p>

      <form onSubmit={onSearch} className="flex max-w-xl gap-2">
        <input
          type="search"
          value={input}
          onChange={(e) => setInput(e.target.value)}
          maxLength={100}
          placeholder="Job title or skill, e.g. Java developer"
          className={inputClass}
        />
        <button
          type="submit"
          className="shrink-0 rounded-md bg-indigo-600 px-4 py-2 text-sm font-medium text-white hover:bg-indigo-700"
        >
          Search
        </button>
      </form>

      {isLoading ? (
        <p className="text-slate-500">Searching jobs...</p>
      ) : isError ? (
        <div className="rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-700">
          {getErrorMessage(error, 'Could not load jobs.')}
        </div>
      ) : jobs.length === 0 ? (
        <div className="rounded-lg border border-dashed border-slate-300 bg-white p-10 text-center text-slate-500">
          No jobs found{query && ` for "${query}"`}. Try different words.
        </div>
      ) : (
        <>
          <ul className="space-y-3">
            {jobs.map((job) => (
              <JobCard key={job.id} job={job} aiMatching={aiMatching} />
            ))}
          </ul>

          {hasNextPage && (
            <div className="text-center">
              <button
                onClick={() => fetchNextPage()}
                disabled={isFetchingNextPage}
                className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-medium hover:bg-slate-100 disabled:opacity-50"
              >
                {isFetchingNextPage ? 'Loading...' : 'Load more jobs'}
              </button>
            </div>
          )}
        </>
      )}

      {/* Credit to the job site: required by their API terms. */}
      {source && (
        <p className="text-center text-xs text-slate-500">
          Jobs by{' '}
          <a href={source.sourceUrl} target="_blank" rel="noopener noreferrer" className="text-indigo-600 hover:underline">
            {source.source}
          </a>
        </p>
      )}
    </div>
  )
}

function JobCard({ job, aiMatching }: { job: JobPosting; aiMatching: boolean }) {
  const navigate = useNavigate()
  const salary = formatSalary(job)
  const posted = formatPosted(job.postedAt)

  // The result is saved on the server, so analyzing the same job again later is instant.
  const analysis = useMutation({ mutationFn: () => analyzeJob(job.id) })

  const trackIt = () => {
    const prefill: ApplicationPrefill = {
      company: job.company.slice(0, 100),
      role: job.title.slice(0, 100),
      location: job.workMode === 'Remote' ? 'Remote' : (job.location ?? '').slice(0, 100),
      jobUrl: job.applyUrl.length <= 500 ? job.applyUrl : '',
      notes: `Found on ${job.source}.`,
    }
    navigate('/applications/new', { state: { prefill } })
  }

  return (
    <li className="space-y-4 rounded-lg border border-slate-200 bg-white p-4 shadow-sm">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-start">
        <CompanyLogo name={job.company} src={job.companyLogo} />

        <div className="min-w-0 flex-1 space-y-1.5">
          <h2 className="font-semibold text-slate-900">{job.title}</h2>
          <p className="text-sm text-slate-600">
            {job.company}
            {job.location && <span className="text-slate-400"> · </span>}
            {job.location}
          </p>
          <div className="flex flex-wrap items-center gap-2 text-xs">
            <span className={`rounded-full px-2 py-0.5 font-medium ring-1 ring-inset ${WORK_MODE_COLORS[job.workMode]}`}>
              {job.workMode}
            </span>
            {job.employmentType && <span className="text-slate-500">{job.employmentType}</span>}
            {salary && <span className="font-medium text-slate-700">{salary}</span>}
            {posted && <span className="text-slate-400">{posted}</span>}
          </div>
          {job.summary && <p className="line-clamp-2 text-sm text-slate-500">{job.summary}</p>}
        </div>

        <div className="flex shrink-0 gap-2 sm:flex-col sm:items-stretch">
          <a
            href={job.applyUrl}
            target="_blank"
            rel="noopener noreferrer"
            className="rounded-md bg-indigo-600 px-4 py-2 text-center text-sm font-medium text-white hover:bg-indigo-700"
          >
            Apply ↗
          </a>
          <button
            onClick={trackIt}
            className="rounded-md border border-slate-300 px-4 py-2 text-sm font-medium hover:bg-slate-100"
          >
            Track it
          </button>
          {aiMatching && !analysis.data && (
            <button
              onClick={() => analysis.mutate()}
              disabled={analysis.isPending}
              className="rounded-md border border-indigo-300 px-4 py-2 text-sm font-medium text-indigo-700 hover:bg-indigo-50 disabled:opacity-60"
            >
              {analysis.isPending ? 'Analyzing...' : 'Analyze match'}
            </button>
          )}
          <span className="hidden text-center text-xs text-slate-400 sm:block">via {job.source}</span>
        </div>
      </div>

      {analysis.isPending && (
        <p className="rounded-md bg-indigo-50 p-3 text-sm text-indigo-800" role="status">
          The AI is reading this job and your profile. A model running on a laptop can take 1–2 minutes.
        </p>
      )}
      {analysis.isError && (
        <p className="rounded-md border border-red-200 bg-red-50 p-3 text-sm text-red-700" role="alert">
          {getErrorMessage(analysis.error, 'Could not analyze this job.')}{' '}
          {getStatus(analysis.error) === 400 && (
            <Link to="/profile" className="font-medium underline">Go to Profile</Link>
          )}
        </p>
      )}
      {analysis.data && <MatchPanel match={analysis.data} />}
    </li>
  )
}

function CompanyLogo({ name, src }: { name: string; src: string | null }) {
  const [failed, setFailed] = useState(false)
  if (src && !failed) {
    return (
      <img
        src={src}
        alt=""
        loading="lazy"
        onError={() => setFailed(true)}
        className="h-12 w-12 shrink-0 rounded-md border border-slate-200 object-contain"
      />
    )
  }
  return (
    <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-md bg-indigo-50 text-lg font-semibold text-indigo-600">
      {name.charAt(0).toUpperCase()}
    </div>
  )
}
