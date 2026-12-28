// Untitled UI featured icon (MIT), trimmed to the "modern" outline theme TX Navigator uses.
import type { FC } from "react";
import { cx, sortCx } from "@/utils/cx";

const sizes = sortCx({
    md: { root: "size-10 rounded-full", icon: "size-5" },
    lg: { root: "size-12 rounded-full", icon: "size-6" },
});

interface FeaturedIconProps {
    icon: FC<{ className?: string }>;
    size?: keyof typeof sizes;
    className?: string;
}

export const FeaturedIcon = ({ icon: Icon, size = "md", className }: FeaturedIconProps) => (
    <span
        aria-hidden="true"
        className={cx("flex shrink-0 items-center justify-center bg-primary text-fg-brand-primary shadow-xs ring-1 ring-primary ring-inset", sizes[size].root, className)}
    >
        <Icon className={sizes[size].icon} />
    </span>
);
