// Untitled UI's input styles on a native input, the same adapter as TX LogiNet's.
import type { ComponentProps, FC } from "react";
import { cx } from "@/utils/cx";

const FIELD_STYLES =
    "w-full min-w-0 rounded-full bg-primary px-4 py-2 text-md text-primary shadow-xs ring-1 ring-primary ring-inset outline-hidden transition-shadow duration-100 ease-linear placeholder:text-placeholder focus:ring-2 focus:ring-brand disabled:cursor-not-allowed disabled:bg-secondary disabled:text-secondary aria-invalid:ring-error_subtle aria-invalid:focus:ring-2 aria-invalid:focus:ring-error";

interface InputProps extends ComponentProps<"input"> {
    /** Decorative icon inside the field, before the text. */
    icon?: FC<{ className?: string }>;
}

export const Input = ({ icon: Icon, className, ...props }: InputProps) => (
    <span className="relative block">
        {Icon && <Icon aria-hidden="true" className="pointer-events-none absolute top-1/2 left-3.5 size-5 -translate-y-1/2 text-fg-quaternary" />}
        <input {...props} className={cx(FIELD_STYLES, Icon && "pl-11", className)} />
    </span>
);
