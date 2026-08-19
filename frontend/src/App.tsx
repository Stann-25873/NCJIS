import { Route, Routes } from 'react-router-dom';
import { AppLayout, RequireAuth, RequireRole } from '@/components/layout/AppLayout';
import Login from '@/pages/Login';
import Register from '@/pages/Register';
import Dashboard from '@/pages/dashboards/Dashboard';
import ReportsList from '@/pages/Reports/ReportsList';
import ReportForm from '@/pages/Reports/ReportForm';
import ReportDetail from '@/pages/Reports/ReportDetail';
import InvestigationsList from '@/pages/Investigations/InvestigationsList';
import InvestigationDetail from '@/pages/Investigations/InvestigationDetail';
import CasesList from '@/pages/Cases/CasesList';
import CaseDetail from '@/pages/Cases/CaseDetail';
import PrisonersList from '@/pages/Prisoners/PrisonersList';
import PrisonerForm from '@/pages/Prisoners/PrisonerForm';
import PrisonerDetail from '@/pages/Prisoners/PrisonerDetail';
import Notifications from '@/pages/Notifications';
import AuditLogs from '@/pages/AuditLogs';
import UsersList from '@/pages/Users/UsersList';
import Profile from '@/pages/Profile';
import NotFound from '@/pages/NotFound';

/**
 * The route table.
 *
 * `RequireAuth` wraps everything behind the login, and `RequireRole` narrows the
 * sections that belong to particular roles. Both are convenience, not security: the
 * backend enforces the same rules on every call, and a user who types a forbidden
 * URL would be refused there too.
 */
export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />

      <Route element={<RequireAuth />}>
        <Route element={<AppLayout />}>
          <Route index element={<Dashboard />} />

          <Route path="reports">
            <Route index element={<ReportsList />} />
            <Route element={<RequireRole roles={['CITIZEN', 'SUPER_ADMIN']} />}>
              <Route path="new" element={<ReportForm />} />
            </Route>
            <Route path=":id" element={<ReportDetail />} />
          </Route>

          <Route
            path="investigations"
            element={
              <RequireRole
                roles={['SUPER_ADMIN', 'POLICE_OFFICER', 'INVESTIGATOR', 'JUDGE', 'PROSECUTOR']}
              />
            }
          >
            <Route index element={<InvestigationsList />} />
            <Route path=":id" element={<InvestigationDetail />} />
          </Route>

          <Route
            path="cases"
            element={<RequireRole roles={['SUPER_ADMIN', 'JUDGE', 'PROSECUTOR']} />}
          >
            <Route index element={<CasesList />} />
            <Route path=":id" element={<CaseDetail />} />
          </Route>

          <Route
            path="prisoners"
            element={<RequireRole roles={['SUPER_ADMIN', 'PRISON_ADMIN', 'PRISON_OFFICER']} />}
          >
            <Route index element={<PrisonersList />} />
            <Route path="new" element={<PrisonerForm />} />
            <Route path=":id" element={<PrisonerDetail />} />
          </Route>

          <Route path="notifications" element={<Notifications />} />

          <Route element={<RequireRole roles={['SUPER_ADMIN']} />}>
            <Route path="audit-logs" element={<AuditLogs />} />
            <Route path="users" element={<UsersList />} />
          </Route>

          <Route path="profile" element={<Profile />} />
          <Route path="*" element={<NotFound />} />
        </Route>
      </Route>
    </Routes>
  );
}
