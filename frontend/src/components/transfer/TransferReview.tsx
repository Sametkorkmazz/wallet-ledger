import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardFooter,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { Separator } from "@/components/ui/separator";
import { formatMoney } from "@/lib/money";
import type { TransferValues } from "@/schemas/transfer";
import { Loader2, TriangleAlert } from "lucide-react";
import { useEffect, useRef } from "react";

type TransferReviewProps = {
  details: TransferValues;
  onBack: () => void;
  onConfirm: () => void;
  isSubmitting: boolean;
  balanceAfter?: string;
};
export default function TransferReview({
  details,
  onBack,
  onConfirm,
  isSubmitting,
  balanceAfter,
}: TransferReviewProps) {
  const titleRef = useRef<HTMLHeadingElement>(null);

  useEffect(() => {
    titleRef.current?.focus();
  }, []);

  return (
    <Card>
      <CardHeader>
        <CardTitle>
          <h1 tabIndex={-1} ref={titleRef} className="outline-none">
            Review transfer
          </h1>
        </CardTitle>
        <CardDescription>Check the details before you send.</CardDescription>
      </CardHeader>
      <CardContent className="flex flex-col gap-5">
        <div className="text-center">
          <p className="text-sm text-muted-foreground">You send</p>
          <p className="text-4xl font-bold tracking-tight tabular-nums">
            {formatMoney(details.amount, details.currency)}
          </p>
        </div>
        <Separator />
        {balanceAfter && (
          <>
            <dl className="grid grid-cols-[--spacing(35)_1fr] gap-x-4 gap-y-3 text-sm">
              <dt className="text-muted-foreground">From</dt>
              <dd className="font-medium">{details.currency} account</dd>

              <dt className="text-muted-foreground">To</dt>
              <dd className="font-medium">{details.recipientEmail}</dd>

              <dt className="text-muted-foreground">Balance after</dt>
              <dd className="font-medium tabular-nums">
                {balanceAfter && formatMoney(balanceAfter, details.currency)}
              </dd>

              <dt className="text-muted-foreground">Description</dt>
              <dd className="font-medium">{details.description}</dd>
            </dl>
          </>
        )}
        <Alert className="border-warning/35 bg-warning/8 px-4 py-3 *:[svg]:text-warning">
          <TriangleAlert />
          <AlertTitle>This can't be undone</AlertTitle>
          <AlertDescription>
            Once confirmed, only the recipient can send the money back.
          </AlertDescription>
        </Alert>
      </CardContent>
      <CardFooter className="justify-end gap-2">
        <Button onClick={onBack} disabled={isSubmitting} variant="outline">
          Back
        </Button>
        <Button onClick={onConfirm} disabled={isSubmitting}>
          Confirm and send {formatMoney(details.amount, details.currency)}
          {isSubmitting && <Loader2 className="animate-spin" />}
        </Button>
      </CardFooter>
    </Card>
  );
}
