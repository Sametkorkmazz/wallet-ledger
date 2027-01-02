import { post } from "@/api/client";
import type { SignUpRequest } from "@/api/types";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

const fetchMock = vi.fn<typeof fetch>();

const request = (email: string, password: string): SignUpRequest => ({
  email,
  password,
});

describe("Post", () => {
  const signUpRequest = request("ann@x.com", "self-defense-fresh-fruit");
  beforeEach(() => vi.stubGlobal("fetch", fetchMock));
  afterEach(() => {
    vi.unstubAllGlobals();
    fetchMock.mockReset();
  });

  it("sends the body as JSON and returns the response", async () => {
    const response = { userId: "user-1" };
    fetchMock.mockResolvedValue(
      new Response(JSON.stringify(response), { status: 201 }),
    );
    await expect(post("/api/v1/users", signUpRequest)).resolves.toEqual(
      response,
    );

    expect(fetchMock).toHaveBeenCalledWith("/api/v1/users", {
      method: "POST",
      body: JSON.stringify(signUpRequest),
      headers: { "Content-Type": "application/json" },
    });
  });

  it("throws ApiError with the errorCode from the problem body", async () => {
    const problem = {
      title: "Email is already registered",
      status: 409,
      detail: "Email is already registered",
      errorCode: "USERS-409-001",
    };
    fetchMock.mockResolvedValue(
      new Response(JSON.stringify(problem), { status: 409 }),
    );

    await expect(post("/api/v1/users", signUpRequest)).rejects.toMatchObject({
      name: "ApiError",
      status: 409,
      errorCode: "USERS-409-001",
    });
  });

  it("throws ApiError with fieldErrors", async () => {
    const problem = {
      title: "Request body is invalid",
      status: 400,
      detail: "Request body is invalid",
      errorCode: "REQUEST-400-004",
      fieldErrors: [{ field: "email", message: "email is invalid" }],
    };
    fetchMock.mockResolvedValue(
      new Response(JSON.stringify(problem), { status: 400 }),
    );

    await expect(post("/api/v1/users", signUpRequest)).rejects.toMatchObject({
      name: "ApiError",
      status: 400,
      errorCode: "REQUEST-400-004",
      fieldErrors: [{ field: "email", message: "email is invalid" }],
    });
  });

  it("throws ApiError with only the status when the body is not JSON", async () => {
    fetchMock.mockResolvedValue(new Response(null, { status: 500 }));

    await expect(post("/api/v1/users", signUpRequest)).rejects.toMatchObject({
      name: "ApiError",
      status: 500,
      errorCode: undefined,
    });
  });

  it("throws network error", async () => {
    fetchMock.mockRejectedValue(new TypeError("Failed to fetch"));

    await expect(post("/api/v1/users", signUpRequest)).rejects.toMatchObject({
      name: "ApiError",
      status: undefined,
    });
  });
});
