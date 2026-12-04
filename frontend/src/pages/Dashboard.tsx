import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { Bar, BarChart, Cell, LabelList, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { getApplications } from '../api/applications'
import StatusBadge from '../components/StatusBadge'
import { STATUS_COLORS, statusLabel } from '../lib/status'
import { STATUSES } from '../types/application'

export default function Dashboard() {
  const { data: applications = [], isLoading, isError } = useQuery({
    queryKey: ['applications'],
    queryFn: getApplications,
  })

  if (isLoading) return <p className="text-slate-500">Loading dashboard...</p>
  if (isError) return <p className="text-red-600">Failed to load dashboard.</p>

  const total = applications.length
  const countOf = (s: (typeof STATUSES)[number]) => applications.filter((a) => a.status === s).length
  const chartData = STATUSES.map((s) => ({ status: s, label: statusLabel(s), count: countOf(s) }))

  const interviews = countOf('INTERVIEW')
  const offers = countOf('OFFER')
  // "Response rate" = applications that got past the first stage.
  const responseRate = total ? Math.round(((interviews + offers) / total) * 100) : 0

  const recent = [...applications].sort((a, b) => b.appliedDate.localeCompare(a.appliedDate)).slice(0, 5)

  if (total === 0) {
    return (
      <div className="space-y-4">
        <h1 className="text-2xl font-bold">Dashboard</h1>
        <div className="rounded-lg border border-dashed border-slate-300 bg-white p-10 text-center text-slate-500">
          No applications yet.{' '}
          <Link to="/applications/new" className="font-medium text-indigo-600 hover:underline">
            Add your first one
          </Link>
        </div>
      </div>
    )
  }

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold">Dashboard</h1>

      {/* Stat tiles */}
      <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
        <StatTile label="Total applications" value={total} />
        <StatTile label="Interviews" value={interviews} />
        <StatTile label="Offers" value={offers} />
        <StatTile label="Response rate" value={`${responseRate}%`} hint="Interviews + offers ÷ total" />
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        {/* Chart */}
        <section className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm">
          <h2 className="mb-4 font-semibold text-slate-900">Applications by status</h2>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={chartData} layout="vertical" margin={{ top: 0, right: 32, bottom: 0, left: 8 }} barCategoryGap={12}>
                <XAxis type="number" hide domain={[0, 'dataMax']} />
                <YAxis
                  type="category"
                  dataKey="label"
                  width={80}
                  axisLine={false}
                  tickLine={false}
                  tick={{ fill: '#475569', fontSize: 13 }}
                />
                <Tooltip
                  cursor={{ fill: '#f1f5f9' }}
                  formatter={(value) => [value, 'Applications']}
                  contentStyle={{ borderRadius: 8, borderColor: '#e2e8f0', fontSize: 13 }}
                />
                <Bar dataKey="count" radius={[0, 4, 4, 0]} maxBarSize={28}>
                  {chartData.map((d) => (
                    <Cell key={d.status} fill={STATUS_COLORS[d.status]} />
                  ))}
                  <LabelList dataKey="count" position="right" fill="#334155" fontSize={13} />
                </Bar>
              </BarChart>
            </ResponsiveContainer>
          </div>
        </section>

        {/* Recent applications */}
        <section className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="font-semibold text-slate-900">Recent applications</h2>
            <Link to="/applications" className="text-sm font-medium text-indigo-600 hover:underline">
              View all
            </Link>
          </div>
          <ul className="divide-y divide-slate-100">
            {recent.map((a) => (
              <li key={a.id} className="flex items-center justify-between py-3">
                <div>
                  <p className="font-medium text-slate-900">{a.company}</p>
                  <p className="text-sm text-slate-500">
                    {a.role} · {a.appliedDate}
                  </p>
                </div>
                <StatusBadge status={a.status} />
              </li>
            ))}
          </ul>
        </section>
      </div>
    </div>
  )
}

function StatTile({ label, value, hint }: { label: string; value: number | string; hint?: string }) {
  return (
    <div className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm">
      <p className="text-sm text-slate-500">{label}</p>
      <p className="mt-1 text-3xl font-bold text-slate-900">{value}</p>
      {hint && <p className="mt-1 text-xs text-slate-400">{hint}</p>}
    </div>
  )
}
