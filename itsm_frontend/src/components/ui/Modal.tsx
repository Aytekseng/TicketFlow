import { ReactNode, useEffect } from "react";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faTimes, IconDefinition } from "@fortawesome/free-solid-svg-icons";
import { Button } from "./Button";

interface ModalProps {
    open: boolean;
    onClose: () => void;
    title: string;
    children?: ReactNode;
    footer?: ReactNode;
    size?: "sm" | "md";
}

/** Centered dialog with backdrop; closes on Escape or a click outside. */
export const Modal = ({ open, onClose, title, children, footer, size = "sm" }: ModalProps) => {
    useEffect(() => {
        if (!open) return;
        const onKey = (e: KeyboardEvent) => { if (e.key === "Escape") onClose(); };
        window.addEventListener("keydown", onKey);
        return () => window.removeEventListener("keydown", onKey);
    }, [open, onClose]);

    if (!open) return null;

    return (
        <div
            className="fixed inset-0 z-[80] flex items-center justify-center bg-black/50 backdrop-blur-sm p-4"
            onMouseDown={(e) => { if (e.target === e.currentTarget) onClose(); }}
        >
            <div role="dialog" aria-modal="true" aria-label={title}
                className={`bg-white p-8 rounded-3xl shadow-2xl w-full ${size === "sm" ? "max-w-sm" : "max-w-md"}`}>
                <div className="flex justify-between items-start gap-4 mb-4">
                    <h3 className="text-xl font-black text-gray-800">{title}</h3>
                    <button type="button" onClick={onClose} aria-label="Kapat" className="text-gray-400 hover:text-red-500">
                        <FontAwesomeIcon icon={faTimes} />
                    </button>
                </div>
                {children}
                {footer && <div className="flex gap-3 mt-8">{footer}</div>}
            </div>
        </div>
    );
};

interface ConfirmDialogProps {
    open: boolean;
    title: string;
    message: ReactNode;
    icon?: IconDefinition;
    confirmLabel?: string;
    cancelLabel?: string;
    loading?: boolean;
    onConfirm: () => void;
    onCancel: () => void;
}

/** Yes/no confirmation for destructive actions. */
export const ConfirmDialog = ({
    open, title, message, icon, confirmLabel = "Onayla", cancelLabel = "Vazgeç", loading, onConfirm, onCancel,
}: ConfirmDialogProps) => (
    <Modal
        open={open}
        onClose={onCancel}
        title={title}
        footer={
            <>
                <Button variant="secondary" fullWidth onClick={onCancel}>{cancelLabel}</Button>
                <Button variant="danger" fullWidth onClick={onConfirm} loading={loading}>{confirmLabel}</Button>
            </>
        }
    >
        {icon && (
            <div className="w-16 h-16 bg-red-100 rounded-2xl flex items-center justify-center mb-4 text-red-600">
                <FontAwesomeIcon icon={icon} size="2x" />
            </div>
        )}
        <div className="text-gray-500 font-medium">{message}</div>
    </Modal>
);
