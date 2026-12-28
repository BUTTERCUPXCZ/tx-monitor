// Untitled UI avatar (MIT), trimmed to the initials variant.
import { cx } from "@/utils/cx";

export const Avatar = ({ initials, className }: { initials: string; className?: string }) => (
    <span aria-hidden="true" className={cx("inline-flex size-10 shrink-0 items-center justify-center rounded-full bg-tertiary text-sm font-semibold text-tertiary", className)}>
        {initials}
    </span>
);
