import { BrowserRouter, Link, Route, Routes } from 'react-router-dom'
import AuthProvider from './context/AuthProvider'
import SiteLayout from './layouts/SiteLayout'
import DashboardLayout from './layouts/DashboardLayout'
import ProtectedRoute from './routes/ProtectedRoute'
import AuthPage from './pages/AuthPage'
import BrowsePage from './pages/BrowsePage'
import ListingPage from './pages/ListingPage'
import ProfilePage from './pages/ProfilePage'
import HostPage from './pages/HostPage'
import StaysPage from './pages/StaysPage'
import { Empty } from './components/ui'

export default function App() {
  return <BrowserRouter>
    <AuthProvider>
      <Routes>
        <Route element={<SiteLayout />}>
          <Route index element={<BrowsePage />} />
          <Route path="properties/:id" element={<ListingPage />} />
          <Route path="login" element={<AuthPage key="login" mode="login" />} />
          <Route path="register" element={<AuthPage key="register" mode="register" />} />
          <Route path="complete-registration" element={<AuthPage key="google" mode="google" />} />
          <Route element={<ProtectedRoute />}>
            <Route element={<DashboardLayout />}>
              <Route path="profile" element={<ProfilePage />} />
              <Route path="stays" element={<StaysPage />} />
            </Route>
          </Route>
          <Route element={<ProtectedRoute owner />}>
            <Route path="host" element={<DashboardLayout host />}>
              <Route index element={<HostPage />} />
              <Route path="reservations" element={<StaysPage host />} />
            </Route>
          </Route>
          <Route path="*" element={<Empty title="Page not found"><Link to="/">Browse stays</Link></Empty>} />
        </Route>
      </Routes>
    </AuthProvider>
  </BrowserRouter>
}
