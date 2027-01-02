import { AuthContext } from "@/lib/auth-context";
import { useContext } from "react";

const useAuth = () => {
  const auth = useContext(AuthContext);
  if (auth == null) throw new Error("useAuth must be used inside AuthProvider");

  const { session, signIn, signOut } = auth;
  return { isAuthenticated: session != null, session, signIn, signOut };
};

export default useAuth;
