import { ApiError } from "@/api/transfers";
import SendResult, { type Outcome } from "@/components/transfer/SendResult";
import TransferDetailsForm from "@/components/transfer/TransferDetailsForm";
import TransferProgress from "@/components/transfer/TransferProgress";
import TransferReview from "@/components/transfer/TransferReview";
import useBalances from "@/hooks/useBalances";
import { useCreateTransfer } from "@/hooks/useCreateTransfer";
import { balanceAfter } from "@/lib/money";
import type { TransferValues } from "@/schemas/transfer";
import { useState } from "react";

type State =
  | { step: "details"; details?: TransferValues; focusTitle?: boolean }
  | {
      step: "review";
      details: TransferValues;
      idempotencyKey: string;
      balanceAfter: string | undefined;
    }
  | {
      step: "result";
      details: TransferValues;
      idempotencyKey: string;
      balanceAfter: string | undefined;
    };

export default function TransferPage() {
  const mutation = useCreateTransfer();
  const [state, setState] = useState<State>({ step: "details" });
  const balances = useBalances();
  function onContinue(details: TransferValues) {
    setState({
      step: "review",
      details,
      idempotencyKey: crypto.randomUUID(),
      balanceAfter: balanceAfter(balances.data, details),
    });
  }

  function onConfirm() {
    if (state.step === "review") {
      mutation.mutate(
        {
          request: state.details,
          idempotencyKey: state.idempotencyKey,
        },
        {
          onSettled: () =>
            setState({
              ...state,
              step: "result",
            }),
        },
      );
    }
  }
  function onBack() {
    if (state.step === "details") return;
    mutation.reset();
    setState({ step: "details", details: state.details, focusTitle: true });
  }

  function retry() {
    if (state.step !== "result") return;
    mutation.mutate({
      request: state.details,
      idempotencyKey: state.idempotencyKey,
    }); // same key → replay
  }

  const outcome: Outcome = mutation.isSuccess
    ? "completed"
    : mutation.error instanceof ApiError &&
        mutation.error.status &&
        mutation.error.status < 500
      ? "failed"
      : "pending";
  return (
    <div className="mx-auto flex w-full max-w-xl flex-col gap-6">
      <TransferProgress
        label={
          state.step === "details"
            ? "Details"
            : state.step === "review"
              ? "Review"
              : "Result"
        }
        step={state.step === "details" ? 1 : state.step === "review" ? 2 : 3}
      />
      {state.step === "details" ? (
        <TransferDetailsForm
          defaultValues={state.details}
          focusTitle={state.focusTitle}
          onContinue={onContinue}
        />
      ) : state.step === "review" ? (
        <TransferReview
          details={state.details}
          onConfirm={onConfirm}
          onBack={onBack}
          isSubmitting={mutation.isPending}
          balanceAfter={state.balanceAfter}
        />
      ) : (
        <SendResult
          details={state.details}
          outcome={outcome}
          balanceAfter={state.balanceAfter}
          isRetrying={mutation.isPending}
          onRetry={retry}
          onChangeDetails={onBack}
        />
      )}
    </div>
  );
}
