import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import toast from 'react-hot-toast'
import { Link } from 'react-router'
import { z } from 'zod'
import { DEMO_USER } from '../api/auth'
import { getErrorMessage } from '../api/client'
import { useAuth } from '../auth/useAuth'
import AuthCard, { FormField } from '../components/AuthCard'
import { inputClass, submitClass } from '../lib/styles'

const schema = z.object({
  email: z.email('Enter a valid email'),
  password: z.string().min(1, 'Password is required'),
})

type FormValues = z.infer<typeof schema>

export default function Login() {
  const { login } = useAuth()
  const [serverError, setServerError] = useState('')

  const {
    register,
    handleSubmit,
    setValue,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({ resolver: zodResolver(schema), defaultValues: { email: '', password: '' } })

  const onSubmit = async (values: FormValues) => {
    setServerError('')
    try {
      await login(values) // GuestRoute then redirects to where the user was going
      toast.success('Welcome back!')
    } catch (e) {
      setServerError(getErrorMessage(e, 'Login failed'))
    }
  }

  const fillDemo = () => {
    setValue('email', DEMO_USER.email, { shouldValidate: true })
    setValue('password', DEMO_USER.password, { shouldValidate: true })
  }

  return (
    <AuthCard title="Log in" subtitle="Track every job application in one place">
      <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-4">
        {serverError && (
          <p className="rounded-md bg-red-50 px-3 py-2 text-sm text-red-700">{serverError}</p>
        )}
        <FormField label="Email" error={errors.email?.message}>
          <input type="email" autoComplete="email" {...register('email')} className={inputClass} />
        </FormField>
        <FormField label="Password" error={errors.password?.message}>
          <input type="password" autoComplete="current-password" {...register('password')} className={inputClass} />
        </FormField>
        <button type="submit" disabled={isSubmitting} className={submitClass}>
          {isSubmitting ? 'Logging in...' : 'Log in'}
        </button>
        {isSubmitting && (
          <p className="text-center text-xs text-slate-500">
            The free server sleeps when idle, so the first login can take up to a minute.
          </p>
        )}
        <button
          type="button"
          onClick={fillDemo}
          className="w-full rounded-md border border-slate-300 px-4 py-2 text-sm font-medium hover:bg-slate-100"
        >
          Use demo account
        </button>
      </form>
      <p className="mt-6 text-center text-sm text-slate-500">
        No account?{' '}
        <Link to="/register" className="font-medium text-indigo-600 hover:underline">
          Sign up
        </Link>
      </p>
    </AuthCard>
  )
}
