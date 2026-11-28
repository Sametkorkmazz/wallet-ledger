import {
  balanceAfter,
  formatDateShort,
  formatMoney,
  fromMinorUnits,
  toMinorUnits,
} from "@/lib/money";

import { describe, expect, it } from "vitest";

describe("formatMoney", () => {
  it("formats EUR with symbol and 2 decimals", () => {
    expect(formatMoney("2450.00", "EUR")).toBe("€2,450.00");
  });

  it("formats USD with symbol and 2 decimals", () => {
    expect(formatMoney("2450.00", "USD")).toBe("$2,450.00");
  });

  it("formats TRY with symbol and 2 decimals", () => {
    expect(formatMoney("2450.00", "TRY")).toBe("₺2,450.00");
  });

  it("formats zero with 2 decimals", () => {
    expect(formatMoney("0.00", "TRY")).toBe("₺0.00");
  });

  it("formats whole number", () => {
    expect(formatMoney("5", "TRY")).toBe("₺5.00");
  });

  it("formats large amount", () => {
    expect(formatMoney("1234567.89", "TRY")).toBe("₺1,234,567.89");
  });

  it("does not lose precision on large amounts", () => {
    expect(formatMoney("9007199254740993.00", "TRY")).toBe(
      "₺9,007,199,254,740,993.00",
    );
  });

  it("formats negative amount", () => {
    expect(formatMoney("-5.00", "TRY")).toBe("-₺5.00");
  });
});

describe("formatDateShort", () => {
  it("formats fixed timestamp", () => {
    expect(formatDateShort(Date.parse("2026-11-21T12:00:00Z"))).toBe(
      "Nov 21, 2026",
    );
  });
});

describe("toMinorUnits", () => {
  it("converts 2 decimals to bigint", () => {
    expect(toMinorUnits("12.34", "EUR")).toBe(1234n);
  });
  it("pads minor units decimals when 1 decimal", () => {
    expect(toMinorUnits("12.3", "EUR")).toBe(1230n);
  });
  it("pads minor units zeros when no decimal", () => {
    expect(toMinorUnits("12", "EUR")).toBe(1200n);
  });
  it("pads only minor unit decimals", () => {
    expect(toMinorUnits("0.01", "EUR")).toBe(1n);
  });
  it("throws decimals over currency minor units", () => {
    expect(() => toMinorUnits("12.345", "EUR")).toThrow(
      "Invalid amount for EUR: 12.345",
    );
  });
  it("throws invalid number", () => {
    expect(() => toMinorUnits("abc", "EUR")).toThrow(
      "Invalid amount for EUR: abc",
    );
  });
  it("formats large number", () => {
    expect(toMinorUnits("999999999999999.99", "EUR")).toBe(99999999999999999n);
  });
});

describe("fromMinorUnits", () => {
  it("converts bigint to string", () => {
    expect(fromMinorUnits(1234n, "USD")).toBe("12.34");
  });

  it("converts cents to string", () => {
    expect(fromMinorUnits(5n, "USD")).toBe("0.05");
  });

  it("converts zero to string", () => {
    expect(fromMinorUnits(0n, "USD")).toBe("0.00");
  });

  it("converts negative cents to string", () => {
    expect(fromMinorUnits(-5n, "USD")).toBe("-0.05");
  });

  it("converts negative dollar to string", () => {
    expect(fromMinorUnits(-150n, "USD")).toBe("-1.50");
  });

  it("converts large int to string", () => {
    expect(fromMinorUnits(9999999999999999n, "USD")).toBe("99999999999999.99");
  });
});

describe("balanceAfter", () => {
  const eur = {
    currency: "EUR",
    amount: "100.00",
    inThisMonth: "0.00",
    outThisMonth: "0.00",
  } as const;
  const details = {
    currency: "EUR",
    recipientEmail: "a@b.co",
    amount: "25.50",
    description: "x",
  } as const;

  it("subtracts the amount from the matching balance", () => {
    expect(balanceAfter([eur], details)).toBe("74.50");
  });

  it("returns undefined when there is no balance in that currency", () => {
    expect(
      balanceAfter([{ ...eur, currency: "USD" }], details),
    ).toBeUndefined();
  });

  it("returns undefined while balances are loading", () => {
    expect(balanceAfter(undefined, details)).toBeUndefined();
  });
});
