export type ButtonVariant = "primary" | "dark" | "secondary" | "danger" | "dangerSoft";
export type ButtonSize = "sm" | "md" | "lg";

const VARIANTS: Record<ButtonVariant, string> = {
    primary: "bg-blue-600 text-white hover:bg-blue-700 shadow-lg shadow-blue-200",
    dark: "bg-gray-900 text-white hover:bg-black shadow-lg shadow-gray-200",
    secondary: "bg-gray-100 text-gray-700 hover:bg-gray-200",
    danger: "bg-red-600 text-white hover:bg-red-700 shadow-lg shadow-red-200",
    dangerSoft: "bg-red-50 text-red-600 border border-red-100 hover:bg-red-100",
};

const SIZES: Record<ButtonSize, string> = {
    sm: "px-4 py-2 text-sm rounded-xl",
    md: "px-5 py-3 rounded-xl",
    lg: "px-10 py-4 rounded-2xl font-black",
};

export const buttonClass = (variant: ButtonVariant, size: ButtonSize, fullWidth?: boolean) =>
    `inline-flex items-center justify-center gap-2 font-bold transition-all disabled:opacity-60 disabled:cursor-not-allowed ${VARIANTS[variant]} ${SIZES[size]} ${fullWidth ? "w-full" : ""}`;
