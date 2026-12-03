import { ButtonHTMLAttributes, ReactNode } from "react";
import { Link, LinkProps } from "react-router-dom";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { IconDefinition } from "@fortawesome/free-solid-svg-icons";
import { buttonClass, ButtonSize, ButtonVariant } from "./buttonClass";

interface CommonProps {
    variant?: ButtonVariant;
    size?: ButtonSize;
    icon?: IconDefinition;
    fullWidth?: boolean;
    children?: ReactNode;
}

type ButtonProps = CommonProps & ButtonHTMLAttributes<HTMLButtonElement> & {
    loading?: boolean;
    loadingText?: string;
};

export const Button = ({
    variant = "primary", size = "md", icon, fullWidth, loading, loadingText,
    children, className = "", disabled, type = "button", ...rest
}: ButtonProps) => (
    <button
        type={type}
        disabled={disabled || loading}
        className={`${buttonClass(variant, size, fullWidth)} ${className}`}
        {...rest}
    >
        {loading ? (
            <span className="animate-pulse">{loadingText ?? "İşleniyor..."}</span>
        ) : (
            <>
                {icon && <FontAwesomeIcon icon={icon} />}
                {children}
            </>
        )}
    </button>
);

type LinkButtonProps = CommonProps & LinkProps;

/** Router link styled as a button. */
export const LinkButton = ({
    variant = "primary", size = "md", icon, fullWidth, children, className = "", ...rest
}: LinkButtonProps) => (
    <Link className={`${buttonClass(variant, size, fullWidth)} ${className}`} {...rest}>
        {icon && <FontAwesomeIcon icon={icon} />}
        {children}
    </Link>
);

interface IconButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
    icon: IconDefinition;
    label: string;
    tone?: "default" | "danger";
}

/** Small icon-only button; `label` is used as tooltip and accessible name. */
export const IconButton = ({ icon, label, tone = "default", className = "", type = "button", ...rest }: IconButtonProps) => (
    <button
        type={type}
        title={label}
        aria-label={label}
        className={`p-2 rounded-lg transition-colors ${tone === "danger" ? "text-red-400 hover:text-red-600" : "text-gray-400 hover:text-blue-600"} ${className}`}
        {...rest}
    >
        <FontAwesomeIcon icon={icon} size="sm" />
    </button>
);
