import { AuthContext, type Session } from "@/lib/auth-context";
import { useState, type ReactNode } from "react";

export default function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<Session | null>(null);
  const signIn = (session: Session) => setSession(session);
  const signOut = () => setSession(null);

  return (
    <AuthContext value={{ session, signIn, signOut }}>{children}</AuthContext>
  );
}
