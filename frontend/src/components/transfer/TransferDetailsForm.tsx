import { CURRENCY_SYMBOL } from "@/api/types";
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
import {
  Field,
  FieldDescription,
  FieldError,
  FieldGroup,
  FieldLabel,
} from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import {
  InputGroup,
  InputGroupAddon,
  InputGroupInput,
  InputGroupText,
} from "@/components/ui/input-group";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import useBalances from "@/hooks/useBalances";
import { formatMoney, toMinorUnits } from "@/lib/money";
import { transferSchema, type TransferValues } from "@/schemas/transfer";
import { zodResolver } from "@hookform/resolvers/zod";
import { Info } from "lucide-react";
import { useEffect, useRef } from "react";
import { Controller, useForm, useWatch } from "react-hook-form";
import { Link } from "react-router-dom";

type TransferDetailsFormProps = {
  defaultValues?: TransferValues;
  onContinue: (values: TransferValues) => void;
  focusTitle?: boolean;
};

export default function TransferDetailsForm({
  defaultValues,
  onContinue,
  focusTitle,
}: TransferDetailsFormProps) {
  const {
    register,
    control,
    handleSubmit,
    setError,
    formState: { errors },
  } = useForm<TransferValues>({
    resolver: zodResolver(transferSchema),
    defaultValues: defaultValues ?? {
      recipientEmail: "",
      amount: "",
      description: "",
    },
  });
  const balances = useBalances();
  const currency = useWatch({ control, name: "currency" });
  const description = useWatch({ control, name: "description" });
  const detailsTitleRef = useRef<HTMLHeadingElement>(null);

  useEffect(() => {
    if (focusTitle) {
      detailsTitleRef.current?.focus();
    }
  }, [focusTitle]);

  function onSubmit(values: TransferValues) {
    const balance = balances.data?.find((b) => b.currency === values.currency);
    if (
      balance &&
      toMinorUnits(values.amount, values.currency) >
        toMinorUnits(balance.amount, balance.currency)
    ) {
      setError("amount", {
        message: `More than your ${values.currency} balance`,
      });
      return;
    }
    onContinue(values);
  }

  return (
    <form noValidate onSubmit={handleSubmit(onSubmit)}>
      <Card>
        <CardHeader>
          <CardTitle>
            <h1 tabIndex={-1} ref={detailsTitleRef} className="outline-none">
              Send money
            </h1>
          </CardTitle>
          <CardDescription>
            Money moves instantly between Wallet &amp; Ledger users.
          </CardDescription>
        </CardHeader>
        <CardContent>
          <FieldGroup className="gap-5">
            <Controller
              name="currency"
              control={control}
              render={({ field, fieldState }) => (
                <Field data-invalid={fieldState.invalid}>
                  <FieldLabel htmlFor="tr-currency">From</FieldLabel>
                  <Select
                    value={field.value ?? ""}
                    onValueChange={field.onChange}
                    disabled={!balances.data?.length}
                  >
                    <SelectTrigger
                      id="tr-currency"
                      aria-invalid={fieldState.invalid}
                      onBlur={field.onBlur}
                    >
                      <SelectValue
                        placeholder={
                          balances.isPending
                            ? "Loading balances…"
                            : "Choose a currency"
                        }
                      />
                    </SelectTrigger>
                    <SelectContent>
                      {balances.data?.map((balance) => (
                        <SelectItem
                          key={balance.currency}
                          value={balance.currency}
                        >
                          {`${balance.currency} · ${formatMoney(balance.amount, balance.currency)} available`}
                        </SelectItem>
                      ))}
                    </SelectContent>
                  </Select>
                  {balances.error && balances.data === undefined ? (
                    <FieldDescription>
                      Couldn't load your balances
                    </FieldDescription>
                  ) : (
                    balances.data?.length === 0 && (
                      <FieldDescription>
                        You have no balances yet
                      </FieldDescription>
                    )
                  )}
                  <FieldError errors={[fieldState.error]} />
                </Field>
              )}
            />

            <Field data-invalid={!!errors.recipientEmail}>
              <FieldLabel htmlFor="tr-email">To</FieldLabel>
              <Input
                id="tr-email"
                type="email"
                autoComplete="email"
                aria-invalid={!!errors.recipientEmail}
                {...register("recipientEmail")}
              />
              <FieldDescription>
                They need an account in the same currency.
              </FieldDescription>
              <FieldError errors={[errors.recipientEmail]} />
            </Field>

            <Field data-invalid={!!errors.amount}>
              <FieldLabel htmlFor="tr-amount">Amount</FieldLabel>
              <InputGroup>
                <InputGroupAddon>
                  <InputGroupText>
                    {currency ? CURRENCY_SYMBOL[currency] : ""}
                  </InputGroupText>
                </InputGroupAddon>
                <InputGroupInput
                  id="tr-amount"
                  inputMode="decimal"
                  placeholder="0.00"
                  autoComplete="off"
                  aria-invalid={!!errors.amount}
                  className="tabular-nums"
                  {...register("amount")}
                />
              </InputGroup>
              <FieldError errors={[errors.amount]} />
            </Field>

            <Field data-invalid={!!errors.description}>
              <FieldLabel htmlFor="tr-description">Description</FieldLabel>
              <Input
                id="tr-description"
                {...register("description")}
                maxLength={255}
                aria-invalid={!!errors.description}
              />
              <FieldDescription>
                {`${description?.length ?? 0} / 255 characters`}
              </FieldDescription>
              <FieldError errors={[errors.description]} />
            </Field>
            <Alert className="border-primary/30 bg-primary/6 px-4 py-3 *:[svg]:text-primary">
              <Info />
              <AlertTitle>Every transfer gets a reference</AlertTitle>
              <AlertDescription>
                Retrying never sends the money twice.
              </AlertDescription>
            </Alert>
          </FieldGroup>
        </CardContent>
        <CardFooter className="justify-end gap-2">
          <Button variant="outline" asChild>
            <Link to="/dashboard">Cancel</Link>
          </Button>
          <Button type="submit">Review transfer</Button>
        </CardFooter>
      </Card>
    </form>
  );
}
