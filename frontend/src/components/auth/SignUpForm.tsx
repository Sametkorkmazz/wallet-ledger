import { ApiError } from "@/api/client";
import type { SignUpRequest } from "@/api/types";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import useAuth from "@/hooks/useAuth";
import { useLogin } from "@/hooks/useLogin";
import { useSignUp } from "@/hooks/useSignUp";
import { signUpSchema, type SignUpValues } from "@/schemas/auth";
import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { useNavigate } from "react-router-dom";

export default function SignUpForm() {
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<SignUpValues>({
    resolver: zodResolver(signUpSchema),
  });

  const navigate = useNavigate();
  const auth = useAuth();
  const signUpMutation = useSignUp();
  const loginMutation = useLogin();

  function onSubmit({ email, password }: SignUpRequest) {
    signUpMutation.mutate(
      { email, password },
      {
        onSuccess: () => {
          loginMutation.mutate(
            { email, password },
            {
              onSuccess: ({ accessToken }) => {
                auth.signIn({ email, accessToken });
                navigate("/dashboard", { replace: true });
              },
              onError: () => {
                navigate("/login");
              },
            },
          );
        },
      },
    );
  }

  return (
    <form
      className="flex flex-col gap-5"
      noValidate
      onSubmit={handleSubmit(onSubmit)}
    >
      <div className="flex flex-col gap-1.5">
        <Label htmlFor="su-email">Email</Label>
        <Input
          aria-invalid={!!errors.email}
          placeholder="you@example.com"
          autoComplete="email"
          id="su-email"
          {...register("email")}
        />
        {errors.email && (
          <p className="text-sm text-danger">{errors.email.message}</p>
        )}
      </div>

      <div className="flex flex-col gap-1.5">
        <Label htmlFor="su-password">Password</Label>
        <Input
          aria-invalid={!!errors.password}
          autoComplete="new-password"
          type="password"
          id="su-password"
          {...register("password")}
        />
        {!errors.password && <span className="caption">10-72 characters</span>}
        {errors.password && (
          <p className="text-sm text-danger">{errors.password.message}</p>
        )}
      </div>

      <div className="flex flex-col gap-1.5">
        <Label htmlFor="su-confirm-password">Confirm password</Label>
        <Input
          aria-invalid={!!errors.confirmPassword}
          autoComplete="new-password"
          type="password"
          id="su-confirm-password"
          {...register("confirmPassword")}
        />
        {errors.confirmPassword && (
          <p className="text-sm text-danger">
            {errors.confirmPassword.message}
          </p>
        )}
      </div>
      {signUpMutation.isError && (
        <p role="alert" className="text-sm text-danger">
          {signUpErrorMessage(signUpMutation.error)}
        </p>
      )}
      <Button
        type="submit"
        size="lg"
        disabled={signUpMutation.isPending || loginMutation.isPending}
      >
        Create account
      </Button>
    </form>
  );
}

function signUpErrorMessage(error: Error) {
  if (error instanceof ApiError) {
    if (error.errorCode === "USERS-409-001") {
      return "This email is already registered";
    } else if (error.errorCode === "USERS-422-002") {
      return "Password must be 10 to 72 characters. Some letters and emoji count as more than one";
    }
  }

  return "Something went wrong. Please try again";
}
