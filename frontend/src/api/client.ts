import { apiProblemSchema, type ApiProblem } from "@/schemas/problem";

export async function post<T>(path: string, body: unknown): Promise<T> {
  let result;
  try {
    result = await fetch(path, {
      method: "POST",
      body: JSON.stringify(body),
      headers: { "Content-Type": "application/json" },
    });
  } catch {
    throw new ApiError("Network error");
  }

  if (!result.ok) {
    const problem = apiProblemSchema.safeParse(
      await result.json().catch(() => null),
    );
    if (problem.success) {
      const data = problem.data;
      throw new ApiError(
        data.detail,
        result.status,
        data.errorCode,
        data.fieldErrors,
      );
    }

    throw new ApiError("Request failed", result.status);
  }
  return await result.json();
}

export class ApiError extends Error {
  readonly status?: number;
  readonly errorCode?: string;
  readonly fieldErrors?: ApiProblem["fieldErrors"];

  constructor(
    message: string,
    status?: number,
    errorCode?: string,
    fieldErrors?: ApiProblem["fieldErrors"],
  ) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.errorCode = errorCode;
    this.fieldErrors = fieldErrors;
  }
}
