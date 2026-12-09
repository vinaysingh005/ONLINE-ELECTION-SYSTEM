import React, { createContext, useContext, useEffect, useState, useCallback } from 'react';
import { authApi } from '../services/api';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try {
      const saved = localStorage.getItem('oes_user');
      return saved ? JSON.parse(saved) : null;
    } catch {
      return null;
    }
  });
  const [loading, setLoading] = useState(Boolean(localStorage.getItem('oes_token')));

  const clearSession = useCallback(() => {
    localStorage.removeItem('oes_token');
    localStorage.removeItem('oes_user');
    setUser(null);
  }, []);

  const refreshUser = useCallback(async () => {
    const token = localStorage.getItem('oes_token');
    if (!token) {
      setLoading(false);
      return null;
    }
    try {
      const profile = await authApi.me();
      localStorage.setItem('oes_user', JSON.stringify(profile));
      setUser(profile);
      return profile;
    } catch {
      clearSession();
      return null;
    } finally {
      setLoading(false);
    }
  }, [clearSession]);

  useEffect(() => {
    refreshUser();
    const onUnauth = () => clearSession();
    window.addEventListener('oes-unauthorized', onUnauth);
    return () => window.removeEventListener('oes-unauthorized', onUnauth);
  }, [refreshUser, clearSession]);

  const login = async (email, password) => {
    const data = await authApi.login({ email, password });
    localStorage.setItem('oes_token', data.accessToken);
    localStorage.setItem('oes_user', JSON.stringify(data.user));
    setUser(data.user);
    return data.user;
  };

  const logout = async () => {
    try {
      await authApi.logout();
    } catch {
      // Ignore network errors on logout
    } finally {
      clearSession();
    }
  };

  const roles = user?.roles || [];
  const isAdmin = roles.includes('ROLE_ADMIN');
  const isVoter = roles.includes('ROLE_VOTER');

  return (
    <AuthContext.Provider
      value={{
        user,
        loading,
        isAuthenticated: Boolean(user),
        isAdmin,
        isVoter,
        login,
        logout,
        refreshUser,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export const useAuth = () => {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
};
