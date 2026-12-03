import { ReactNode } from "react";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faExclamationTriangle, IconDefinition } from "@fortawesome/free-solid-svg-icons";

/** Loading text shown while a page fetches its data. */
export const Loading = ({ text = "Yükleniyor..." }: { text?: string }) => (
    <div className="flex justify-center items-center min-h-[50vh]">
        <div className="p-10 text-center font-black text-blue-600 animate-pulse italic text-lg">{text}</div>
    </div>
);

interface ErrorAlertProps {
    message: string;
    onRetry?: () => void;
    onClose?: () => void;
    className?: string;
}

/** Red banner for a failed request. */
export const ErrorAlert = ({ message, onRetry, onClose, className = "" }: ErrorAlertProps) => (
    <div role="alert" className={`p-4 bg-red-50 text-red-700 rounded-2xl border border-red-100 font-bold flex items-center gap-3 ${className}`}>
        <FontAwesomeIcon icon={faExclamationTriangle} />
        <span className="flex-1">{message}</span>
        {onRetry && (
            <button type="button" onClick={onRetry} className="text-sm px-3 py-1 bg-red-100 rounded-lg hover:bg-red-200">Tekrar Dene</button>
        )}
        {onClose && (
            <button type="button" onClick={onClose} className="text-sm opacity-60 hover:opacity-100">Kapat</button>
        )}
    </div>
);

/** Yellow banner for a warning that does not block the action. */
export const WarningAlert = ({ children, className = "" }: { children: ReactNode; className?: string }) => (
    <div role="note" className={`p-4 bg-amber-50 text-amber-800 rounded-2xl border border-amber-200 font-bold flex items-center gap-3 ${className}`}>
        <FontAwesomeIcon icon={faExclamationTriangle} />
        <span className="flex-1">{children}</span>
    </div>
);

/** Full-page error used when a page cannot show anything without its data. */
export const PageError = ({ message, onRetry }: { message: string; onRetry?: () => void }) => (
    <div className="max-w-3xl mx-auto mt-10">
        <ErrorAlert message={message} onRetry={onRetry} />
    </div>
);

interface EmptyStateProps {
    icon: IconDefinition;
    title: string;
    description?: ReactNode;
    action?: ReactNode;
}

export const EmptyState = ({ icon, title, description, action }: EmptyStateProps) => (
    <div className="bg-white rounded-[2.5rem] p-10 sm:p-20 border border-gray-100 shadow-sm flex flex-col items-center text-center">
        <div className="w-20 h-20 bg-gray-50 rounded-full flex items-center justify-center mb-6 text-gray-300">
            <FontAwesomeIcon icon={icon} size="2x" />
        </div>
        <h2 className="text-2xl font-black text-gray-800 mb-2">{title}</h2>
        {description && <p className="text-gray-500 font-medium max-w-sm">{description}</p>}
        {action && <div className="mt-6">{action}</div>}
    </div>
);
