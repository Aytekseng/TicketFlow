import { ReactNode } from "react";
import { Link } from "react-router-dom";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faArrowLeft, IconDefinition } from "@fortawesome/free-solid-svg-icons";

interface PageHeaderProps {
    title: ReactNode;
    subtitle?: ReactNode;
    icon?: IconDefinition;
    /** Background class of the icon tile */
    iconColor?: string;
    backTo?: string;
    backLabel?: string;
    actions?: ReactNode;
}

export const PageHeader = ({ title, subtitle, icon, iconColor = "bg-blue-600", backTo, backLabel = "Geri Dön", actions }: PageHeaderProps) => (
    <div className="mb-8">
        {backTo && (
            <Link to={backTo} className="text-blue-600 font-bold flex items-center gap-2 hover:underline mb-4 w-max">
                <FontAwesomeIcon icon={faArrowLeft} />
                {backLabel}
            </Link>
        )}
        <div className="flex flex-wrap items-center gap-4">
            {icon && (
                <div className={`w-14 h-14 shrink-0 ${iconColor} rounded-2xl flex items-center justify-center text-white shadow-lg shadow-gray-200`}>
                    <FontAwesomeIcon icon={icon} size="xl" />
                </div>
            )}
            <div className="min-w-0 flex-1">
                <h1 className="text-2xl sm:text-3xl font-black text-gray-900 break-words">{title}</h1>
                {subtitle && <p className="text-gray-500 font-medium italic mt-1">{subtitle}</p>}
            </div>
            {actions && <div className="flex flex-wrap items-center gap-3">{actions}</div>}
        </div>
    </div>
);
