import { transferSchema } from "@/schemas/transfer";
import { describe, expect, it } from "vitest";

const valid = {
  currency: "EUR",
  recipientEmail: "elif@example.com",
  amount: "25.50",
  description: "Rent",
};
const parse = (overrides: Record<string, unknown>) =>
  transferSchema.safeParse({ ...valid, ...overrides });

describe("transferSchema", () => {
  it("accepts a valid transfer", () => {
    expect(parse({}).success).toBe(true);
  });

  it("trims and lower-cases the recipient email", () => {
    expect(
      parse({ recipientEmail: "  Elif@Example.COM " }).data?.recipientEmail,
    ).toBe("elif@example.com");
  });

  it.each(["25", "25.5", "0.01", "999999999999999.99"])(
    "accepts amount %s",
    (amount) => {
      expect(parse({ amount }).success).toBe(true);
    },
  );

  it.each(["", "abc", "25.555", "007", "-5", "1.", "1234567890123456"])(
    "rejects amount %s",
    (amount) => {
      expect(parse({ amount }).success).toBe(false);
    },
  );

  it.each(["0", "0.0", "0.00"])("rejects zero amount %s", (amount) => {
    expect(parse({ amount }).error?.issues[0].message).toBe(
      "Amount must be more than 0",
    );
  });

  it("rejects a blank description", () => {
    expect(parse({ description: "   " }).success).toBe(false);
  });

  it("accepts 255 characters and rejects 256", () => {
    expect(parse({ description: "a".repeat(255) }).success).toBe(true);
    expect(parse({ description: "a".repeat(256) }).success).toBe(false);
  });

  it("asks for a currency when none is chosen", () => {
    expect(parse({ currency: undefined }).error?.issues[0].message).toBe(
      "Choose a currency",
    );
  });
});
