import {
  CURRENCIES,
  MINOR_UNITS,
  type Balance,
  type Currency,
} from "@/api/types";
import type { TransferValues } from "@/schemas/transfer";

const LOCALE = "en-US";

const dateFormatter = new Intl.DateTimeFormat(LOCALE, {
  dateStyle: "medium",
  timeStyle: "short",
});

const dateFormatterShort = new Intl.DateTimeFormat(LOCALE, {
  dateStyle: "medium",
});

const moneyFormats = Object.fromEntries(
  CURRENCIES.map((currency) => [currency, makeFormat(currency)]),
) as Record<Currency, Intl.NumberFormat>;

function makeFormat(currency: Currency) {
  return new Intl.NumberFormat(LOCALE, {
    style: "currency",
    currency,
    currencyDisplay: "narrowSymbol",
  });
}

export function formatMoney(amount: string, currency: Currency) {
  return moneyFormats[currency].format(amount as Intl.StringNumericLiteral);
}

export function formatDate(date: number) {
  return dateFormatter.format(date);
}

export function formatDateShort(date: number) {
  return dateFormatterShort.format(date);
}

export function toMinorUnits(amount: string, currency: Currency): bigint {
  if (!/^\d+(\.\d+)?$/.test(amount)) {
    throw new Error(`Invalid amount for ${currency}: ${amount}`);
  }

  const [whole, fraction = ""] = amount.split(".");
  if (fraction.length > MINOR_UNITS[currency]) {
    throw new Error(`Invalid amount for ${currency}: ${amount}`);
  }

  return BigInt(whole + fraction.padEnd(MINOR_UNITS[currency], "0"));
}

export function fromMinorUnits(value: bigint, currency: Currency): string {
  const minor = MINOR_UNITS[currency];
  const negative = value < 0n;
  const digits = (negative ? -value : value)
    .toString()
    .padStart(minor + 1, "0");
  return (
    (negative ? "-" : "") +
    [
      digits.slice(0, digits.length - minor),
      ".",
      digits.slice(digits.length - minor),
    ].join("")
  );
}

export function balanceAfter(
  balances: Balance[] | undefined,
  details: TransferValues,
): string | undefined {
  const accBalance = balances?.find((b) => b.currency === details.currency);
  return accBalance
    ? fromMinorUnits(
        toMinorUnits(accBalance.amount, accBalance.currency) -
          toMinorUnits(details.amount, details.currency),
        details.currency,
      )
    : undefined;
}
