import { CURRENCIES } from "@/api/types";
import { email } from "@/schemas/auth";
import { z } from "zod";

const AMOUNT = /^(0|[1-9]\d{0,14})(\.\d{1,2})?$/; // no leading zeros, ≤15 integer digits, ≤2 decimals
const ZERO = /^0(\.0{1,2})?$/;

export const transferSchema = z.object({
  currency: z.enum(CURRENCIES, { error: "Choose a currency" }),
  recipientEmail: email,
  amount: z
    .string()
    .trim()
    .regex(AMOUNT, "Enter an amount like 25 or 25.50")
    .refine((v) => !ZERO.test(v), "Amount must be more than 0"),
  description: z
    .string()
    .trim()
    .min(1, "Enter a description")
    .max(255, "At most 255 characters"),
});

export type TransferValues = z.infer<typeof transferSchema>;
