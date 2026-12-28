// Untitled UI React dropdown (MIT), trimmed to the plain action menu TX Navigator uses.
import type { FC } from "react";
import type { MenuItemProps as AriaMenuItemProps, MenuProps as AriaMenuProps, PopoverProps as AriaPopoverProps } from "react-aria-components";
import { Menu as AriaMenu, MenuItem as AriaMenuItem, MenuTrigger as AriaMenuTrigger, Popover as AriaPopover } from "react-aria-components";
import { cx } from "@/utils/cx";

interface DropdownItemProps extends Omit<AriaMenuItemProps, "children" | "className"> {
    label: string;
    icon?: FC<{ className?: string }>;
}

const DropdownItem = ({ label, icon: Icon, ...props }: DropdownItemProps) => (
    <AriaMenuItem textValue={label} {...props} className="group block cursor-pointer px-1.5 py-px outline-hidden">
        {(state) => (
            <div
                className={cx(
                    "relative flex items-center rounded-md px-2.5 py-2 outline-focus-ring transition duration-100 ease-linear group-hover:bg-primary_hover",
                    state.isFocused && "bg-primary_hover",
                    state.isFocusVisible && "outline-2 -outline-offset-2",
                )}
            >
                {Icon && <Icon aria-hidden="true" className="mr-2 size-4 shrink-0 stroke-[2.25px] text-fg-quaternary" />}
                <span className={cx("grow truncate text-sm font-semibold text-secondary", state.isFocused && "text-secondary_hover")}>{label}</span>
            </div>
        )}
    </AriaMenuItem>
);

const DropdownMenu = <T extends object>(props: AriaMenuProps<T>) => (
    <AriaMenu {...props} className="h-min overflow-y-auto py-1 outline-hidden select-none" />
);

const DropdownPopover = ({ className, ...props }: Omit<AriaPopoverProps, "className"> & { className?: string }) => (
    <AriaPopover
        placement="bottom right"
        {...props}
        className={(state) =>
            cx(
                "w-62 origin-(--trigger-anchor-point) overflow-auto rounded-lg bg-primary shadow-lg ring-1 ring-secondary_alt will-change-transform",
                state.isEntering && "duration-150 ease-out animate-in fade-in placement-top:slide-in-from-bottom-0.5 placement-bottom:slide-in-from-top-0.5",
                state.isExiting && "duration-100 ease-in animate-out fade-out",
                className,
            )
        }
    />
);

export const Dropdown = {
    Root: AriaMenuTrigger,
    Popover: DropdownPopover,
    Menu: DropdownMenu,
    Item: DropdownItem,
};
