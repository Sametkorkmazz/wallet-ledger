import type {
  CreateTransferRequest,
  CreateTransferResponse,
} from "@/api/types";
import { delay } from "@/api/utils";

const retries: Map<string, CreateTransferResponse> = new Map();

export async function createTransfer(
  request: CreateTransferRequest,
  idempotencyKey: string,
): Promise<CreateTransferResponse> {
  await delay(500);
  const stored = retries.get(idempotencyKey);
  if (stored) {
    return stored;
  }

  if (request.recipientEmail === "fail@example.com")
    throw new ApiError("fail", 422);
  if (request.recipientEmail === "timeout@example.com") {
    retries.set(idempotencyKey, { entryId: crypto.randomUUID() });
    throw new ApiError("timeout", 500);
  }

  if (request.recipientEmail === "slow@example.com") {
    throw new ApiError("Network error", 500);
  }

  const response = { entryId: crypto.randomUUID() };
  retries.set(idempotencyKey, response);
  return response;
}

export class ApiError extends Error {
  readonly status?: number;

  constructor(message: string, status?: number) {
    super(message);
    this.name = "ApiError";
    this.status = status;
  }
}
