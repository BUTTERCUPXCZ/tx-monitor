import type { FC, Ref } from "react";
import type { ButtonProps as AriaButtonProps } from "react-aria-components";
import { Tooltip } from "@/components/base/tooltip/tooltip";
import { Button } from "./button";

interface IconButtonProps extends Omit<AriaButtonProps, "children" | "className" | "aria-label"> {
    icon: FC<{ className?: string }>;
    /** The button's name, also shown as a tooltip. */
    label: string;
    ref?: Ref<HTMLButtonElement>;
    className?: string;
    color?: "primary" | "secondary" | "tertiary";
}

/** An icon-only Untitled UI button that always has a name and a tooltip. */
export const IconButton = ({ icon, label, color = "tertiary", ...props }: IconButtonProps) => (
    <Tooltip title={label}>
        <Button {...props} color={color} size="sm" iconLeading={icon} aria-label={label} />
    </Tooltip>
);
