import { ApiError } from "@/api/client";
import { createTransfer } from "@/api/transfers";
import type { CreateTransferRequest } from "@/api/types";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

const request = (recipientEmail: string): CreateTransferRequest => ({
  currency: "EUR",
  recipientEmail,
  amount: "10.00",
  description: "x",
});

async function call(req: CreateTransferRequest, key: string) {
  const promise = createTransfer(req, key);
  promise.catch(() => {}); // the test's expect handles it; this only stops the unhandled-rejection report
  await vi.runAllTimersAsync();
  return promise;
}

describe("createTransfer (mock)", () => {
  beforeEach(() => vi.useFakeTimers());
  afterEach(() => vi.useRealTimers());

  it("replays the stored response for the same key", async () => {
    const first = await call(request("a@b.co"), "key-1");
    const second = await call(request("a@b.co"), "key-1");
    expect(second.entryId).toBe(first.entryId);
  });

  it("creates a new transfer for a new key", async () => {
    const first = await call(request("a@b.co"), "key-2");
    const second = await call(request("a@b.co"), "key-3");
    expect(second.entryId).not.toBe(first.entryId);
  });

  it("does not store a failed request, so a retry runs again", async () => {
    await expect(
      call(request("fail@example.com"), "key-4"),
    ).rejects.toMatchObject({ status: 422 });
    await expect(
      call(request("fail@example.com"), "key-4"),
    ).rejects.toBeInstanceOf(ApiError);
  });

  it("returns the stored transfer after a lost response", async () => {
    await expect(
      call(request("timeout@example.com"), "key-5"),
    ).rejects.toBeInstanceOf(ApiError);
    await expect(
      call(request("timeout@example.com"), "key-5"),
    ).resolves.toHaveProperty("entryId");
  });
});
