import { useParams } from 'react-router'

export default function ApplicationForm() {
  const { id } = useParams()
  return <h1 className="text-2xl font-bold">{id ? 'Edit Application' : 'Add Application'}</h1>
}
