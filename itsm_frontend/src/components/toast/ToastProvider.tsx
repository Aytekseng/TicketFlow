import { ReactNode, useCallback, useMemo, useRef, useState } from "react";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faCheckCircle, faExclamationCircle, faTimes } from "@fortawesome/free-solid-svg-icons";
import { ToastApi, ToastContext, ToastType } from "./toastContext";

interface Toast {
    id: number;
    type: ToastType;
    message: string;
}

const DURATION_MS = 4000;

export const ToastProvider = ({ children }: { children: ReactNode }) => {
    const [toasts, setToasts] = useState<Toast[]>([]);
    const nextId = useRef(0);

    const dismiss = useCallback((id: number) => {
        setToasts(list => list.filter(t => t.id !== id));
    }, []);

    const show = useCallback((type: ToastType, message: string) => {
        const id = ++nextId.current;
        setToasts(list => [...list, { id, type, message }]);
        window.setTimeout(() => dismiss(id), DURATION_MS);
    }, [dismiss]);

    const api = useMemo<ToastApi>(() => ({
        success: (message) => show("success", message),
        error: (message) => show("error", message),
    }), [show]);

    return (
        <ToastContext.Provider value={api}>
            {children}
            <div className="fixed top-4 right-4 z-[100] flex flex-col gap-3 w-[calc(100%-2rem)] max-w-sm" aria-live="polite">
                {toasts.map(t => (
                    <div
                        key={t.id}
                        role="status"
                        className={`px-5 py-4 rounded-2xl shadow-2xl flex items-start gap-3 text-white font-bold ${t.type === "success" ? "bg-green-600" : "bg-red-600"}`}
                    >
                        <FontAwesomeIcon icon={t.type === "success" ? faCheckCircle : faExclamationCircle} className="mt-1" />
                        <span className="flex-1">{t.message}</span>
                        <button type="button" onClick={() => dismiss(t.id)} aria-label="Kapat" className="opacity-70 hover:opacity-100">
                            <FontAwesomeIcon icon={faTimes} />
                        </button>
                    </div>
                ))}
            </div>
        </ToastContext.Provider>
    );
};
