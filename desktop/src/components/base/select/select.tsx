// Untitled UI's select (MIT) on React Aria, the same adapter as TX LogiNet's. Options are plain strings.
import { Check, ChevronDown } from "@untitledui/icons";
import { Button as AriaButton, ListBox, ListBoxItem, Select as AriaSelect, SelectValue as AriaSelectValue } from "react-aria-components";
import { cx } from "@/utils/cx";
import { Popover } from "./popover";

interface SelectProps {
    value: string;
    onValueChange: (value: string) => void;
    options: readonly string[];
    placeholder?: string;
    isDisabled?: boolean;
    isInvalid?: boolean;
    className?: string;
    "aria-labelledby": string;
    "aria-describedby"?: string;
}

export const Select = ({ value, onValueChange, options, placeholder = "Select…", isDisabled, isInvalid, className, ...aria }: SelectProps) => (
    <AriaSelect
        {...aria}
        value={value || null}
        onChange={(key) => key !== null && onValueChange(String(key))}
        isDisabled={isDisabled}
        isInvalid={isInvalid}
        validationBehavior="aria"
    >
        <AriaButton
            className={(state) =>
                cx(
                    "flex w-full items-center gap-2 rounded-full bg-primary px-4 py-2 text-left text-md shadow-xs ring-1 ring-primary outline-hidden transition duration-100 ease-linear ring-inset",
                    className,
                    isInvalid && "ring-error_subtle",
                    (state.isFocusVisible || state.isPressed) && "ring-2 ring-brand",
                    state.isDisabled && "cursor-not-allowed bg-secondary",
                )
            }
        >
            <AriaSelectValue className="min-w-0 flex-1 truncate text-primary data-placeholder:text-placeholder">
                {({ selectedText, isPlaceholder }) => (isPlaceholder ? placeholder : selectedText)}
            </AriaSelectValue>
            <ChevronDown aria-hidden="true" className="size-4 shrink-0 stroke-[2.25px] text-fg-quaternary" />
        </AriaButton>
        <Popover size="md">
            <ListBox className="size-full outline-hidden">
                {options.map((option) => (
                    <ListBoxItem key={option} id={option} textValue={option} className="px-1.5 py-px outline-hidden">
                        {(state) => (
                            <span
                                className={cx(
                                    "flex cursor-pointer items-center gap-2 rounded-md p-2 pr-2.5 text-md font-medium text-primary select-none",
                                    (state.isFocused || state.isHovered || state.isSelected) && "bg-primary_hover",
                                    state.isFocusVisible && "ring-2 ring-focus-ring ring-inset",
                                )}
                            >
                                <span className="truncate">{option}</span>
                                {state.isSelected && <Check aria-hidden="true" className="ml-auto size-5 text-fg-brand-primary" />}
                            </span>
                        )}
                    </ListBoxItem>
                ))}
            </ListBox>
        </Popover>
    </AriaSelect>
);
