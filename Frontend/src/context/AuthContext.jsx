import { createContext, useState, useContext } from "react";

const AuthContext = createContext(null);

const readStoredAuth = () => {
  const storedToken = localStorage.getItem("token");
  const storedEmail = localStorage.getItem("email");
  const storedUsername = localStorage.getItem("username");

  if (storedToken && storedEmail && storedUsername) {
    return {
      token: storedToken,
      user: { email: storedEmail, name: storedUsername },
    };
  }
  return { token: null, user: null };
};

export const AuthProvider = ({ children }) => {
  const initialAuth = useState(readStoredAuth)[0];
  const [user, setUser] = useState(initialAuth.user);
  const [token, setToken] = useState(initialAuth.token);
  const loading = false;

  const login = (userData) => {
    setToken(userData.token);
    setUser(userData.user);
    localStorage.setItem("token", userData.token);
    localStorage.setItem("email", userData.user.email);
    localStorage.setItem("username", userData.user.name);
  };

  const logout = () => {
    setToken(null);
    setUser(null);
    localStorage.clear();
  };

  const updateUserProfile = (updatedUser) => {
    setUser(updatedUser);
    if (updatedUser.name) localStorage.setItem("username", updatedUser.name);
    if (updatedUser.email) localStorage.setItem("email", updatedUser.email);
  };

  const value = {
    user,
    token,
    login,
    logout,
    updateUserProfile,
    isAuthenticated: !!token,
    loading,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) throw new Error("useAuth must be used within AuthProvider");
  return context;
};
