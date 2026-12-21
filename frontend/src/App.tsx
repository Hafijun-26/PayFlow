import { useEffect, useMemo, useState, type FormEvent, type ReactNode } from 'react'
import { BrowserRouter, Link, NavLink, Navigate, Outlet, Route, Routes, useLocation, useNavigate, useParams } from 'react-router-dom'
import { Activity, ArrowDownToLine, ArrowLeft, ArrowRight, Banknote, Building2, CalendarDays, Check, ChevronLeft, ChevronRight, CircleAlert, CircleDollarSign, Clock3, Eye, EyeOff, FileText, LayoutDashboard, LoaderCircle, LogOut, Menu, Plus, Search, ShieldCheck, Trash2, UserRound, Users, WalletCards, X } from 'lucide-react'
import { api, ApiException, json, type AdminDashboard, type Department, type Employee, type EmployeeDashboard, type Page, type Payroll, type PayrollSummary } from './api'
import { AuthProvider, RequireAuth, useAuth } from './auth'

const money = (amount: number | string | null | undefined) => new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 2 }).format(Number(amount || 0))
const dateLabel = (value?: string | null) => value ? new Intl.DateTimeFormat('en-IN', { day: '2-digit', month: 'short', year: 'numeric' }).format(new Date(value)) : '—'
const monthLabel = (year: number, month: number) => new Intl.DateTimeFormat('en-IN', { month: 'long', year: 'numeric' }).format(new Date(year, month - 1, 1))
const currentPeriod = () => { const now = new Date(); return { year: now.getFullYear(), month: now.getMonth() + 1 } }

function AppShell() {
  const { user, logout, hasRole } = useAuth()
  const [mobileMenu, setMobileMenu] = useState(false)
  const location = useLocation()
  const manager = hasRole('ADMIN', 'HR')
  const nav = manager ? [
    { to: '/dashboard', label: 'Overview', icon: LayoutDashboard }, { to: '/employees', label: 'Employees', icon: Users },
    { to: '/departments', label: 'Departments', icon: Building2 }, { to: '/payroll', label: 'Payroll', icon: WalletCards },
  ] : [
    { to: '/dashboard', label: 'My overview', icon: LayoutDashboard }, { to: '/profile', label: 'My profile', icon: UserRound },
    { to: '/payroll', label: 'Payslips', icon: WalletCards },
  ]
  const title = nav.find(item => item.to === location.pathname)?.label || (location.pathname.startsWith('/employees/') ? 'Employee details' : location.pathname.startsWith('/payroll/') ? 'Payroll details' : 'PayFlow')
  return <div className="app-shell">
    <aside className={`sidebar ${mobileMenu ? 'sidebar-open' : ''}`}>
      <Link to="/dashboard" className="brand"><span className="brand-mark"><Banknote size={21}/></span><span>payflow<span className="brand-dot">.</span><small>PAYROLL PLATFORM</small></span></Link>
      <div className="workspace-label">WORKSPACE</div>
      <nav className="side-nav">{nav.map(item => <NavLink key={item.to} to={item.to} onClick={() => setMobileMenu(false)} className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}><item.icon size={18}/><span>{item.label}</span>{item.to === '/payroll' && manager && <span className="nav-count"><Activity size={12}/></span>}</NavLink>)}</nav>
      <div className="sidebar-bottom"><div className="secure-note"><ShieldCheck size={17}/><span><b>Secure workspace</b><small>Your data is encrypted</small></span></div><button className="profile-switch" onClick={logout}><span className="avatar">{user?.fullName?.slice(0, 1).toUpperCase() || 'P'}</span><span className="profile-copy"><b>{user?.fullName}</b><small>{user?.roles.join(' · ')}</small></span><LogOut size={16}/></button></div>
    </aside>
    {mobileMenu && <button aria-label="Close navigation" className="mobile-scrim" onClick={() => setMobileMenu(false)} />}
    <main className="main-area"><header className="topbar"><button aria-label="Open navigation" className="icon-button mobile-trigger" onClick={() => setMobileMenu(true)}><Menu size={20}/></button><div><span className="breadcrumb">PAYFLOW /</span><b>{title}</b></div><div className="topbar-right"><span className="topbar-date"><CalendarDays size={15}/>{new Intl.DateTimeFormat('en-IN', { weekday: 'short', day: '2-digit', month: 'short' }).format(new Date())}</span><span className="top-avatar">{user?.fullName?.slice(0, 1).toUpperCase() || 'P'}</span></div></header><div className="page-wrap"><Outlet/></div></main>
  </div>
}

function App() { return <AuthProvider><BrowserRouter><Routes>
  <Route path="/login" element={<LoginPage/>}/><Route path="/register" element={<RegisterPage/>}/>
  <Route element={<RequireAuth><AppShell/></RequireAuth>}>
    <Route index element={<Navigate to="/dashboard" replace/>}/>
    <Route path="dashboard" element={<DashboardPage/>}/>
    <Route path="employees" element={<RequireAuth roles={['ADMIN', 'HR']}><EmployeeListPage/></RequireAuth>}/>
    <Route path="employees/new" element={<RequireAuth roles={['ADMIN', 'HR']}><EmployeeFormPage/></RequireAuth>}/>
    <Route path="employees/:id/edit" element={<RequireAuth roles={['ADMIN', 'HR']}><EmployeeFormPage/></RequireAuth>}/>
    <Route path="employees/:id" element={<RequireAuth roles={['ADMIN', 'HR']}><EmployeeDetailPage/></RequireAuth>}/>
    <Route path="departments" element={<RequireAuth roles={['ADMIN', 'HR']}><DepartmentPage/></RequireAuth>}/>
    <Route path="payroll" element={<PayrollHistoryPage/>}/>
    <Route path="payroll/new" element={<RequireAuth roles={['ADMIN', 'HR']}><PayrollGenerationPage/></RequireAuth>}/>
    <Route path="payroll/:id" element={<PayrollDetailPage/>}/>
    <Route path="profile" element={<EmployeeProfilePage/>}/>
  </Route>
  <Route path="*" element={<Navigate to="/dashboard" replace/>}/>
</Routes></BrowserRouter></AuthProvider> }


function LoginPage() {
  const { login, isAuthenticated } = useAuth()
  const navigate = useNavigate()

  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  if (isAuthenticated) return <Navigate to="/dashboard" replace/>

  async function submit(e: FormEvent) {
    e.preventDefault()
    setError('')
    setBusy(true)

    try {
      await login(email.trim(), password)
      navigate('/dashboard', { replace: true })
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to sign in. Check your details and try again.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <AuthFrame eyebrow="PAYROLL, SIMPLIFIED" title="Welcome back" subtitle="Sign in to your PayFlow workspace.">
      <form onSubmit={submit} className="form-stack">
        <Field label="Work email">
          <input
            type="email"
            autoComplete="username"
            required
            value={email}
            onChange={e => setEmail(e.target.value)}
            placeholder="you@company.com"
          />
        </Field>

        <Field label="Password">
          <div className="password-input-wrap">
            <input
              type={showPassword ? 'text' : 'password'}
              autoComplete="current-password"
              required
              value={password}
              onChange={e => setPassword(e.target.value)}
              placeholder="Enter your password"
            />
            <button
              type="button"
              className="password-toggle"
              onClick={() => setShowPassword(!showPassword)}
              aria-label={showPassword ? 'Hide password' : 'Show password'}
            >
              {showPassword ? <EyeOff size={18}/> : <Eye size={18}/>}
            </button>
          </div>
        </Field>

        <Notice error={error}/>

        <button className="button button-primary button-full" disabled={busy}>
          {busy ? <><LoaderCircle className="spin" size={17}/> Signing in…</> : <>Sign in <ArrowRight size={17}/></>}
        </button>
      </form>

      <p className="auth-foot">
        New to PayFlow? <Link to="/register">Create an employee account</Link>
      </p>
    </AuthFrame>
  )
}

function RegisterPage() {
  const { register, login, isAuthenticated } = useAuth()
  const navigate = useNavigate()

  const [fullName, setFullName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [confirm, setConfirm] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [showConfirm, setShowConfirm] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  if (isAuthenticated) return <Navigate to="/dashboard" replace/>

  async function submit(e: FormEvent) {
    e.preventDefault()
    setError('')

    if (password.length < 12) {
      setError('Password must contain at least 12 characters.')
      return
    }

    if (password !== confirm) {
      setError('Passwords do not match.')
      return
    }

    setBusy(true)

    try {
      await register(fullName.trim(), email.trim(), password)
      await login(email.trim(), password)
      navigate('/dashboard', { replace: true })
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to create your account.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <AuthFrame
      eyebrow="JOIN PAYFLOW"
      title="Create your account"
      subtitle="Register your employee portal account."
    >
      <form onSubmit={submit} className="form-stack">
        <Field label="Full name">
          <input
            required
            maxLength={120}
            value={fullName}
            onChange={e => setFullName(e.target.value)}
            placeholder="Your name"
          />
        </Field>

        <Field label="Work email">
          <input
            required
            type="email"
            maxLength={254}
            value={email}
            onChange={e => setEmail(e.target.value)}
            placeholder="you@company.com"
          />
        </Field>

        <Field label="Password" hint="At least 12 characters">
          <div className="password-input-wrap">
            <input
              required
              type={showPassword ? 'text' : 'password'}
              minLength={12}
              maxLength={72}
              value={password}
              onChange={e => setPassword(e.target.value)}
              placeholder="Create a strong password"
            />
            <button
              type="button"
              className="password-toggle"
              onClick={() => setShowPassword(!showPassword)}
              aria-label={showPassword ? 'Hide password' : 'Show password'}
            >
              {showPassword ? <EyeOff size={18}/> : <Eye size={18}/>}
            </button>
          </div>
        </Field>

        <Field label="Confirm password">
          <div className="password-input-wrap">
            <input
              required
              type={showConfirm ? 'text' : 'password'}
              value={confirm}
              onChange={e => setConfirm(e.target.value)}
              placeholder="Enter it again"
            />
            <button
              type="button"
              className="password-toggle"
              onClick={() => setShowConfirm(!showConfirm)}
              aria-label={showConfirm ? 'Hide password' : 'Show password'}
            >
              {showConfirm ? <EyeOff size={18}/> : <Eye size={18}/>}
            </button>
          </div>
        </Field>

        <Notice error={error}/>

        <button className="button button-primary button-full" disabled={busy}>
          {busy
            ? <><LoaderCircle className="spin" size={17}/> Creating account…</>
            : <>Create account <ArrowRight size={17}/></>
          }
        </button>
      </form>

      <p className="auth-foot">
        Already registered? <Link to="/login">Sign in</Link>
      </p>
    </AuthFrame>
  )
}

function AuthFrame({ eyebrow, title, subtitle, children }: { eyebrow: string; title: string; subtitle: string; children: ReactNode }) { return <div className="auth-screen"><div className="auth-visual"><div className="auth-visual-top"><Link to="/login" className="brand brand-light"><span className="brand-mark"><Banknote size={21}/></span><span>payflow<span className="brand-dot">.</span></span></Link><span className="auth-version">EMPLOYEE PAYROLL PLATFORM</span></div><div className="auth-promo"><div className="promo-chip"><CircleDollarSign size={15}/> SIMPLE. SECURE. ON TIME.</div><h2>Payroll that<br/><span>works for everyone.</span></h2><p>One clear place for your people, payroll, and the details that keep business moving.</p><div className="promo-graphic"><div className="promo-card"><span>PAYFLOW WORKSPACE</span><b>People. Payroll. Together.</b><small><span/> One clear place for your team</small></div><div className="promo-float"><Check size={15}/> PayFlow for your team</div></div></div><div className="auth-visual-bottom"><span>Built for people-first teams</span><span>© PayFlow</span></div></div><section className="auth-panel"><div className="auth-form-wrap"><div className="auth-eyebrow">{eyebrow}</div><h1>{title}</h1><p className="auth-subtitle">{subtitle}</p>{children}<div className="auth-legal">By continuing, you agree to your organization's security policies.</div></div></section></div> }

function DashboardPage() { const { hasRole } = useAuth(); return hasRole('ADMIN', 'HR') ? <AdminDashboardPage/> : <EmployeeDashboardPage/> }

function AdminDashboardPage() {
  const { token } = useAuth(); const initial = currentPeriod(); const [period, setPeriod] = useState(initial); const [data, setData] = useState<AdminDashboard | null>(null); const [state, setState] = useState<'loading' | 'ready' | 'error'>('loading'); const [error, setError] = useState('')
  useEffect(() => { let cancelled = false; setState('loading'); api<AdminDashboard>(`/api/dashboard/admin?year=${period.year}&month=${period.month}`, {}, token).then(value => { if (!cancelled) { setData(value); setState('ready') } }).catch(err => { if (!cancelled) { setError(errorText(err)); setState('error') } }); return () => { cancelled = true } }, [period, token])
  return <><PageHeading eyebrow="OVERVIEW" title="Good to see you" subtitle="Here's what's happening across your people and payroll."><div className="period-picker"><CalendarDays size={16}/><input aria-label="Payroll period" type="month" min="2000-01" max="2100-12" value={`${period.year}-${String(period.month).padStart(2, '0')}`} onChange={e => { const [year, month] = e.target.value.split('-').map(Number); if (year >= 2000 && year <= 2100 && month) setPeriod({ year, month }) }}/></div></PageHeading>
    {state === 'error' && <Notice error={error} action={<button className="button button-secondary button-small" onClick={() => setPeriod({ ...period })}>Retry</button>}/>} {state === 'loading' && <Loading label="Loading dashboard from PayFlow…"/>}
    {state === 'ready' && data && <>
      <div className="metrics-grid"><Metric icon={<Users/>} label="Total employees" value={data.totalEmployees} foot={`${data.activeEmployees} active`} tone="blue"/><Metric icon={<UserRound/>} label="Active employees" value={data.activeEmployees} foot={`${data.inactiveEmployees} inactive`} tone="green"/><Metric icon={<Building2/>} label="Departments" value={data.totalDepartments} foot="Across your organization" tone="violet"/><Metric icon={<CircleDollarSign/>} label="Payroll expenditure" value={money(data.payrollExpenditure)} foot={monthLabel(data.year, data.month)} tone="amber"/><Metric icon={<Clock3/>} label="Generated" value={data.generatedPayrollRecords} foot="Records this period" tone="blue"/><Metric icon={<Check/>} label="Paid" value={data.paidPayrollRecords} foot="Records this period" tone="green"/></div>
      <div className="dashboard-grid"><section className="panel chart-panel"><div className="panel-heading"><div><h2>Payroll expenditure</h2><p>Net payroll for the six months ending {monthLabel(data.year, data.month)}</p></div><span className="panel-icon"><Activity size={17}/></span></div><div className="chart-area"><div className="chart-y-labels"><span>100%</span><span>75%</span><span>50%</span><span>25%</span><span>0</span></div><div className="bars-wrap">{data.monthlyExpenditure.map((item, index) => { const max = Math.max(...data.monthlyExpenditure.map(i => Number(i.expenditure)), 1); const height = Math.max(item.expenditure ? Number(item.expenditure) / max * 100 : 0, item.expenditure ? 5 : 2); return <div className="bar-group" key={`${item.year}-${item.month}`}><div className="bar-track"><div className={`bar ${index === data.monthlyExpenditure.length - 1 ? 'bar-current' : ''}`} style={{ height: `${height}%` }} title={money(item.expenditure)}/></div><span>{new Intl.DateTimeFormat('en-IN', { month: 'short' }).format(new Date(item.year, item.month - 1, 1))}</span></div> })}</div></div><div className="chart-legend"><span><i/> Monthly net expenditure</span><b>{money(data.monthlyExpenditure.reduce((sum, item) => sum + Number(item.expenditure), 0))} <small>six-month total</small></b></div></section>
      <section className="panel activity-panel"><div className="panel-heading"><div><h2>Recent payroll activity</h2><p>Latest records across the organization</p></div><Link className="text-link" to="/payroll">View all <ArrowRight size={15}/></Link></div>{data.recentPayrollActivity.length ? <div className="activity-list">{data.recentPayrollActivity.slice(0, 6).map(item => <Link to={`/payroll/${item.payrollId}`} className="activity-item" key={item.payrollId}><span className="activity-avatar">{item.employeeName.slice(0, 1)}</span><span className="activity-main"><b>{item.employeeName}</b><small>{item.employeeCode} · {monthLabel(item.year, item.month)}</small></span><span className="activity-value"><b>{money(item.netSalary)}</b><StatusBadge status={item.status}/></span></Link>)}</div> : <Empty icon={<WalletCards/>} title="No payroll activity yet" body="Payroll records will appear here once generated."/>}</section></div>
      <section className="panel table-panel"><div className="panel-heading"><div><h2>Recent payroll records</h2><p>Review the latest payroll runs and their status.</p></div><Link className="text-link" to="/payroll">All payroll <ArrowRight size={15}/></Link></div><PayrollActivityTable rows={data.recentPayrollActivity.slice(0, 5)}/></section>
    </>}
  </>
}

function EmployeeDashboardPage() {
  const { token } = useAuth(); const [data, setData] = useState<EmployeeDashboard | null>(null); const [state, setState] = useState<'loading' | 'ready' | 'error'>('loading'); const [error, setError] = useState('')
  useEffect(() => { let cancelled = false; api<EmployeeDashboard>('/api/dashboard/employee', {}, token).then(value => { if (!cancelled) { setData(value); setState('ready') } }).catch(err => { if (!cancelled) { setError(errorText(err)); setState('error') } }); return () => { cancelled = true } }, [token])
  return <><PageHeading eyebrow="MY OVERVIEW" title={data?.employeeProfile ? `Hello, ${data.employeeProfile.firstName}` : 'Your payroll overview'} subtitle="Your profile and latest payroll information, all in one place."/><Notice error={state === 'error' ? error : ''}/>{state === 'loading' && <Loading label="Loading your information…"/>}{state === 'ready' && data && <>
    {!data.employeeProfile && <div className="notice notice-info"><CircleAlert size={18}/><span>Your account is not linked to an employee profile yet. Contact your HR team to connect it.</span></div>}
    <div className="employee-hero"><div className="employee-hero-info"><span className="hero-avatar">{data.employeeProfile?.firstName?.slice(0, 1) || 'P'}</span><div><span className="eyebrow">EMPLOYEE PROFILE</span><h2>{data.employeeProfile ? `${data.employeeProfile.firstName} ${data.employeeProfile.lastName}` : 'Profile pending'}</h2><p>{data.employeeProfile?.employeeCode || 'Employee code not assigned'} {data.employeeProfile?.departmentName ? `· ${data.employeeProfile.departmentName}` : ''}</p></div></div><Link to="/profile" className="button button-light">View profile <ArrowRight size={16}/></Link></div>
    <div className="metrics-grid employee-metrics"><Metric icon={<CircleDollarSign/>} label="Latest net salary" value={money(data.latestNetSalary)} foot={data.latestPayroll ? monthLabel(data.latestPayroll.year, data.latestPayroll.month) : 'No payroll generated'} tone="green"/><Metric icon={<Clock3/>} label="Latest payroll" value={data.latestPayroll ? monthLabel(data.latestPayroll.year, data.latestPayroll.month) : '—'} foot={data.latestPayroll ? `Generated ${dateLabel(data.latestPayroll.generatedAt)}` : 'Your payslip will appear here'} tone="blue"/><Metric icon={<WalletCards/>} label="Recent payslips" value={data.recentPayrollHistory.length} foot="Records returned in this summary" tone="violet"/></div>
    <section className="panel table-panel"><div className="panel-heading"><div><h2>Recent payslips</h2><p>Your latest payroll records and salary details.</p></div><Link className="text-link" to="/payroll">View history <ArrowRight size={15}/></Link></div><PayrollSummaryTable rows={data.recentPayrollHistory}/></section>
  </>}</>
}

function EmployeeListPage() {
  const { token } = useAuth(); const [query, setQuery] = useState(''); const [search, setSearch] = useState(''); const [departmentId, setDepartmentId] = useState(''); const [departments, setDepartments] = useState<Department[]>([]); const [page, setPage] = useState(0); const [data, setData] = useState<Page<Employee> | null>(null); const [state, setState] = useState<'loading' | 'ready' | 'error'>('loading'); const [error, setError] = useState('')
  useEffect(() => { api<Page<Department>>('/api/departments?page=0&size=100&sort=name,asc', {}, token).then(result => setDepartments(result.content)).catch(err => setError(errorText(err))) }, [token])
  useEffect(() => { let cancelled = false; const params = new URLSearchParams({ page: String(page), size: '10', sort: 'lastName,asc' }); if (search) params.set('q', search); if (departmentId) params.set('departmentId', departmentId); setState('loading'); api<Page<Employee>>(`/api/employees?${params}`, {}, token).then(result => { if (!cancelled) { setData(result); setState('ready') } }).catch(err => { if (!cancelled) { setError(errorText(err)); setState('error') } }); return () => { cancelled = true } }, [page, search, departmentId, token])
  const remove = async (employee: Employee) => { if (!window.confirm(`Delete ${employee.firstName} ${employee.lastName}? This cannot be undone.`)) return; try { await api<void>(`/api/employees/${employee.id}`, { method: 'DELETE' }, token); setData(value => value ? { ...value, content: value.content.filter(item => item.id !== employee.id), totalElements: value.totalElements - 1 } : value) } catch (err) { setError(errorText(err)) } }
  return <><PageHeading eyebrow="PEOPLE" title="Employees" subtitle="Manage employee records, departments, and payroll profiles."><Link to="/employees/new" className="button button-primary"><Plus size={17}/> Add employee</Link></PageHeading><div className="panel filter-panel"><form className="filter-controls" onSubmit={e => { e.preventDefault(); setSearch(query.trim()); setPage(0) }}><label className="search-field"><Search size={17}/><input value={query} onChange={e => setQuery(e.target.value)} placeholder="Search name, code or email"/><button type="submit" aria-label="Search employees"><ArrowRight size={16}/></button></label><select aria-label="Department filter" value={departmentId} onChange={e => { setDepartmentId(e.target.value); setPage(0) }}><option value="">All departments</option>{departments.map(dept => <option key={dept.id} value={dept.id}>{dept.name}</option>)}</select><span className="result-count">{data?.totalElements ?? '—'} employees</span></form></div>{state === 'error' && <Notice error={error}/ >}{state === 'loading' && <Loading label="Loading employees…"/>}{state === 'ready' && data && <section className="panel table-panel"><EmployeeTable rows={data.content} departments={departments} onDelete={remove}/><Pagination data={data} page={page} setPage={setPage}/></section>}</>
}

function EmployeeTable({ rows, departments, onDelete }: { rows: Employee[]; departments: Department[]; onDelete: (employee: Employee) => void }) { return rows.length ? <div className="table-scroll"><table><thead><tr><th>EMPLOYEE</th><th>DEPARTMENT</th><th>STATUS</th><th>BASE SALARY</th><th>HIRE DATE</th><th/></tr></thead><tbody>{rows.map(row => <tr key={row.id}><td><Link className="person-cell" to={`/employees/${row.id}`}><span className="table-avatar">{row.firstName.slice(0, 1)}{row.lastName.slice(0, 1)}</span><span><b>{row.firstName} {row.lastName}</b><small>{row.employeeCode} · {row.email}</small></span></Link></td><td><span>{departments.find(item => item.id === row.departmentId)?.name || `Department #${row.departmentId}`}</span></td><td><StatusBadge status={row.status}/></td><td className="numeric">{money(row.baseSalary)}</td><td>{dateLabel(row.hireDate)}</td><td><div className="row-actions"><Link to={`/employees/${row.id}`} className="icon-button" title="View employee"><EyeIcon/></Link><Link to={`/employees/${row.id}/edit`} className="icon-button" title="Edit employee">✎</Link><button className="icon-button danger-hover" title="Delete employee" onClick={() => onDelete(row)}><Trash2 size={16}/></button></div></td></tr>)}</tbody></table></div> : <Empty icon={<Users/>} title="No employees found" body="Try another search or add an employee to get started."/> }
function EyeIcon() { return <FileText size={16}/> }

function EmployeeDetailPage() {
  const { id = '' } = useParams(); const { token } = useAuth(); const [data, setData] = useState<Employee | null>(null); const [error, setError] = useState('')
  useEffect(() => { api<Employee>(`/api/employees/${id}`, {}, token).then(setData).catch(err => setError(errorText(err))) }, [id, token])
  if (error) return <><BackLink to="/employees"/><Notice error={error}/></>; if (!data) return <Loading label="Loading employee…"/>
  return <><BackLink to="/employees"/><PageHeading eyebrow={data.employeeCode} title={`${data.firstName} ${data.lastName}`} subtitle="Employee record and compensation profile."><Link className="button button-primary" to={`/employees/${id}/edit`}>Edit employee</Link></PageHeading><div className="profile-grid"><section className="panel profile-card"><div className="profile-card-head"><span className="hero-avatar">{data.firstName.slice(0, 1)}{data.lastName.slice(0, 1)}</span><div><StatusBadge status={data.status}/><h2>{data.firstName} {data.lastName}</h2><p>{data.email}</p></div></div><div className="detail-list"><Info label="Employee code" value={data.employeeCode}/><Info label="Email address" value={data.email}/><Info label="Phone" value={data.phone || 'Not provided'}/><Info label="Department ID" value={`#${data.departmentId}`}/><Info label="Hire date" value={dateLabel(data.hireDate)}/><Info label="Linked account ID" value={data.userId ?? 'Not linked'}/></div></section><section className="panel compensation-card"><span className="panel-icon tone-green"><CircleDollarSign size={19}/></span><span className="eyebrow">CURRENT BASE SALARY</span><strong>{money(data.baseSalary)}</strong><p>Monthly base compensation</p><div className="comp-note"><ShieldCheck size={16}/> Salary data is visible to authorized HR and admin users.</div></section></div></>
}

function EmployeeFormPage() {
  const { id } = useParams(); const editing = Boolean(id); const { token } = useAuth(); const navigate = useNavigate(); const [departments, setDepartments] = useState<Department[]>([]); const [error, setError] = useState(''); const [busy, setBusy] = useState(false); const [values, setValues] = useState({ employeeCode: '', firstName: '', lastName: '', email: '', phone: '', hireDate: new Date().toISOString().slice(0, 10), status: 'ACTIVE', baseSalary: '', departmentId: '', userId: '' })
  useEffect(() => { api<Page<Department>>('/api/departments?page=0&size=100&sort=name,asc', {}, token).then(result => setDepartments(result.content)).catch(err => setError(errorText(err))) }, [token])
  useEffect(() => { if (id) api<Employee>(`/api/employees/${id}`, {}, token).then(item => setValues({ employeeCode: item.employeeCode, firstName: item.firstName, lastName: item.lastName, email: item.email, phone: item.phone || '', hireDate: item.hireDate, status: item.status, baseSalary: String(item.baseSalary), departmentId: String(item.departmentId), userId: item.userId ? String(item.userId) : '' })).catch(err => setError(errorText(err))) }, [id, token])
  async function submit(e: FormEvent) { e.preventDefault(); setError(''); if (Number(values.baseSalary) < 0) { setError('Base salary cannot be negative.'); return } setBusy(true); const body = { ...values, baseSalary: values.baseSalary, departmentId: Number(values.departmentId), userId: values.userId ? Number(values.userId) : null, phone: values.phone || null }; try { await api<Employee>(editing ? `/api/employees/${id}` : '/api/employees', json(editing ? 'PUT' : 'POST', body), token); navigate('/employees') } catch (err) { setError(errorText(err)) } finally { setBusy(false) } }
  return <><BackLink to={editing ? `/employees/${id}` : '/employees'}/><PageHeading eyebrow="PEOPLE" title={editing ? 'Edit employee' : 'Add employee'} subtitle="Keep employee and compensation information up to date."/><form className="panel form-panel" onSubmit={submit}><div className="form-section-title"><span>01</span><div><h2>Personal details</h2><p>Employee identity and contact information.</p></div></div><div className="form-grid"><Field label="Employee code"><input required maxLength={30} value={values.employeeCode} onChange={e => setValues({ ...values, employeeCode: e.target.value })} placeholder="e.g. EMP-1042"/></Field><Field label="First name"><input required maxLength={80} value={values.firstName} onChange={e => setValues({ ...values, firstName: e.target.value })}/></Field><Field label="Last name"><input required maxLength={80} value={values.lastName} onChange={e => setValues({ ...values, lastName: e.target.value })}/></Field><Field label="Work email"><input required type="email" maxLength={254} value={values.email} onChange={e => setValues({ ...values, email: e.target.value })}/></Field><Field label="Phone number"><input type="tel" value={values.phone} onChange={e => setValues({ ...values, phone: e.target.value })} placeholder="+91 98765 43210"/></Field><Field label="Hire date"><input required type="date" max={new Date().toISOString().slice(0, 10)} value={values.hireDate} onChange={e => setValues({ ...values, hireDate: e.target.value })}/></Field></div><div className="form-section-title form-section-spaced"><span>02</span><div><h2>Employment details</h2><p>Department assignment and monthly salary information.</p></div></div><div className="form-grid"><Field label="Department"><select required value={values.departmentId} onChange={e => setValues({ ...values, departmentId: e.target.value })}><option value="">Choose a department</option>{departments.map(dept => <option value={dept.id} key={dept.id}>{dept.name}</option>)}</select></Field><Field label="Employment status"><select value={values.status} onChange={e => setValues({ ...values, status: e.target.value })}><option>ACTIVE</option><option>INACTIVE</option><option>TERMINATED</option></select></Field><Field label="Monthly base salary"><input required type="number" min="0" step="0.01" value={values.baseSalary} onChange={e => setValues({ ...values, baseSalary: e.target.value })} placeholder="0.00"/></Field><Field label="Linked user ID" hint="Optional · link an employee portal account"><input type="number" min="1" value={values.userId} onChange={e => setValues({ ...values, userId: e.target.value })} placeholder="Account ID"/></Field></div><Notice error={error}/><div className="form-actions"><Link className="button button-secondary" to={editing ? `/employees/${id}` : '/employees'}>Cancel</Link><button className="button button-primary" disabled={busy}>{busy ? <LoaderCircle className="spin" size={17}/> : null}{editing ? 'Save changes' : 'Create employee'}</button></div></form></>
}

function DepartmentPage() {
  const { token } = useAuth(); const [data, setData] = useState<Page<Department> | null>(null); const [page, setPage] = useState(0); const [busy, setBusy] = useState(false); const [error, setError] = useState(''); const [editing, setEditing] = useState<Department | null | 'new'>(null); const [values, setValues] = useState({ code: '', name: '', description: '', active: true })
  const load = () => { setBusy(true); api<Page<Department>>(`/api/departments?page=${page}&size=10&sort=name,asc`, {}, token).then(setData).catch(err => setError(errorText(err))).finally(() => setBusy(false)) }
  useEffect(load, [page, token])
  const openForm = (item: Department | null | 'new') => { setEditing(item); setError(''); setValues(item && item !== 'new' ? { code: item.code, name: item.name, description: item.description || '', active: item.active } : { code: '', name: '', description: '', active: true }) }
  async function save(e: FormEvent) { e.preventDefault(); setError(''); try { await api(editing === 'new' ? '/api/departments' : `/api/departments/${(editing as Department).id}`, json(editing === 'new' ? 'POST' : 'PUT', values), token); setEditing(null); load() } catch (err) { setError(errorText(err)) } }
  async function remove(item: Department) { if (!window.confirm(`Delete ${item.name}? Departments with employees cannot be deleted.`)) return; try { await api<void>(`/api/departments/${item.id}`, { method: 'DELETE' }, token); load() } catch (err) { setError(errorText(err)) } }
  return <><PageHeading eyebrow="ORGANIZATION" title="Departments" subtitle="Organize teams and assign employees to the right department."><button className="button button-primary" onClick={() => openForm('new')}><Plus size={17}/> Add department</button></PageHeading><Notice error={error}/>{busy && !data ? <Loading label="Loading departments…"/> : <section className="panel table-panel"><div className="table-scroll"><table><thead><tr><th>DEPARTMENT</th><th>CODE</th><th>DESCRIPTION</th><th>STATUS</th><th/></tr></thead><tbody>{data?.content.map(item => <tr key={item.id}><td><span className="person-cell"><span className="dept-avatar"><Building2 size={17}/></span><span><b>{item.name}</b><small>Department #{item.id}</small></span></span></td><td><span className="id-pill">{item.code}</span></td><td>{item.description || '—'}</td><td><StatusBadge status={item.active ? 'ACTIVE' : 'INACTIVE'}/></td><td><div className="row-actions"><button className="icon-button" title="Edit department" onClick={() => openForm(item)}>✎</button><button className="icon-button danger-hover" title="Delete department" onClick={() => remove(item)}><Trash2 size={16}/></button></div></td></tr>)}</tbody></table></div>{!data?.content.length && <Empty icon={<Building2/>} title="No departments yet" body="Create your first department to organize your team."/>}<Pagination data={data} page={page} setPage={setPage}/></section>}
    {editing !== null && <div className="modal-backdrop" onMouseDown={e => { if (e.target === e.currentTarget) setEditing(null) }}><div className="modal"><div className="modal-head"><div><span className="eyebrow">ORGANIZATION</span><h2>{editing === 'new' ? 'Add department' : 'Edit department'}</h2></div><button className="icon-button" onClick={() => setEditing(null)} aria-label="Close"><X/></button></div><form onSubmit={save} className="form-stack"><Field label="Department code"><input required maxLength={20} value={values.code} onChange={e => setValues({ ...values, code: e.target.value })} placeholder="e.g. ENG"/></Field><Field label="Department name"><input required maxLength={100} value={values.name} onChange={e => setValues({ ...values, name: e.target.value })}/></Field><Field label="Description"><textarea maxLength={500} rows={3} value={values.description} onChange={e => setValues({ ...values, description: e.target.value })}/></Field><label className="check-row"><input type="checkbox" checked={values.active} onChange={e => setValues({ ...values, active: e.target.checked })}/> Department is active</label><Notice error={error}/><div className="form-actions"><button type="button" className="button button-secondary" onClick={() => setEditing(null)}>Cancel</button><button className="button button-primary">Save department</button></div></form></div></div>}
  </>
}

function PayrollGenerationPage() {
  const { token } = useAuth(); const navigate = useNavigate(); const period = currentPeriod(); const [employees, setEmployees] = useState<Employee[]>([]); const [employeeSearch, setEmployeeSearch] = useState(''); const [values, setValues] = useState({ employeeId: '', year: String(period.year), month: String(period.month), allowances: [{ name: '', amount: '' }], deductions: [{ name: '', amount: '' }] }); const [error, setError] = useState(''); const [busy, setBusy] = useState(false)
  useEffect(() => { const params = new URLSearchParams({ page: '0', size: '100', sort: 'lastName,asc' }); if (employeeSearch.trim()) params.set('q', employeeSearch.trim()); api<Page<Employee>>(`/api/employees?${params}`, {}, token).then(data => setEmployees(data.content)).catch(err => setError(errorText(err))) }, [token, employeeSearch])
  const changeComponent = (type: 'allowances' | 'deductions', index: number, key: 'name' | 'amount', value: string) => setValues(current => ({ ...current, [type]: current[type].map((item, i) => i === index ? { ...item, [key]: value } : item) }))
  const addComponent = (type: 'allowances' | 'deductions') => setValues(current => current[type].length >= 20 ? current : ({ ...current, [type]: [...current[type], { name: '', amount: '' }] }))
  const dropComponent = (type: 'allowances' | 'deductions', index: number) => setValues(current => ({ ...current, [type]: current[type].filter((_, i) => i !== index) }))
  async function submit(e: FormEvent) { e.preventDefault(); setError(''); const toParts = (parts: typeof values.allowances) => parts.filter(item => item.name.trim() || item.amount).map(item => ({ name: item.name.trim(), amount: item.amount })); const allowances = toParts(values.allowances); const deductions = toParts(values.deductions); if ([...allowances, ...deductions].some(item => !item.name || !item.amount.trim() || !Number.isFinite(Number(item.amount)) || Number(item.amount) < 0)) { setError('Enter a name and a non-negative amount for each salary component.'); return } setBusy(true); try { const result = await api<Payroll>('/api/payroll/generate', json('POST', { employeeId: Number(values.employeeId), year: Number(values.year), month: Number(values.month), allowances, deductions }), token); navigate(`/payroll/${result.id}`) } catch (err) { setError(errorText(err)) } finally { setBusy(false) } }
  return <><BackLink to="/payroll"/><PageHeading eyebrow="PAYROLL" title="Generate payroll" subtitle="Create a monthly payroll record with a clear salary breakdown."/><form onSubmit={submit} className="panel form-panel"><div className="form-section-title"><span>01</span><div><h2>Payroll period</h2><p>Select an employee and the period for this payroll run.</p></div></div><div className="form-grid"><Field label="Search employees"><input type="search" value={employeeSearch} onChange={e => setEmployeeSearch(e.target.value)} placeholder="Name, email, or employee code"/></Field><Field label="Employee"><select required value={values.employeeId} onChange={e => setValues({ ...values, employeeId: e.target.value })}><option value="">Choose an employee</option>{employees.map(employee => <option key={employee.id} value={employee.id}>{employee.employeeCode} · {employee.firstName} {employee.lastName}</option>)}</select><small>{employees.length} matching employees (search to find more)</small></Field><Field label="Year"><input required type="number" min="2000" max="2100" value={values.year} onChange={e => setValues({ ...values, year: e.target.value })}/></Field><Field label="Month"><select required value={values.month} onChange={e => setValues({ ...values, month: e.target.value })}>{Array.from({ length: 12 }, (_, i) => i + 1).map(month => <option value={month} key={month}>{monthLabel(Number(values.year), month)}</option>)}</select></Field></div><div className="form-section-title form-section-spaced"><span>02</span><div><h2>Salary components</h2><p>Basic salary comes from the employee record. Add any allowances or deductions for this period.</p></div></div><div className="component-columns"><ComponentEditor title="Allowances" items={values.allowances} type="allowances" change={changeComponent} add={addComponent} remove={dropComponent}/><ComponentEditor title="Deductions" items={values.deductions} type="deductions" change={changeComponent} add={addComponent} remove={dropComponent}/></div><Notice error={error}/><div className="form-actions"><Link className="button button-secondary" to="/payroll">Cancel</Link><button className="button button-primary" disabled={busy || employees.length === 0}>{busy ? <LoaderCircle className="spin" size={17}/> : <Plus size={17}/>} Generate payroll</button></div></form></>
}

function ComponentEditor({ title, items, type, change, add, remove }: { title: string; items: { name: string; amount: string }[]; type: 'allowances' | 'deductions'; change: (type: 'allowances' | 'deductions', index: number, key: 'name' | 'amount', value: string) => void; add: (type: 'allowances' | 'deductions') => void; remove: (type: 'allowances' | 'deductions', index: number) => void }) { return <div className="component-editor"><div className="component-title"><div><h3>{title}</h3><span>{items.length} line{items.length === 1 ? '' : 's'}</span></div><button type="button" className="button button-secondary button-small" onClick={() => add(type)} disabled={items.length >= 20}><Plus size={15}/> Add line</button></div>{items.map((item, index) => <div className="component-row" key={index}><input aria-label={`${title} name ${index + 1}`} maxLength={80} value={item.name} onChange={e => change(type, index, 'name', e.target.value)} placeholder={type === 'allowances' ? 'Housing allowance' : 'Income tax'}/><input aria-label={`${title} amount ${index + 1}`} type="number" min="0" step="0.01" value={item.amount} onChange={e => change(type, index, 'amount', e.target.value)} placeholder="0.00"/><button type="button" aria-label={`Remove ${title.toLowerCase()} line`} className="icon-button danger-hover" onClick={() => remove(type, index)}><X size={16}/></button></div>)}</div> }

function PayrollHistoryPage() {
  const { token, hasRole } = useAuth(); const manager = hasRole('ADMIN', 'HR'); const [data, setData] = useState<Page<Payroll> | null>(null); const [page, setPage] = useState(0); const [year, setYear] = useState(''); const [month, setMonth] = useState(''); const [statusFilter, setStatusFilter] = useState('ALL'); const [state, setState] = useState<'loading' | 'ready' | 'error'>('loading'); const [error, setError] = useState('')
  useEffect(() => { let cancelled = false; const params = new URLSearchParams({ page: String(page), size: '10', sort: 'generatedAt,desc' }); if (year) params.set('year', year); if (month) params.set('month', month); const path = manager ? `/api/payroll?${params}` : `/api/payroll/my?${params}`; setState('loading'); api<Page<Payroll>>(path, {}, token).then(value => { if (!cancelled) { setData(value); setState('ready') } }).catch(err => { if (!cancelled) { setError(errorText(err)); setState('error') } }); return () => { cancelled = true } }, [page, year, month, manager, token])
  const rows = useMemo(() => data?.content.filter(item => statusFilter === 'ALL' || item.status === statusFilter) || [], [data, statusFilter])
  return <><PageHeading eyebrow="PAYROLL" title={manager ? 'Payroll history' : 'My payslips'} subtitle={manager ? 'Review payroll records, salary breakdowns, and payment status.' : 'Access your personal payroll history and payslips.'}>{manager && <Link to="/payroll/new" className="button button-primary"><Plus size={17}/> Generate payroll</Link>}</PageHeading><div className="panel filter-panel"><div className="filter-controls"><Field label="Year"><input type="number" min="2000" max="2100" placeholder="All years" value={year} onChange={e => { setYear(e.target.value); setPage(0) }}/></Field><Field label="Month"><select value={month} onChange={e => { setMonth(e.target.value); setPage(0) }}><option value="">All months</option>{Array.from({ length: 12 }, (_, i) => i + 1).map(value => <option value={value} key={value}>{new Intl.DateTimeFormat('en-IN', { month: 'long' }).format(new Date(2025, value - 1, 1))}</option>)}</select></Field><Field label="Status (this page)"><select value={statusFilter} onChange={e => setStatusFilter(e.target.value)}><option value="ALL">All statuses</option><option value="GENERATED">Generated</option><option value="PAID">Paid</option></select></Field><span className="result-count">{data?.totalElements ?? '—'} records</span></div></div>{state === 'error' && <Notice error={error}/ >}{state === 'loading' && <Loading label="Loading payroll history…"/>}{state === 'ready' && data && <section className="panel table-panel"><PayrollTable rows={rows} manager={manager}/>{!rows.length && <Empty icon={<WalletCards/>} title="No payroll records found" body="Try adjusting your filters or generate a payroll for this period."/>}<Pagination data={data} page={page} setPage={setPage}/></section>}</>
}

function PayrollTable({ rows, manager }: { rows: Payroll[]; manager: boolean }) { return rows.length ? <div className="table-scroll"><table><thead><tr>{manager && <th>EMPLOYEE</th>}<th>PAY PERIOD</th><th>GROSS SALARY</th><th>DEDUCTIONS</th><th>NET SALARY</th><th>STATUS</th><th>GENERATED</th><th/></tr></thead><tbody>{rows.map(row => <tr key={row.id}>{manager && <td><span className="person-cell"><span className="table-avatar">{row.employeeName.slice(0, 1)}</span><span><b>{row.employeeName}</b><small>{row.employeeCode} · {row.departmentName}</small></span></span></td>}<td>{monthLabel(row.year, row.month)}</td><td className="numeric">{money(row.grossSalary)}</td><td className="numeric">{money(row.totalDeductions)}</td><td className="numeric strong">{money(row.netSalary)}</td><td><StatusBadge status={row.status}/></td><td>{dateLabel(row.generatedAt)}</td><td><Link className="icon-button" title="View payroll" to={`/payroll/${row.id}`}><FileText size={16}/></Link></td></tr>)}</tbody></table></div> : null }
function PayrollSummaryTable({ rows }: { rows: PayrollSummary[] }) { return rows.length ? <div className="table-scroll"><table><thead><tr><th>PAY PERIOD</th><th>BASIC</th><th>GROSS</th><th>DEDUCTIONS</th><th>NET SALARY</th><th>STATUS</th><th/></tr></thead><tbody>{rows.map(row => <tr key={row.id}><td>{monthLabel(row.year, row.month)}</td><td className="numeric">{money(row.basicSalary)}</td><td className="numeric">{money(row.grossSalary)}</td><td className="numeric">{money(row.totalDeductions)}</td><td className="numeric strong">{money(row.netSalary)}</td><td><StatusBadge status={row.status}/></td><td><Link className="icon-button" to={`/payroll/${row.id}`} title="View payslip"><FileText size={16}/></Link></td></tr>)}</tbody></table></div> : <Empty icon={<FileText/>} title="No payslips yet" body="Your payroll records will show here after HR generates payroll."/> }

function PayrollActivityTable({ rows }: { rows: AdminDashboard['recentPayrollActivity'] }) { return rows.length ? <div className="table-scroll"><table><thead><tr><th>EMPLOYEE</th><th>PAY PERIOD</th><th>DEPARTMENT</th><th>NET SALARY</th><th>STATUS</th><th/></tr></thead><tbody>{rows.map(row => <tr key={row.payrollId}><td><span className="person-cell"><span className="table-avatar">{row.employeeName.slice(0, 1)}</span><span><b>{row.employeeName}</b><small>{row.employeeCode}</small></span></span></td><td>{monthLabel(row.year, row.month)}</td><td>{row.departmentName}</td><td className="numeric strong">{money(row.netSalary)}</td><td><StatusBadge status={row.status}/></td><td><Link className="icon-button" title="View details" to={`/payroll/${row.payrollId}`}><FileText size={16}/></Link></td></tr>)}</tbody></table></div> : <Empty icon={<WalletCards/>} title="No payroll activity yet" body="Payroll records will appear when generated."/> }

function PayrollDetailPage() {
  const { id = '' } = useParams(); const { token, hasRole } = useAuth(); const manager = hasRole('ADMIN', 'HR'); const [data, setData] = useState<Payroll | null>(null); const [error, setError] = useState(''); const [busy, setBusy] = useState(false)
  const load = () => api<Payroll>(manager ? `/api/payroll/${id}` : `/api/payroll/my/${id}`, {}, token).then(setData).catch(err => setError(errorText(err)))
  useEffect(() => { load() }, [id, token, manager])
  async function download() { setBusy(true); setError(''); try { const blob = await api<Blob>(`/api/payslips/${id}/pdf`, { headers: { Accept: 'application/pdf' } }, token); const url = URL.createObjectURL(blob); const link = document.createElement('a'); link.href = url; link.download = `payslip-${data?.year}-${String(data?.month).padStart(2, '0')}.pdf`; link.click(); URL.revokeObjectURL(url) } catch (err) { setError(errorText(err)) } finally { setBusy(false) } }
  async function setStatus(status: 'GENERATED' | 'PAID') { setBusy(true); try { const result = await api<Payroll>(`/api/payroll/${id}/status`, json('PATCH', { status }), token); setData(result) } catch (err) { setError(errorText(err)) } finally { setBusy(false) } }
  if (error && !data) return <><BackLink to="/payroll"/><Notice error={error}/></>; if (!data) return <Loading label="Loading payroll record…"/>
  return <><BackLink to="/payroll"/><PageHeading eyebrow={`PAYROLL · ${data.employeeCode}`} title={monthLabel(data.year, data.month)} subtitle={`${data.employeeName} · ${data.departmentName}`}><button className="button button-secondary" onClick={download} disabled={busy}><ArrowDownToLine size={17}/> Download payslip</button></PageHeading><Notice error={error}/><div className="payroll-detail-grid"><section className="panel detail-panel"><div className="panel-heading"><div><h2>Salary breakdown</h2><p>Payroll record #{data.id} · generated {dateLabel(data.generatedAt)}</p></div><StatusBadge status={data.status}/></div><div className="salary-lines"><div><span>Basic salary</span><b>{money(data.basicSalary)}</b></div>{data.allowances.map((item, i) => <div key={`a${i}`}><span>{item.name}</span><b>{money(item.amount)}</b></div>)}<div className="salary-subtotal"><span>Total allowances</span><b>{money(data.totalAllowances)}</b></div><div><span>Gross salary</span><b>{money(data.grossSalary)}</b></div>{data.deductions.map((item, i) => <div key={`d${i}`}><span>{item.name}</span><b>− {money(item.amount)}</b></div>)}<div className="salary-subtotal"><span>Total deductions</span><b>− {money(data.totalDeductions)}</b></div><div className="net-total"><span>Net salary</span><strong>{money(data.netSalary)}</strong></div></div><div className="salary-footnote"><ShieldCheck size={16}/> Payroll amounts are stored in PayFlow. No bank payment is initiated.</div></section><aside className="panel employee-mini"><span className="eyebrow">EMPLOYEE DETAILS</span><span className="hero-avatar">{data.employeeName.slice(0, 1)}</span><h2>{data.employeeName}</h2><p>{data.employeeCode}</p><div className="detail-list"><Info label="Email" value={data.employeeEmail}/><Info label="Department" value={data.departmentName}/><Info label="Period" value={monthLabel(data.year, data.month)}/></div>{manager && <div className="status-control"><label htmlFor="payroll-status">Tracking status</label><select id="payroll-status" value={data.status} disabled={busy} onChange={e => setStatus(e.target.value as 'GENERATED' | 'PAID')}><option value="GENERATED">Generated</option><option value="PAID">Paid</option></select><small>Status is a record only; no bank transfer is connected.</small></div>}</aside></div></>
}

function EmployeeProfilePage() {
  const { token } = useAuth(); const [profile, setProfile] = useState<Employee | null>(null); const [history, setHistory] = useState<Page<Payroll> | null>(null); const [page, setPage] = useState(0); const [error, setError] = useState('')
  useEffect(() => { api<Employee>('/api/employees/me', {}, token).then(setProfile).catch(err => setError(errorText(err))) }, [token])
  useEffect(() => { api<Page<Payroll>>(`/api/payroll/my?page=${page}&size=5&sort=generatedAt,desc`, {}, token).then(setHistory).catch(err => setError(errorText(err))) }, [page, token])
  return <><PageHeading eyebrow="MY ACCOUNT" title="My profile" subtitle="Your employee information and personal payroll history."/><Notice error={error}/>{!profile && !error ? <Loading label="Loading your profile…"/> : profile && <><div className="profile-grid"><section className="panel profile-card"><div className="profile-card-head"><span className="hero-avatar">{profile.firstName.slice(0, 1)}{profile.lastName.slice(0, 1)}</span><div><StatusBadge status={profile.status}/><h2>{profile.firstName} {profile.lastName}</h2><p>{profile.employeeCode}</p></div></div><div className="detail-list"><Info label="Email address" value={profile.email}/><Info label="Phone" value={profile.phone || 'Not provided'}/><Info label="Department ID" value={`#${profile.departmentId}`}/><Info label="Hire date" value={dateLabel(profile.hireDate)}/></div></section><section className="panel compensation-card"><span className="panel-icon tone-green"><CircleDollarSign size={19}/></span><span className="eyebrow">MONTHLY BASE SALARY</span><strong>{money(profile.baseSalary)}</strong><p>From your employee record</p><span className="private-tag"><ShieldCheck size={14}/> Private to your account</span></section></div><section className="panel table-panel"><div className="panel-heading"><div><h2>Personal payroll history</h2><p>Only payroll records linked to your account are shown.</p></div></div><PayrollTable rows={history?.content || []} manager={false}/><Pagination data={history} page={page} setPage={setPage}/></section></>}</>
}

function PageHeading({ eyebrow, title, subtitle, children }: { eyebrow: string; title: string; subtitle: string; children?: ReactNode }) { return <div className="page-heading"><div><span className="eyebrow">{eyebrow}</span><h1>{title}</h1><p>{subtitle}</p></div>{children}</div> }
function Field({ label, hint, children }: { label: string; hint?: string; children: ReactNode }) { return <label className="field"><span>{label}</span>{children}{hint && <small>{hint}</small>}</label> }
function Notice({ error, action }: { error?: string; action?: ReactNode }) { return error ? <div className="notice notice-error"><CircleAlert size={18}/><span>{error}</span>{action}</div> : null }
function Loading({ label }: { label: string }) { return <div className="loading-state"><LoaderCircle className="spin" size={21}/><span>{label}</span></div> }
function Empty({ icon, title, body }: { icon: ReactNode; title: string; body: string }) { return <div className="empty-state"><span className="empty-icon">{icon}</span><b>{title}</b><p>{body}</p></div> }
function Metric({ icon, label, value, foot, tone }: { icon: ReactNode; label: string; value: ReactNode; foot: string; tone: string }) { return <article className="metric-card"><span className={`metric-icon tone-${tone}`}>{icon}</span><span className="metric-label">{label}</span><strong className="metric-value">{value}</strong><span className="metric-foot">{foot}</span></article> }
function StatusBadge({ status }: { status: string }) { return <span className={`status-badge ${status.toLowerCase()}`}><i/>{status.charAt(0) + status.slice(1).toLowerCase()}</span> }
function Pagination({ data, page, setPage }: { data: { totalPages: number; totalElements: number } | null; page: number; setPage: (page: number) => void }) { if (!data || data.totalPages <= 1) return null; return <div className="pagination"><span>Page {page + 1} of {data.totalPages} <small>· {data.totalElements} total</small></span><div><button className="icon-button" aria-label="Previous page" disabled={page <= 0} onClick={() => setPage(page - 1)}><ChevronLeft size={18}/></button><button className="icon-button" aria-label="Next page" disabled={page + 1 >= data.totalPages} onClick={() => setPage(page + 1)}><ChevronRight size={18}/></button></div></div> }
function Info({ label, value }: { label: string; value: ReactNode }) { return <div className="info-row"><span>{label}</span><b>{value}</b></div> }
function BackLink({ to }: { to: string }) { return <Link className="back-link" to={to}><ArrowLeft size={16}/> Back</Link> }
function errorText(error: unknown) { if (error instanceof ApiException) { const fields = Object.entries(error.fieldErrors); return fields.length ? `${error.message}: ${fields.map(([field, message]) => `${field} ${message}`).join('; ')}` : error.message } return error instanceof Error ? error.message : 'Something went wrong. Please try again.' }

export default function AppRoot() { return <App/> }
