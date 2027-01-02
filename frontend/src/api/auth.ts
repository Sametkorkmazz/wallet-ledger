import { post } from "@/api/client";
import type {
  LoginRequest,
  LoginResponse,
  SignUpRequest,
  SignUpResponse,
} from "@/api/types";

export async function signUp(request: SignUpRequest): Promise<SignUpResponse> {
  return post("/api/v1/users", request);
}
export async function login(request: LoginRequest): Promise<LoginResponse> {
  return post("/api/v1/auth/login", request);
}
