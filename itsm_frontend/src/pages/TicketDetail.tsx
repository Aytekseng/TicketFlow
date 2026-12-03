import { useEffect, useState, useCallback } from "react";
import { useParams } from "react-router-dom";
import { faBan, faEdit, faTicketAlt } from "@fortawesome/free-solid-svg-icons";
import api, { getErrorMessage } from "../api/axiosInstance";
import TicketWorklogs from "../components/ticket/TicketWorklogs";
import TicketAttachments from "../components/ticket/TicketAttachments";
import TicketComments from "../components/ticket/TicketComments";
import { isAdmin as hasAdminRole, isStaff as hasStaffRole } from "../auth/roles";
import { getCurrentUserId } from "../auth/currentUser";
import { formatDateTime, isCancellable, isFinalStatus, statusLabel } from "../utils/ticketStatus";
import { ApiResponse, Ticket } from "../types";
import { PageHeader } from "../components/ui/PageHeader";
import { Button, LinkButton } from "../components/ui/Button";
import { PriorityBadge, SlaBreachedBadge, TicketStatusBadge } from "../components/ui/Badge";
import { ConfirmDialog } from "../components/ui/Modal";
import { ErrorAlert, Loading, PageError, WarningAlert } from "../components/ui/Feedback";

const InfoItem = ({ label, value }: { label: string; value: string }) => (
    <div>
        <div className="text-xs font-black text-gray-400 uppercase tracking-wider">{label}</div>
        <div className="font-bold text-gray-800">{value}</div>
    </div>
);

const TicketDetail = () => {
    const { uuid } = useParams<{ uuid: string }>();
    const [ticket, setTicket] = useState<Ticket | null>(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [isCancelModalOpen, setIsCancelModalOpen] = useState(false);
    const [isCancelling, setIsCancelling] = useState(false);

    const isStaff = hasStaffRole();
    const isAdmin = hasAdminRole();
    const currentUserId = getCurrentUserId();

    const fetchTicketData = useCallback(() =>
        api.get<ApiResponse<Ticket>>(`/tickets/${uuid}`)
            .then(res => setTicket(res.data.data))
            .catch(err => setError(getErrorMessage(err, "Bilet bulunamadı!")))
            .finally(() => setLoading(false)),
    [uuid]);

    useEffect(() => {
        if (uuid) fetchTicketData();
    }, [uuid, fetchTicketData]);

    const confirmCancel = async () => {
        setIsCancelling(true);
        try {
            const res = await api.put<ApiResponse<Ticket>>(`/tickets/${uuid}/cancel`);
            setTicket(res.data.data);
            setError(null);
        } catch (err) {
            setError(getErrorMessage(err, "Bilet iptal edilemedi."));
        } finally {
            setIsCancelling(false);
            setIsCancelModalOpen(false);
        }
    };

    if (loading) return <Loading text="Bilet yükleniyor..." />;
    if (!ticket || !uuid) return <PageError message={error || "Bilet bulunamadı!"} />;

    const isOwner = currentUserId !== null && ticket.createdBy?.id === currentUserId;
    const readOnly = isFinalStatus(ticket.status);
    const canEdit = !readOnly;
    // Same rule as the backend: the ticket owner or an admin may cancel an open ticket
    const canCancel = isCancellable(ticket.status) && (isOwner || isAdmin);

    return (
        <div className="max-w-5xl mx-auto">
            <PageHeader
                backTo="/"
                backLabel="Dashboard'a Dön"
                icon={faTicketAlt}
                title={ticket.title}
                subtitle={<span className="font-mono not-italic">Bilet No: #{ticket.uuid.substring(0, 8)}</span>}
                actions={
                    <>
                        {canEdit && (
                            <LinkButton to={`/tickets/update/${uuid}`} variant="secondary" size="sm" icon={faEdit}>Düzenle</LinkButton>
                        )}
                        {canCancel && (
                            <Button variant="dangerSoft" size="sm" icon={faBan} onClick={() => setIsCancelModalOpen(true)}>İptal Et</Button>
                        )}
                    </>
                }
            />

            {error && <ErrorAlert message={error} onClose={() => setError(null)} className="mb-4" />}

            <div className="bg-white p-6 rounded-2xl shadow-sm border border-gray-100">
                <div className="flex flex-wrap gap-3 mb-4">
                    <TicketStatusBadge value={ticket.status} prefix="Durum: " />
                    <PriorityBadge value={ticket.priority} prefix="Öncelik: " />
                    {ticket.slaBreached && <SlaBreachedBadge size="sm" />}
                </div>
                {ticket.product?.outOfWarranty && (
                    <WarningAlert className="mb-4">
                        Garanti Dışı - Ücretlendirilebilir İşlem: "{ticket.product.name}" ürününün garanti süresi dolmuş.
                    </WarningAlert>
                )}
                <p className="text-gray-700 font-medium leading-relaxed whitespace-pre-line break-words">
                    {ticket.description}
                </p>
                <div className="mt-6 pt-4 border-t border-gray-50 grid grid-cols-1 sm:grid-cols-3 gap-4 text-sm">
                    <InfoItem label="Açan" value={ticket.createdBy?.fullName || "Bilinmiyor"} />
                    <InfoItem label="Açılış Tarihi" value={formatDateTime(ticket.createdAt)} />
                    <InfoItem label="Atanan Uzman" value={ticket.assignedTo?.fullName || "Havuzda (atanmadı)"} />
                    <InfoItem label="SLA Hedefi" value={formatDateTime(ticket.slaTargetDate ?? undefined)} />
                    <InfoItem label="Çözülme Tarihi" value={formatDateTime(ticket.resolvedAt ?? undefined)} />
                    <InfoItem
                        label="İlgili Ürün"
                        value={ticket.product ? `${ticket.product.name} (${ticket.product.serialNumber})` : "Ürün yok"}
                    />
                </div>
            </div>

            {readOnly && (
                <p className="mt-6 text-sm text-gray-500 font-medium">
                    Bu bilet "{statusLabel(ticket.status)}" durumunda; yeni yorum, dosya veya efor eklenemez.
                </p>
            )}

            <TicketAttachments ticketUuid={uuid} isAdmin={isAdmin} readOnly={readOnly} />

            <TicketComments ticketUuid={uuid} isStaff={isStaff} isAdmin={isAdmin} currentUserId={currentUserId} readOnly={readOnly} />

            {/* Worklogs are internal: the backend only serves them to support staff */}
            {isStaff && <TicketWorklogs ticketUuid={uuid} isStaff={isStaff} readOnly={readOnly} />}

            <ConfirmDialog
                open={isCancelModalOpen}
                title="Bilet iptal edilsin mi?"
                message="İptal edilen bilet kayıtlarda kalır ama artık üzerinde işlem yapılamaz."
                icon={faBan}
                confirmLabel="İptal Et"
                loading={isCancelling}
                onConfirm={confirmCancel}
                onCancel={() => setIsCancelModalOpen(false)}
            />
        </div>
    );
};

export default TicketDetail;
