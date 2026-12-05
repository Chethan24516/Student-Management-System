import { createContext, useContext, useState } from 'react';

const Ctx = createContext(null);
export const useAuth = () => useContext(Ctx);
export const HOME = { ADMIN: '/admin', TEACHER: '/teacher', STUDENT: '/student' };

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try { return JSON.parse(localStorage.getItem('sms_auth')); } catch { return null; }
  });
  const login = (data) => { localStorage.setItem('sms_auth', JSON.stringify(data)); setUser(data); };
  const logout = () => { localStorage.removeItem('sms_auth'); setUser(null); };
  return <Ctx.Provider value={{ user, login, logout }}>{children}</Ctx.Provider>;
}
