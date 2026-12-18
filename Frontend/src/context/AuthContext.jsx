import { createContext, useState, useContext, useEffect, useCallback } from "react";
import authService from "../services/authService";

const AuthContext = createContext(null);

const isTokenExpired = (token) => {
  try {
    const parts = token.split(".");
    if (parts.length !== 3) return true;
    const base64 = parts[1].replace(/-/g, "+").replace(/_/g, "/");
    const padded = base64.padEnd(base64.length + ((4 - (base64.length % 4)) % 4), "=");
    const payload = JSON.parse(atob(padded));
    if (!payload.exp) return true;
    return payload.exp * 1000 <= Date.now();
  } catch {
    return true;
  }
};

const clearAuthStorage = () => {
  localStorage.removeItem("token");
  localStorage.removeItem("email");
  localStorage.removeItem("username");
};

const readStoredAuth = () => {
  const storedToken = localStorage.getItem("token");
  const storedEmail = localStorage.getItem("email");
  const storedUsername = localStorage.getItem("username");

  if (storedToken && storedEmail && storedUsername && !isTokenExpired(storedToken)) {
    return {
      token: storedToken,
      user: { email: storedEmail, name: storedUsername },
    };
  }

  if (storedToken || storedEmail || storedUsername) {
    clearAuthStorage();
  }
  return { token: null, user: null };
};

export const AuthProvider = ({ children }) => {
  const [initialAuth] = useState(readStoredAuth);
  const [user, setUser] = useState(initialAuth.user);
  const [token, setToken] = useState(initialAuth.token);
  const [loading, setLoading] = useState(Boolean(initialAuth.token));

  const login = useCallback((userData) => {
    setToken(userData.token);
    setUser(userData.user);
    setLoading(false);
    localStorage.setItem("token", userData.token);
    localStorage.setItem("email", userData.user.email);
    localStorage.setItem("username", userData.user.name);
  }, []);

  const logout = useCallback(() => {
    setToken(null);
    setUser(null);
    setLoading(false);
    clearAuthStorage();
  }, []);

  const updateUserProfile = useCallback((updatedUser) => {
    setUser(updatedUser);
    if (updatedUser.name) localStorage.setItem("username", updatedUser.name);
    if (updatedUser.email) localStorage.setItem("email", updatedUser.email);
  }, []);

  useEffect(() => {
    if (!initialAuth.token) {
      return undefined;
    }

    let cancelled = false;
    authService
      .getCurrentUser()
      .then((serverUser) => {
        if (cancelled) return;
        const verifiedUser = { email: serverUser.email, name: serverUser.name };
        setUser(verifiedUser);
        localStorage.setItem("email", verifiedUser.email);
        localStorage.setItem("username", verifiedUser.name);
      })
      .catch(() => {
        if (cancelled) return;
        clearAuthStorage();
        setToken(null);
        setUser(null);
      })
      .finally(() => {
        if (!cancelled) {
          setLoading(false);
        }
      });

    return () => {
      cancelled = true;
    };
  }, [initialAuth.token]);

  useEffect(() => {
    const handleStorageChange = (event) => {
      if (event.key === "token" || event.key === null) {
        const next = readStoredAuth();
        setToken(next.token);
        setUser(next.user);
      }
    };

    window.addEventListener("storage", handleStorageChange);
    return () => window.removeEventListener("storage", handleStorageChange);
  }, []);

  const value = {
    user,
    token,
    login,
    logout,
    updateUserProfile,
    isAuthenticated: Boolean(token && !isTokenExpired(token)),
    loading,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) throw new Error("useAuth must be used within AuthProvider");
  return context;
};
