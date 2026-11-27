import { NavLink, Outlet } from 'react-router-dom'

export default function DashboardLayout({ host = false }) {
  return <section className="dashboard">
    <header><h1>{host ? 'Host dashboard' : 'Your account'}</h1></header>
    <nav className="tabs" aria-label={host ? 'Host dashboard' : 'Account dashboard'}>
      {host ? <>
        <NavLink to="/host" end>Listings</NavLink>
        <NavLink to="/host/reservations">Incoming reservations</NavLink>
      </> : <>
        <NavLink to="/stays">My stays</NavLink>
        <NavLink to="/profile">Profile & location</NavLink>
      </>}
    </nav>
    <Outlet />
  </section>
}
