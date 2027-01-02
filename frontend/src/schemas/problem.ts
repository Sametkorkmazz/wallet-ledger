import z from "zod";

export const apiProblemSchema = z.object({
  title: z.string(),
  status: z.number(),
  detail: z.string(),
  errorCode: z.string(),
  fieldErrors: z
    .array(z.object({ field: z.string(), message: z.string() }))
    .optional(),
});

export type ApiProblem = z.infer<typeof apiProblemSchema>;
