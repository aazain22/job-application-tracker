import type { JobMatch } from '../types/match'

// Same palette as the dashboard chart (checked for colour-blind contrast); the verdict text is always shown too.
const SCORE_COLORS: Record<JobMatch['verdict'], string> = {
  'Strong fit': 'bg-teal-600',
  'Good fit': 'bg-blue-600',
  'Partial fit': 'bg-yellow-600',
  'Weak fit': 'bg-red-600',
}

/** The AI's analysis of one job, shown under the job card. */
export default function MatchPanel({ match }: { match: JobMatch }) {
  return (
    <div className="space-y-3 rounded-md border border-slate-200 bg-slate-50 p-4 text-sm">
      <div className="flex flex-wrap items-center gap-3">
        <span className={`rounded-md px-2.5 py-1 text-base font-bold text-white ${SCORE_COLORS[match.verdict]}`}>
          {match.score}%
        </span>
        <span className="font-semibold text-slate-800">{match.verdict}</span>
        <span className="text-xs text-slate-500">
          {match.matchingSkills.length} of {match.matchingSkills.length + match.missingSkills.length} key
          requirements in your profile
        </span>
      </div>

      <div className="grid gap-3 sm:grid-cols-2">
        <SkillList title="You have" items={match.matchingSkills} mark="✓" markClass="text-teal-700" />
        <SkillList title="Missing" items={match.missingSkills} mark="✗" markClass="text-red-600" />
      </div>

      {match.summary.length > 0 && (
        <div>
          <p className="font-medium text-slate-700">About the role</p>
          <ul className="mt-1 list-disc space-y-0.5 pl-5 text-slate-600">
            {match.summary.map((point) => (
              <li key={point}>{point}</li>
            ))}
          </ul>
        </div>
      )}

      {match.advice && (
        <p className="text-slate-700">
          <span className="font-medium">Advice:</span> {match.advice}
        </p>
      )}

      <p className="text-xs text-slate-400">AI analysis by {match.model}. It can make mistakes, so check the job page.</p>
    </div>
  )
}

function SkillList(props: { title: string; items: string[]; mark: string; markClass: string }) {
  return (
    <div>
      <p className="font-medium text-slate-700">{props.title}</p>
      {props.items.length === 0 ? (
        <p className="mt-1 text-slate-400">None</p>
      ) : (
        <ul className="mt-1 space-y-0.5">
          {props.items.map((item) => (
            <li key={item} className="text-slate-600">
              <span className={`mr-1.5 font-bold ${props.markClass}`} aria-hidden="true">
                {props.mark}
              </span>
              {item}
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
