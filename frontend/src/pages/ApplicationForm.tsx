import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import { useForm } from 'react-hook-form'
import toast from 'react-hot-toast'
import { Link, useLocation, useNavigate, useParams } from 'react-router'
import { z } from 'zod'
import { createApplication, getApplication, updateApplication } from '../api/applications'
import { getErrorMessage } from '../api/client'
import { inputClass } from '../lib/styles'
import {
  STATUSES,
  type ApplicationPrefill,
  type JobApplication,
  type JobApplicationInput,
} from '../types/application'

// Validation rules. The backend will validate the same fields again.
const schema = z.object({
  company: z.string().trim().min(1, 'Company is required').max(100),
  role: z.string().trim().min(1, 'Role is required').max(100),
  status: z.enum(STATUSES),
  appliedDate: z.string().min(1, 'Applied date is required'),
  location: z.string().trim().max(100),
  jobUrl: z.union([z.literal(''), z.url('Enter a valid URL (https://...)')]),
  notes: z.string().max(1000, 'Notes must be under 1000 characters'),
})

type FormValues = z.infer<typeof schema>

const today = () => {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

const emptyForm: FormValues = {
  company: '',
  role: '',
  status: 'APPLIED',
  appliedDate: today(),
  location: '',
  jobUrl: '',
  notes: '',
}

const toFormValues = (a: JobApplication): FormValues => ({
  company: a.company,
  role: a.role,
  status: a.status,
  appliedDate: a.appliedDate,
  location: a.location ?? '',
  jobUrl: a.jobUrl ?? '',
  notes: a.notes ?? '',
})

// Empty optional fields are sent as "not set" instead of "".
const toInput = (v: FormValues): JobApplicationInput => ({
  ...v,
  location: v.location || undefined,
  jobUrl: v.jobUrl || undefined,
  notes: v.notes || undefined,
})


export default function ApplicationForm() {
  const { id } = useParams()
  const isEdit = Boolean(id)
  const appId = Number(id)
  const navigate = useNavigate()
  // "Track it" on the Jobs page opens this form with the job's details filled in.
  const prefill = (useLocation().state as { prefill?: ApplicationPrefill } | null)?.prefill
  const queryClient = useQueryClient()

  const { data: existing, isLoading, isError } = useQuery({
    queryKey: ['applications', appId],
    queryFn: () => getApplication(appId),
    enabled: isEdit,
  })

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: isEdit ? emptyForm : { ...emptyForm, ...prefill },
    values: existing ? toFormValues(existing) : undefined, // fills the form in edit mode
  })

  const saveMutation = useMutation({
    mutationFn: (input: JobApplicationInput) =>
      isEdit ? updateApplication(appId, input) : createApplication(input),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['applications'] })
      toast.success(isEdit ? 'Application updated' : 'Application added')
      navigate('/applications')
    },
    onError: (error) => toast.error(getErrorMessage(error, 'Could not save application')),
  })

  const onSubmit = (values: FormValues) => saveMutation.mutate(toInput(values))

  if (isEdit && isLoading) return <p className="text-slate-500">Loading application...</p>
  if (isEdit && isError) {
    return (
      <div className="space-y-2">
        <p className="text-red-600">Application not found.</p>
        <Link to="/applications" className="text-indigo-600 hover:underline">Back to applications</Link>
      </div>
    )
  }

  return (
    <div className="mx-auto max-w-2xl space-y-6">
      <h1 className="text-2xl font-bold">{isEdit ? 'Edit Application' : 'Add Application'}</h1>

      <form
        onSubmit={handleSubmit(onSubmit)}
        noValidate
        className="space-y-5 rounded-lg border border-slate-200 bg-white p-6 shadow-sm"
      >
        <div className="grid gap-5 sm:grid-cols-2">
          <Field label="Company *" error={errors.company?.message}>
            <input {...register('company')} className={inputClass} placeholder="e.g. Google" />
          </Field>

          <Field label="Role *" error={errors.role?.message}>
            <input {...register('role')} className={inputClass} placeholder="e.g. Java Developer" />
          </Field>

          <Field label="Status *" error={errors.status?.message}>
            <select {...register('status')} className={inputClass}>
              {STATUSES.map((s) => (
                <option key={s} value={s}>
                  {s.charAt(0) + s.slice(1).toLowerCase()}
                </option>
              ))}
            </select>
          </Field>

          <Field label="Applied date *" error={errors.appliedDate?.message}>
            <input type="date" {...register('appliedDate')} className={inputClass} />
          </Field>

          <Field label="Location" error={errors.location?.message}>
            <input {...register('location')} className={inputClass} placeholder="e.g. Bangalore / Remote" />
          </Field>

          <Field label="Job posting URL" error={errors.jobUrl?.message}>
            <input type="url" {...register('jobUrl')} className={inputClass} placeholder="https://..." />
          </Field>
        </div>

        <Field label="Notes" error={errors.notes?.message}>
          <textarea
            {...register('notes')}
            rows={4}
            className={inputClass}
            placeholder="Recruiter name, interview rounds, salary range..."
          />
        </Field>

        <div className="flex justify-end gap-3">
          <Link
            to="/applications"
            className="rounded-md border border-slate-300 px-4 py-2 text-sm font-medium hover:bg-slate-100"
          >
            Cancel
          </Link>
          <button
            type="submit"
            disabled={saveMutation.isPending}
            className="rounded-md bg-indigo-600 px-4 py-2 text-sm font-medium text-white hover:bg-indigo-700 disabled:opacity-50"
          >
            {saveMutation.isPending ? 'Saving...' : isEdit ? 'Save Changes' : 'Add Application'}
          </button>
        </div>
      </form>
    </div>
  )
}

function Field({ label, error, children }: { label: string; error?: string; children: ReactNode }) {
  return (
    <label className="block space-y-1">
      <span className="text-sm font-medium text-slate-700">{label}</span>
      {children}
      {error && <span className="block text-xs text-red-600">{error}</span>}
    </label>
  )
}
