// Untitled UI React badges (MIT), trimmed to the variants TX Navigator uses.
import type { FC, ReactNode } from "react";
import { cx, sortCx } from "@/utils/cx";

const colors = sortCx({
    gray: { root: "bg-utility-neutral-50 text-utility-neutral-700 ring-utility-neutral-200", addon: "text-utility-neutral-500" },
    brand: { root: "bg-utility-brand-50 text-utility-brand-700 ring-utility-brand-200", addon: "text-utility-brand-500" },
    error: { root: "bg-utility-red-50 text-utility-red-700 ring-utility-red-200", addon: "text-utility-red-500" },
    warning: { root: "bg-utility-yellow-50 text-utility-yellow-700 ring-utility-yellow-200", addon: "text-utility-yellow-500" },
    success: { root: "bg-utility-green-50 text-utility-green-700 ring-utility-green-200", addon: "text-utility-green-500" },
    sky: { root: "bg-utility-sky-50 text-utility-sky-700 ring-utility-sky-200", addon: "text-utility-sky-500" },
});

const types = sortCx({
    "pill-color": { root: "rounded-md", sm: "px-2 py-0.5 text-xs", md: "px-2.5 py-0.5 text-sm" },
    color: { root: "rounded-md", sm: "px-1.5 py-0.5 text-xs", md: "px-2 py-0.5 text-sm" },
});

export type BadgeColor = keyof typeof colors;

interface BadgeProps {
    type?: keyof typeof types;
    size?: "sm" | "md";
    color?: BadgeColor;
    /** Shown before the text. */
    icon?: FC<{ className?: string }>;
    /** The colour of a dot before the text. */
    dot?: string;
    children: ReactNode;
    className?: string;
}

export const Badge = ({ type = "pill-color", size = "sm", color = "gray", icon: Icon, dot, children, className }: BadgeProps) => (
    <span
        className={cx(
            "flex size-max items-center gap-1 font-medium whitespace-nowrap ring-1 ring-inset",
            types[type].root,
            types[type][size],
            colors[color].root,
            className,
        )}
    >
        {Icon && <Icon aria-hidden="true" className={cx("size-3 stroke-3", colors[color].addon)} />}
        {dot && <span aria-hidden="true" className="size-1.5 shrink-0 rounded-full" style={{ background: dot }} />}
        {children}
    </span>
);
