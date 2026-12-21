export const API_BASE = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080').replace(/\/$/, '')

export type Role = 'ADMIN' | 'HR' | 'EMPLOYEE'
export type UserSummary = { id: number; email: string; fullName: string; enabled: boolean; roles: Role[]; createdAt: string }
export type AuthResponse = { accessToken: string; tokenType: string; expiresInSeconds: number; user: UserSummary }
export type Page<T> = { content: T[]; page: number; size: number; numberOfElements: number; totalElements: number; totalPages: number; first: boolean; last: boolean; empty: boolean }
export type Employee = { id: number; employeeCode: string; firstName: string; lastName: string; email: string; phone: string | null; hireDate: string; status: 'ACTIVE' | 'INACTIVE' | 'TERMINATED'; baseSalary: number; departmentId: number; userId: number | null; createdAt: string; updatedAt: string }
export type Department = { id: number; code: string; name: string; description: string | null; active: boolean; createdAt: string; updatedAt: string }
export type Component = { name: string; type: 'ALLOWANCE' | 'DEDUCTION'; amount: number }
export type Payroll = { id: number; employeeId: number; employeeCode: string; employeeName: string; employeeEmail: string; departmentName: string; year: number; month: number; basicSalary: number; allowances: Component[]; totalAllowances: number; deductions: Component[]; totalDeductions: number; grossSalary: number; netSalary: number; status: 'GENERATED' | 'PAID'; generatedAt: string }
export type PayrollSummary = { id: number; year: number; month: number; basicSalary: number; totalAllowances: number; totalDeductions: number; grossSalary: number; netSalary: number; status: 'GENERATED' | 'PAID'; generatedAt: string }
export type AdminDashboard = { year: number; month: number; totalEmployees: number; activeEmployees: number; inactiveEmployees: number; totalDepartments: number; payrollExpenditure: number; generatedPayrollRecords: number; paidPayrollRecords: number; monthlyExpenditure: { year: number; month: number; expenditure: number }[]; recentPayrollActivity: { payrollId: number; employeeCode: string; employeeName: string; departmentName: string; year: number; month: number; netSalary: number; status: 'GENERATED' | 'PAID'; generatedAt: string }[] }
export type EmployeeDashboard = { employeeProfile: { id: number; employeeCode: string; firstName: string; lastName: string; email: string; departmentName: string; status: string; hireDate: string } | null; latestPayroll: PayrollSummary | null; latestNetSalary: number; recentPayrollHistory: PayrollSummary[] }
export type ApiError = { message?: string; fieldErrors?: Record<string, string>; status?: number }

export class ApiException extends Error {
  status: number
  fieldErrors: Record<string, string>
  constructor(message: string, status: number, fieldErrors: Record<string, string> = {}) { super(message); this.status = status; this.fieldErrors = fieldErrors }
}

export async function api<T>(path: string, init: RequestInit = {}, token?: string | null): Promise<T> {
  const headers = new Headers(init.headers)
  if (token) headers.set('Authorization', `Bearer ${token}`)
  if (init.body && !(init.body instanceof FormData)) headers.set('Content-Type', 'application/json')
  headers.set('Accept', headers.get('Accept') || 'application/json')
  const response = await fetch(`${API_BASE}${path}`, { ...init, headers })
  if (response.status === 204) return undefined as T
  if (!response.ok) {
    let error: ApiError = {}
    try { error = await response.json() as ApiError } catch { /* response may not be JSON */ }
    if (response.status === 401 && !path.startsWith('/api/auth/')) window.dispatchEvent(new Event('payflow:unauthorized'))
    throw new ApiException(error.message || `Request failed (${response.status})`, response.status, error.fieldErrors || {})
  }
  if (response.headers.get('content-type')?.includes('application/pdf')) return await response.blob() as T
  return await response.json() as T
}

export const json = (method: string, value?: unknown): RequestInit => ({ method, ...(value === undefined ? {} : { body: JSON.stringify(value) }) })
