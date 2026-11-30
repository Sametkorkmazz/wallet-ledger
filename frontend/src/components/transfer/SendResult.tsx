import type { TransactionStatus } from "@/api/types";
import StatusBadge from "@/components/transactions/StatusBadge";
import { Alert, AlertDescription } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import {
  Card,
  CardAction,
  CardContent,
  CardDescription,
  CardFooter,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { formatMoney } from "@/lib/money";
import type { TransferValues } from "@/schemas/transfer";
import { cn } from "cn";
import { CircleAlert, CircleCheck, Loader2, RefreshCw } from "lucide-react";
import {
  useEffect,
  useEffectEvent,
  useRef,
  useState,
  type ReactNode,
} from "react";
import { Link } from "react-router-dom";

type SendResultProps = {
  details: TransferValues;
  outcome: Outcome;
  balanceAfter?: string;
  isRetrying: boolean;
  onRetry: () => void;
  onChangeDetails: () => void;
};

export type Outcome = "completed" | "pending" | "failed";

const AUTO_CHECK_MS = 3000;
const MAX_AUTO_CHECKS = 5;

const RESULT: Record<
  Outcome,
  { icon: ReactNode; className: string; badge?: TransactionStatus }
> = {
  completed: {
    icon: <CircleCheck className="size-5" />,
    className: "bg-success/12 text-success",
  },
  pending: {
    icon: <Loader2 className="size-5 animate-spin" />,
    className: "bg-warning/12 text-warning",
    badge: "PENDING",
  },
  failed: {
    icon: <CircleAlert className="size-5" />,
    className: "bg-danger/12 text-danger",
    badge: "FAILED",
  },
};

export default function SendResult({
  details,
  outcome,
  balanceAfter,
  isRetrying,
  onRetry,
  onChangeDetails,
}: SendResultProps) {
  const [autoChecks, setAutoChecks] = useState(0);
  const retry = useEffectEvent(onRetry);
  const titleRef = useRef<HTMLHeadingElement>(null);

  useEffect(() => {
    titleRef.current?.focus();
  }, [outcome]);

  useEffect(() => {
    if (outcome !== "pending" || isRetrying || autoChecks >= MAX_AUTO_CHECKS)
      return;
    const id = setTimeout(() => {
      setAutoChecks((n) => n + 1);
      retry();
    }, AUTO_CHECK_MS);
    return () => clearTimeout(id);
  }, [outcome, isRetrying, autoChecks]);

  const badge = RESULT[outcome].badge;
  return (
    <Card>
      <CardHeader>
        <span
          className={cn(
            "flex size-10 items-center justify-center rounded-full",
            RESULT[outcome].className,
          )}
        >
          {RESULT[outcome].icon}
        </span>
        {badge && (
          <CardAction>
            <StatusBadge status={badge} />
          </CardAction>
        )}
      </CardHeader>
      <CardHeader>
        <CardTitle>
          <h1 className="outline-none" tabIndex={-1} ref={titleRef}>
            {outcome === "completed"
              ? `${formatMoney(details.amount, details.currency)} sent to ${details.recipientEmail}`
              : outcome === "pending"
                ? "Still processing"
                : "Transfer failed"}
          </h1>
        </CardTitle>
        <CardDescription>
          {outcome === "completed" && balanceAfter !== undefined
            ? `Your new ${details.currency} balance is ${formatMoney(balanceAfter, details.currency)}`
            : outcome === "pending" && autoChecks < 5
              ? "No reply from the server yet. Your money is not lost and you don't need to send it again. This page checks every few seconds."
              : "Still no reply. Your money is safe. Check again later or look for it in your history."}
        </CardDescription>
      </CardHeader>
      {outcome === "failed" && (
        <CardContent>
          <Alert variant="destructive">
            <AlertDescription>
              Nothing was taken from your account.
            </AlertDescription>
          </Alert>
        </CardContent>
      )}
      <CardFooter className="justify-end gap-2">
        {outcome === "completed" ? (
          <>
            <Button asChild>
              <Link to="/dashboard">Back to dashboard</Link>
            </Button>
            <Button asChild variant="outline">
              <Link to="/transactions">View in history</Link>
            </Button>
          </>
        ) : outcome === "pending" ? (
          <>
            {autoChecks >= 5 && (
              <Button asChild variant="outline">
                <Link to="/transactions">View in history</Link>
              </Button>
            )}
            <Button disabled={isRetrying} variant="outline" onClick={onRetry}>
              <RefreshCw className={cn(isRetrying && "animate-spin")} />
              Check status now
            </Button>
          </>
        ) : (
          <>
            <Button onClick={onChangeDetails}>Change details</Button>
            <Button asChild variant="outline">
              <Link to="/dashboard">Cancel</Link>
            </Button>
          </>
        )}
      </CardFooter>
    </Card>
  );
}
