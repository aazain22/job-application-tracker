import { Link } from 'react-router'

export default function Register() {
  return (
    <div className="flex min-h-screen items-center justify-center">
      <div className="text-center">
        <h1 className="text-2xl font-bold">Register</h1>
        <Link to="/login" className="text-indigo-600 hover:underline">Already have an account? Login</Link>
      </div>
    </div>
  )
}
