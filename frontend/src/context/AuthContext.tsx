import React, { createContext, useContext, useState } from 'react';
import apiClient from '../api/client';
import { AuthResponse } from '../types';

interface AuthContextValue {
  user: AuthResponse | null;
  login: (email: string, password: string) => Promise<AuthResponse>;
  register: (payload: Record<string, unknown>) => Promise<AuthResponse>;
  logout: () => void;
  markWaiverAccepted: () => void;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<AuthResponse | null>(() => {
    const saved = localStorage.getItem('resqmeal_user');
    return saved ? JSON.parse(saved) : null;
  });

  const persistUser = (data: AuthResponse) => {
    localStorage.setItem('resqmeal_token', data.token);
    localStorage.setItem('resqmeal_user', JSON.stringify(data));
    setUser(data);
  };

  const login = async (email: string, password: string) => {
    const { data } = await apiClient.post<AuthResponse>('/auth/login', { email, password });
    persistUser(data);
    return data;
  };

  const register = async (payload: Record<string, unknown>) => {
    const { data } = await apiClient.post<AuthResponse>('/auth/register', payload);
    persistUser(data);
    return data;
  };

  const logout = () => {
    localStorage.removeItem('resqmeal_token');
    localStorage.removeItem('resqmeal_user');
    setUser(null);
  };

  const markWaiverAccepted = () => {
    if (!user) return;
    const updated = { ...user, waiverAccepted: true };
    localStorage.setItem('resqmeal_user', JSON.stringify(updated));
    setUser(updated);
  };

  return (
    <AuthContext.Provider value={{ user, login, register, logout, markWaiverAccepted }}>
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
};
