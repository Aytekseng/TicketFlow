import { ReactNode } from "react";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { IconDefinition } from "@fortawesome/free-solid-svg-icons";

interface FormFieldProps {
    label: string;
    icon?: IconDefinition;
    iconColor?: string;
    required?: boolean;
    hint?: ReactNode;
    className?: string;
    children: ReactNode;
}

/** Label + control + optional hint, the layout every form uses. */
export const FormField = ({ label, icon, iconColor = "text-gray-400", required, hint, className = "", children }: FormFieldProps) => (
    <div className={`space-y-2 ${className}`}>
        <label className="text-sm font-black text-gray-700 flex items-center gap-2 uppercase tracking-wide">
            {icon && <FontAwesomeIcon icon={icon} className={iconColor} />}
            {label}
            {required && <span className="text-red-500">*</span>}
        </label>
        {children}
        {hint && <p className="text-xs text-gray-400 font-medium">{hint}</p>}
    </div>
);
