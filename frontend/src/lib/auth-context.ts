import { createContext } from "react";

export type Session = { email: string; accessToken: string };

type AuthContextValue = {
  session: Session | null;
  signIn: (session: Session) => void;
  signOut: () => void;
};

export const AuthContext = createContext<AuthContextValue | null>(null);
