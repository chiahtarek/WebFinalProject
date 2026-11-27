import { Link, Navigate, useLocation, useNavigate, useSearchParams } from 'react-router-dom'
import { ErrorMessage, Field } from '../components/ui'
import { useAuth } from '../context/AuthContext'
import { useAction } from '../hooks/useAction'

const config = {
  login: { title: 'Welcome back', button: 'Sign in', path: '/auth/login' },
  register: { title: 'Create your account', button: 'Create account', path: '/auth/register' },
  google: { title: 'Finish Google signup', button: 'Finish signup', path: '/auth/google/complete-registration' },
}

export default function AuthPage({ mode }) {
  const { profile, loading, signIn, googleEnabled } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [params] = useSearchParams()
  const action = useAction()
  const signup = mode === 'register'
  const google = mode === 'google'
  const { title, button, path } = config[mode]
  const destination = location.state?.from ?? '/stays'
  if (!loading && profile) return <Navigate to={destination} replace />

  async function submit(event) {
    event.preventDefault()
    const values = Object.fromEntries(new FormData(event.currentTarget))
    await action.run(async () => {
      await signIn(path, values)
      navigate(destination, { replace: true })
    })
  }

  const googleError = params.get('google') === 'unverified'
    ? 'Google could not provide a verified email address.'
    : params.has('google') ? 'Google sign-in could not be completed. Try again.' : ''

  return <section className="auth-panel panel">
    <h1>{title}</h1>
    <ErrorMessage message={action.error || googleError} />
    <form className="form-stack" onSubmit={submit}>
      {signup && <Field label="Name"><input name="name" autoComplete="name" required maxLength={100} /></Field>}
      {!google && <>
        <Field label="Email"><input name="email" type="email" autoComplete="email" required maxLength={254} /></Field>
        <Field label="Password"><input name="password" type="password" required minLength={signup ? 8 : undefined}
          maxLength={72} autoComplete={signup ? 'new-password' : 'current-password'} /></Field>
      </>}
      {(signup || google) && <Field label="Account type">
        <select name="role" defaultValue="" required>
          <option value="" disabled>Choose an account type</option>
          <option value="CUSTOMER">Guest · browse and book stays</option>
          <option value="OWNER">Owner · publish and book stays</option>
        </select>
      </Field>}
      <button className="button primary" disabled={action.pending} type="submit">{button}</button>
    </form>
    {!google && googleEnabled && <a className="button secondary google-button" href="/oauth2/authorization/google">
      Continue with Google
    </a>}
    <p className="auth-switch">{mode === 'login' ? <>
      New here? <Link to="/register" state={location.state}>Create an account</Link>
    </> : <Link to="/login" state={location.state}>Go to sign in</Link>}</p>
  </section>
}
