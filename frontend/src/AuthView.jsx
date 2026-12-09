import { useState } from 'react';
import { useAuth } from './AuthContext.jsx';

export default function AuthView() {
  const { login, register, justLoggedOut, clearLogoutNotice } = useAuth();
  const [mode, setMode] = useState('login'); // 'login' | 'register'
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [showPassword, setShowPassword] = useState(false);

  // Form states
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [name, setName] = useState('');
  const [role, setRole] = useState('ROLE_EMPLOYEE');

  function switchMode(nextMode) {
    setMode(nextMode);
    setError('');
    setShowPassword(false);
    clearLogoutNotice?.();
  }

  async function handleLogin(e) {
    e?.preventDefault();
    setError('');
    clearLogoutNotice?.();
    setLoading(true);
    try {
      await login(email.trim(), password);
    } catch (err) {
      setError(err.message || 'Invalid email or password.');
    } finally {
      setLoading(false);
    }
  }

  async function handleRegister(e) {
    e?.preventDefault();
    setError('');
    clearLogoutNotice?.();
    if (!name.trim()) {
      setError('Please provide your full name.');
      return;
    }
    if (password.length < 6) {
      setError('Password must be at least 6 characters long.');
      return;
    }

    setLoading(true);
    try {
      await register(email.trim(), password, name.trim(), role);
    } catch (err) {
      setError(err.message || 'Registration failed.');
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="auth-page-wrap">
      <div className="auth-container">
        {/* LEFT COLUMN: PROCUREFLOW BRANDING PANEL */}
        <div className="auth-hero">
          <div className="auth-brand-title">ProcureFlow</div>

          <div className="auth-hero-content">
            <h1>
              Smarter Purchasing.
              <br />
              Better Management.
            </h1>
            <p>
              Manage suppliers, procurement requests and
              <br />
              approval workflows in one place.
            </p>
          </div>

          <div className="auth-hero-footer">
            <span>Enterprise Procurement Management System</span>
          </div>
        </div>

        {/* RIGHT COLUMN: LOGIN / REGISTER CARD */}
        <div className="auth-card-side">
          <div className="auth-card">
            <div className="auth-card-header">
              <h2>{mode === 'login' ? 'Welcome Back!' : 'Create Account'}</h2>
              <p>
                {mode === 'login'
                  ? 'Login to your account'
                  : 'Register a new ProcureFlow account'}
              </p>
            </div>

            {mode === 'login' && justLoggedOut && !error && (
              <div className="auth-alert auth-alert-success" role="status">
                You have logged out successfully
              </div>
            )}

            {error && (
              <div className="auth-alert auth-alert-error" role="alert">
                {error}
              </div>
            )}

            <form className="auth-form" onSubmit={mode === 'login' ? handleLogin : handleRegister}>
              {mode === 'register' && (
                <div className="auth-field">
                  <label htmlFor="auth-name">Full Name</label>
                  <input
                    id="auth-name"
                    name="name"
                    autoComplete="name"
                    required
                    type="text"
                    placeholder="Enter your full name"
                    value={name}
                    onChange={(e) => setName(e.target.value)}
                  />
                </div>
              )}

              <div className="auth-field">
                <label htmlFor="auth-email">Email Address</label>
                <input
                  id="auth-email"
                  name="email"
                  autoComplete="username email"
                  required
                  type="email"
                  placeholder="Enter your email address"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                />
              </div>

              <div className="auth-field">
                <label htmlFor="auth-password">Password</label>
                <div className="auth-password-wrap">
                  <input
                    id="auth-password"
                    name="password"
                    autoComplete={mode === 'login' ? 'current-password' : 'new-password'}
                    required
                    type={showPassword ? 'text' : 'password'}
                    placeholder="Enter your password"
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                  />
                  <button
                    type="button"
                    className="auth-show-btn"
                    onClick={() => setShowPassword((prev) => !prev)}
                    aria-label={showPassword ? 'Hide password' : 'Show password'}
                  >
                    {showPassword ? 'Hide' : 'Show'}
                  </button>
                </div>
              </div>

              {mode === 'register' && (
                <div className="auth-field">
                  <label htmlFor="auth-role">Organizational Role</label>
                  <select
                    id="auth-role"
                    name="role"
                    value={role}
                    onChange={(e) => setRole(e.target.value)}
                  >
                    <option value="ROLE_EMPLOYEE">Employee (Create &amp; View Requisitions)</option>
                    <option value="ROLE_APPROVER">Approver (Review &amp; Approve Requisitions)</option>
                    <option value="ROLE_PROCUREMENT">Procurement (Suppliers &amp; Purchase Orders)</option>
                    <option value="ROLE_ADMIN">Administrator (Full Access)</option>
                  </select>
                </div>
              )}

              <button
                type="submit"
                className="auth-submit-btn"
                disabled={loading}
              >
                {loading
                  ? (mode === 'login' ? 'Signing in...' : 'Creating account...')
                  : (mode === 'login' ? 'Login' : 'Create Account')}
              </button>
            </form>

            <div className="auth-switch-footer">
              {mode === 'login' ? (
                <>
                  Don&apos;t have an account?{' '}
                  <button
                    type="button"
                    className="auth-link-btn"
                    onClick={() => switchMode('register')}
                  >
                    Register
                  </button>
                </>
              ) : (
                <>
                  Already have an account?{' '}
                  <button
                    type="button"
                    className="auth-link-btn"
                    onClick={() => switchMode('login')}
                  >
                    Login
                  </button>
                </>
              )}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
