import { Link } from 'react-router'

export default function Login() {
  return (
    <div className="flex min-h-screen items-center justify-center">
      <div className="text-center">
        <h1 className="text-2xl font-bold">Login</h1>
        <Link to="/register" className="text-indigo-600 hover:underline">Create an account</Link>
      </div>
    </div>
  )
}
