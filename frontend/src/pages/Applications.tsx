import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import toast from 'react-hot-toast'
import { Link } from 'react-router'
import { deleteApplication, getApplications } from '../api/applications'
import { getErrorMessage } from '../api/client'
import StatusBadge from '../components/StatusBadge'
import { STATUSES, type ApplicationStatus } from '../types/application'

export default function Applications() {
  const queryClient = useQueryClient()
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState<ApplicationStatus | 'ALL'>('ALL')

  const { data: applications = [], isLoading, isError } = useQuery({
    queryKey: ['applications'],
    queryFn: getApplications,
  })

  const deleteMutation = useMutation({
    mutationFn: deleteApplication,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['applications'] })
      toast.success('Application deleted')
    },
    onError: (error) => toast.error(getErrorMessage(error, 'Could not delete application')),
  })

  const handleDelete = (id: number, company: string) => {
    if (confirm(`Delete your application to ${company}?`)) deleteMutation.mutate(id)
  }

  const term = search.trim().toLowerCase()
  const filtered = applications
    .filter((a) => status === 'ALL' || a.status === status)
    .filter((a) => !term || a.company.toLowerCase().includes(term) || a.role.toLowerCase().includes(term))
    .sort((a, b) => b.appliedDate.localeCompare(a.appliedDate))

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <h1 className="text-2xl font-bold">Applications</h1>
        <Link
          to="/applications/new"
          className="rounded-md bg-indigo-600 px-4 py-2 text-sm font-medium text-white hover:bg-indigo-700"
        >
          + Add Application
        </Link>
      </div>

      {/* Filters */}
      <div className="flex flex-wrap gap-3">
        <input
          type="text"
          placeholder="Search company or role..."
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          className="w-full max-w-xs rounded-md border border-slate-300 bg-white px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
        />
        <select
          value={status}
          onChange={(e) => setStatus(e.target.value as ApplicationStatus | 'ALL')}
          className="rounded-md border border-slate-300 bg-white px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
        >
          <option value="ALL">All statuses</option>
          {STATUSES.map((s) => (
            <option key={s} value={s}>
              {s.charAt(0) + s.slice(1).toLowerCase()}
            </option>
          ))}
        </select>
      </div>

      {/* Table */}
      {isLoading ? (
        <p className="text-slate-500">Loading applications...</p>
      ) : isError ? (
        <p className="text-red-600">Failed to load applications.</p>
      ) : filtered.length === 0 ? (
        <div className="rounded-lg border border-dashed border-slate-300 bg-white p-10 text-center text-slate-500">
          No applications found.
        </div>
      ) : (
        <div className="overflow-x-auto rounded-lg border border-slate-200 bg-white shadow-sm">
          <table className="w-full text-left text-sm">
            <thead className="bg-slate-100 text-xs uppercase text-slate-500">
              <tr>
                <th className="px-4 py-3">Company</th>
                <th className="px-4 py-3">Role</th>
                <th className="px-4 py-3">Location</th>
                <th className="px-4 py-3">Applied</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {filtered.map((a) => (
                <tr key={a.id} className="hover:bg-slate-50">
                  <td className="px-4 py-3 font-medium text-slate-900">{a.company}</td>
                  <td className="px-4 py-3">{a.role}</td>
                  <td className="px-4 py-3 text-slate-500">{a.location || '—'}</td>
                  <td className="px-4 py-3 text-slate-500">{a.appliedDate}</td>
                  <td className="px-4 py-3">
                    <StatusBadge status={a.status} />
                  </td>
                  <td className="space-x-3 px-4 py-3 text-right">
                    <Link to={`/applications/${a.id}/edit`} className="font-medium text-indigo-600 hover:underline">
                      Edit
                    </Link>
                    <button
                      onClick={() => handleDelete(a.id, a.company)}
                      disabled={deleteMutation.isPending}
                      className="font-medium text-red-600 hover:underline disabled:opacity-50"
                    >
                      Delete
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <p className="text-sm text-slate-500">
        Showing {filtered.length} of {applications.length} applications
      </p>
    </div>
  )
}
