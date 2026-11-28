import { Progress } from "@/components/ui/progress";

const TOTAL_STEPS = 3;

export default function TransferProgress({
  label,
  step,
}: {
  label: string;
  step: number;
}) {
  return (
    <div className="flex flex-col gap-2">
      <div className="flex justify-between text-sm">
        <span className="font-medium">{label}</span>
        <span className="text-muted-foreground">
          Step {step} of {TOTAL_STEPS}
        </span>
      </div>
      <Progress
        value={Math.round((step / TOTAL_STEPS) * 100)}
        aria-label="Transfer progress"
      />
    </div>
  );
}
