import { createTransfer } from "@/api/transfers";
import type { CreateTransferRequest } from "@/api/types";
import { useMutation, useQueryClient } from "@tanstack/react-query";

export const useCreateTransfer = () => {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: ({
      request,
      idempotencyKey,
    }: {
      request: CreateTransferRequest;
      idempotencyKey: string;
    }) => createTransfer(request, idempotencyKey),
    onSuccess: () =>
      Promise.all([
        queryClient.invalidateQueries({
          queryKey: ["balances"],
        }),
        queryClient.invalidateQueries({
          queryKey: ["transactions"],
        }),
      ]),
  });
};
