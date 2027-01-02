import { ApiError } from "@/api/client";
import type { LoginRequest } from "@/api/types";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import useAuth from "@/hooks/useAuth";
import { useLogin } from "@/hooks/useLogin";
import { signInSchema, type SignInValues } from "@/schemas/auth";
import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { useLocation, useNavigate } from "react-router-dom";

export default function SignInForm() {
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<SignInValues>({
    resolver: zodResolver(signInSchema),
  });
  const location = useLocation();
  const navigate = useNavigate();
  const mutation = useLogin();
  const auth = useAuth();

  function onSubmit(values: LoginRequest) {
    mutation.mutate(values, {
      onSuccess: ({ accessToken }) => {
        auth.signIn({ email: values.email, accessToken });
        navigate(location.state?.from?.pathname ?? "/dashboard", {
          replace: true,
        });
      },
    });
  }

  return (
    <form
      className="flex flex-col gap-5"
      noValidate
      onSubmit={handleSubmit(onSubmit)}
    >
      <div className="flex flex-col gap-1.5">
        <Label htmlFor="si-email">Email</Label>
        <Input
          aria-invalid={!!errors.email}
          placeholder="you@example.com"
          autoComplete="email"
          id="si-email"
          {...register("email")}
        />
        {errors.email && (
          <p className="text-sm text-danger">{errors.email?.message}</p>
        )}
      </div>
      <div className="flex flex-col gap-1.5">
        <Label htmlFor="si-password">Password</Label>
        <Input
          aria-invalid={!!errors.password}
          autoComplete="current-password"
          id="si-password"
          type="password"
          {...register("password")}
        />
        {errors.password && (
          <p className="text-sm text-danger">{errors.password?.message}</p>
        )}
      </div>
      {mutation.isError && (
        <p role="alert" className="text-sm text-danger">
          {loginErrorMessage(mutation.error)}
        </p>
      )}
      <Button type="submit" size="lg" disabled={mutation.isPending}>
        Sign in
      </Button>
    </form>
  );
}

function loginErrorMessage(error: Error) {
  if (error instanceof ApiError && error.errorCode === "USERS-401-001") {
    return "Email or password is wrong";
  } else {
    return "Something went wrong. Please try again";
  }
}
