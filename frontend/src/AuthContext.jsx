import { createContext, useContext, useState, useEffect } from 'react';
import { authApi } from './api.js';

const TOKEN_KEY = 'procura_auth_token';
const USER_KEY = 'procura_auth_user';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem(TOKEN_KEY) || null);
  const [user, setUser] = useState(() => {
    try {
      const stored = localStorage.getItem(USER_KEY);
      return stored ? JSON.parse(stored) : null;
    } catch {
      return null;
    }
  });
  const [loading, setLoading] = useState(true);
  const [justLoggedOut, setJustLoggedOut] = useState(() => {
    return typeof window !== 'undefined' && new URLSearchParams(window.location.search).has('logout');
  });

  // Validate session on mount
  useEffect(() => {
    async function verifySession() {
      const currentToken = localStorage.getItem(TOKEN_KEY);
      if (!currentToken) {
        setUser(null);
        setLoading(false);
        return;
      }

      try {
        const profile = await authApi.getMe();
        setUser(profile);
        localStorage.setItem(USER_KEY, JSON.stringify(profile));
      } catch (err) {
        // Token expired or invalid
        localStorage.removeItem(TOKEN_KEY);
        localStorage.removeItem(USER_KEY);
        setToken(null);
        setUser(null);
      } finally {
        setLoading(false);
      }
    }

    verifySession();

    function handleExpired() {
      setToken(null);
      setUser(null);
      localStorage.removeItem(TOKEN_KEY);
      localStorage.removeItem(USER_KEY);
    }

    window.addEventListener('auth:expired', handleExpired);
    return () => window.removeEventListener('auth:expired', handleExpired);
  }, []);

  async function login(email, password) {
    const res = await authApi.login({ email, password });
    localStorage.setItem(TOKEN_KEY, res.token);
    localStorage.setItem(USER_KEY, JSON.stringify(res.user));
    setToken(res.token);
    setUser(res.user);
    setJustLoggedOut(false);
    if (window.location.pathname === '/login') {
      window.history.replaceState(null, '', '/');
    }
    return res.user;
  }

  async function register(email, password, name, role) {
    const res = await authApi.register({ email, password, name, role });
    localStorage.setItem(TOKEN_KEY, res.token);
    localStorage.setItem(USER_KEY, JSON.stringify(res.user));
    setToken(res.token);
    setUser(res.user);
    setJustLoggedOut(false);
    if (window.location.pathname === '/login') {
      window.history.replaceState(null, '', '/');
    }
    return res.user;
  }

  function logout() {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    setToken(null);
    setUser(null);
    setJustLoggedOut(true);
    window.history.replaceState(null, '', '/login?logout');
  }

  function clearLogoutNotice() {
    setJustLoggedOut(false);
    if (window.location.search.includes('logout')) {
      window.history.replaceState(null, '', '/login');
    }
  }

  function hasRole(requiredRole) {
    if (!user) return false;
    if (user.role === 'ROLE_ADMIN') return true;
    return user.role === requiredRole;
  }

  function hasAnyRole(...roles) {
    if (!user) return false;
    if (user.role === 'ROLE_ADMIN') return true;
    return roles.includes(user.role);
  }

  const value = {
    token,
    user,
    loading,
    justLoggedOut,
    clearLogoutNotice,
    isAuthenticated: Boolean(token && user),
    login,
    register,
    logout,
    hasRole,
    hasAnyRole
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
}
