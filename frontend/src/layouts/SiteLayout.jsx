import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { useAction } from '../hooks/useAction'
import { ErrorMessage } from '../components/ui'

export default function SiteLayout() {
  const { profile, loading, sessionError, logout } = useAuth()
  const navigate = useNavigate()
  const action = useAction()
  return <>
    <a className="skip-link" href="#main">Skip to content</a>
    <header className="site-header">
      <div className="shell site-nav">
        <Link className="wordmark" to="/"><span className="brand-mark" aria-hidden="true">⌂</span>Stayfield</Link>
        <nav aria-label="Main navigation">
          <NavLink to="/" end>Explore</NavLink>
          {profile && <NavLink to="/stays">My stays</NavLink>}
          {profile?.role === 'OWNER' && <NavLink to="/host">Host dashboard</NavLink>}
        </nav>
        <div className="account-nav">
          {profile ? <>
            <NavLink to="/profile">Profile</NavLink>
            <button className="button secondary" disabled={action.pending} onClick={() => action.run(async () => {
              await logout()
              navigate('/')
            })}>Sign out</button>
          </> : !loading && <Link className="button secondary" to="/login">Sign in</Link>}
        </div>
      </div>
    </header>
    <main id="main" className="shell site-main">
      <ErrorMessage message={action.error || sessionError} />
      <Outlet />
    </main>
    <footer className="site-footer"><div className="shell">Stayfield</div></footer>
  </>
}
