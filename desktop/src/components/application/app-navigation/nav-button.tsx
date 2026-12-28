// Untitled UI's sidebar item (MIT) as a quiet line of text, as a button: here the
// items act on the page instead of opening another one.
import type { FC, ReactNode } from "react";
import { Button as AriaButton } from "react-aria-components";
import { cx } from "@/utils/cx";

interface NavButtonProps {
    icon?: FC<{ className?: string }>;
    /** Second line under the label. */
    detail?: ReactNode;
    /** Shown at the end, unless it is zero. */
    count?: number;
    current?: boolean;
    onPress: () => void;
    className?: string;
    children: ReactNode;
}

export const NavButton = ({ icon: Icon, detail, count = 0, current, onPress, className, children }: NavButtonProps) => (
    <AriaButton
        onPress={onPress}
        aria-current={current ? "page" : undefined}
        className={cx(
            "group/item relative flex min-h-9 w-full items-center rounded-lg px-3 py-2 text-left outline-focus-ring transition duration-100 ease-linear select-none hover:bg-primary_hover focus-visible:z-10 focus-visible:outline-2 focus-visible:-outline-offset-2",
            current && "bg-secondary_hover hover:bg-secondary_hover",
            className,
        )}
    >
        {Icon && <Icon aria-hidden="true" className={cx("mr-3 size-5 shrink-0 text-fg-quaternary transition-inherit-all group-hover/item:text-fg-quaternary_hover", current && "text-fg-secondary group-hover/item:text-fg-secondary")} />}
        <span className="min-w-0 flex-1">
            <span className={cx("block truncate text-sm text-tertiary group-hover/item:text-primary", current && "font-medium text-primary")}>{children}</span>
            {detail && <span className="mt-0.5 block truncate text-sm text-tertiary">{detail}</span>}
        </span>
        {count > 0 && <span className="ml-3 text-xs text-tertiary tabular-nums">{count.toLocaleString("en")}<span className="sr-only"> open</span></span>}
    </AriaButton>
);
