import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import toast from 'react-hot-toast'
import { Link } from 'react-router'
import { z } from 'zod'
import { getErrorMessage } from '../api/client'
import { useAuth } from '../auth/useAuth'
import AuthCard, { FormField } from '../components/AuthCard'
import { inputClass, submitClass } from '../lib/styles'

const schema = z
  .object({
    name: z.string().trim().min(2, 'Name must be at least 2 characters').max(50),
    email: z.email('Enter a valid email'),
    password: z.string().min(8, 'Password must be at least 8 characters'),
    confirmPassword: z.string(),
  })
  .refine((v) => v.password === v.confirmPassword, {
    message: 'Passwords do not match',
    path: ['confirmPassword'],
  })

type FormValues = z.infer<typeof schema>

export default function Register() {
  const { register: registerUser } = useAuth()
  const [serverError, setServerError] = useState('')

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: { name: '', email: '', password: '', confirmPassword: '' },
  })

  const onSubmit = async ({ name, email, password }: FormValues) => {
    setServerError('')
    try {
      await registerUser({ name, email, password }) // GuestRoute then redirects to the dashboard
      toast.success('Account created!')
    } catch (e) {
      setServerError(getErrorMessage(e, 'Sign up failed'))
    }
  }

  return (
    <AuthCard title="Create an account" subtitle="Start tracking your job search">
      <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-4">
        {serverError && (
          <p className="rounded-md bg-red-50 px-3 py-2 text-sm text-red-700">{serverError}</p>
        )}
        <FormField label="Name" error={errors.name?.message}>
          <input autoComplete="name" {...register('name')} className={inputClass} />
        </FormField>
        <FormField label="Email" error={errors.email?.message}>
          <input type="email" autoComplete="email" {...register('email')} className={inputClass} />
        </FormField>
        <FormField label="Password" error={errors.password?.message}>
          <input type="password" autoComplete="new-password" {...register('password')} className={inputClass} />
        </FormField>
        <FormField label="Confirm password" error={errors.confirmPassword?.message}>
          <input type="password" autoComplete="new-password" {...register('confirmPassword')} className={inputClass} />
        </FormField>
        <button type="submit" disabled={isSubmitting} className={submitClass}>
          {isSubmitting ? 'Creating account...' : 'Sign up'}
        </button>
      </form>
      <p className="mt-6 text-center text-sm text-slate-500">
        Already have an account?{' '}
        <Link to="/login" className="font-medium text-indigo-600 hover:underline">
          Log in
        </Link>
      </p>
    </AuthCard>
  )
}
