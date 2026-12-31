"use client";

import { createContext, useCallback, useContext, useEffect, useState } from "react";
import { api, getToken, isNotLoginError, setToken } from "@/lib/api";

export interface UserInfo {
  id: string;
  username: string;
  nickname: string | null;
  role: "USER" | "ADMIN";
  balance: number;
  status: number;
}

interface AuthContextValue {
  user: UserInfo | null;
  loading: boolean;
  refresh: () => Promise<void>;
  signIn: (token: string, user: UserInfo) => void;
  signOut: () => void;
}

const AuthContext = createContext<AuthContextValue>({
  user: null,
  loading: true,
  refresh: async () => {},
  signIn: () => {},
  signOut: () => {},
});

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<UserInfo | null>(null);
  const [loading, setLoading] = useState(true);

  const refresh = useCallback(async () => {
    if (!getToken()) {
      setUser(null);
      setLoading(false);
      return;
    }
    try {
      const me = await api<UserInfo>("/portal/auth/me");
      setUser(me);
    } catch (e) {
      if (isNotLoginError(e)) setToken(null);
      setUser(null);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    refresh();
  }, [refresh]);

  const signIn = useCallback((token: string, u: UserInfo) => {
    setToken(token);
    setUser(u);
  }, []);

  const signOut = useCallback(() => {
    setToken(null);
    setUser(null);
  }, []);

  return (
    <AuthContext.Provider value={{ user, loading, refresh, signIn, signOut }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}
