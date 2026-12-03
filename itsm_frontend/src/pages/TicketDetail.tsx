import { useEffect, useState, useCallback } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import api, { getErrorMessage } from "../api/axiosInstance";
import { faBan, faEdit, faTicketAlt, faArrowLeft, faExclamationTriangle } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import TicketWorklogs from "./TicketWorklogs";
import TicketAttachments from "./TicketAttachments";
import TicketComments from "./TicketComments";
import { isAdmin as hasAdminRole, isStaff as hasStaffRole } from "../auth/roles";
import { getCurrentUserId } from "../auth/currentUser";
import { formatDateTime, isCancellable, isFinalStatus, statusColor, statusLabel } from "../utils/ticketStatus";

const PRIORITY_LABELS: Record<string, string> = { HIGH: "Yüksek", MEDIUM: "Orta", LOW: "Düşük" };

const TicketDetail = () => {
    const { uuid } = useParams();
    const navigate = useNavigate();
    const [ticket, setTicket] = useState<any>(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [isCancelModalOpen, setIsCancelModalOpen] = useState(false);
    const [isCancelling, setIsCancelling] = useState(false);

    const isStaff = hasStaffRole();
    const isAdmin = hasAdminRole();
    const currentUserId = getCurrentUserId();

    const fetchTicketData = useCallback(async () => {
        try {
            const ticketRes = await api.get(`/tickets/${uuid}`);
            setTicket(ticketRes.data.data);
        } catch (err) {
            setError(getErrorMessage(err, "Bilet bulunamadı!"));
        } finally {
            setLoading(false);
        }
    }, [uuid]);

    useEffect(() => {
        if (uuid) fetchTicketData();
    }, [uuid, fetchTicketData]);

    const confirmCancel = async () => {
        setIsCancelling(true);
        try {
            const res = await api.put(`/tickets/${uuid}/cancel`);
            setTicket(res.data.data);
            setError(null);
        } catch (err) {
            setError(getErrorMessage(err, "Bilet iptal edilemedi."));
        } finally {
            setIsCancelling(false);
            setIsCancelModalOpen(false);
        }
    };

    if (loading) return <div className="p-8 text-center font-bold text-blue-600 animate-pulse">Bilet yükleniyor...</div>;
    if (!ticket) return <div className="p-8 text-center text-red-500 font-bold">{error || "Bilet bulunamadı!"}</div>;

    const isOwner = currentUserId !== null && ticket.createdBy?.id === currentUserId;
    const canEdit = !isFinalStatus(ticket.status);
    // Same rule as the backend: the ticket owner or an admin may cancel an open ticket
    const canCancel = isCancellable(ticket.status) && (isOwner || isAdmin);

    return (
        <div className="max-w-5xl mx-auto p-8">
            <div className="flex flex-col gap-2">
                <Link to="/" className="text-blue-600 font-bold flex items-center gap-2 hover:underline w-max">
                    <FontAwesomeIcon icon={faArrowLeft} />
                    Dashboard'a Dön
                </Link>
                <div className="flex items-center gap-3">
                    <h1 className="text-3xl font-black text-gray-900 flex items-center gap-3">
                        <FontAwesomeIcon icon={faTicketAlt} className="text-blue-600" />
                        {ticket.title}
                    </h1>
                    {canEdit && (
                        <button
                            onClick={() => navigate(`/tickets/update/${uuid}`)}
                            className="p-2 text-gray-400 hover:text-blue-600 transition-colors"
                            title="Bileti Düzenle"
                        >
                            <FontAwesomeIcon icon={faEdit} size="sm" />
                        </button>
                    )}
                    {canCancel && (
                        <button
                            onClick={() => setIsCancelModalOpen(true)}
                            className="ml-auto flex items-center gap-2 px-4 py-2 bg-red-50 text-red-600 rounded-xl font-bold border border-red-100 hover:bg-red-100 transition-colors text-sm"
                        >
                            <FontAwesomeIcon icon={faBan} />
                            İptal Et
                        </button>
                    )}
                </div>
                <p className="text-gray-500 font-mono font-medium">Bilet No: #{ticket.uuid.substring(0, 8)}</p>
            </div>

            {error && (
                <div className="mt-4 p-4 bg-red-50 text-red-700 rounded-2xl border border-red-100 font-bold flex items-center gap-3">
                    <FontAwesomeIcon icon={faExclamationTriangle} />
                    {error}
                </div>
            )}

            <div className="mt-6 bg-white p-6 rounded-2xl shadow-sm border border-gray-100">
                <div className="flex flex-wrap gap-3 mb-4">
                    <span className={`px-3 py-1 text-xs font-black uppercase tracking-wider rounded-full border ${statusColor(ticket.status)}`}>
                        Durum: {statusLabel(ticket.status)}
                    </span>
                    <span className="px-3 py-1 bg-red-50 text-red-700 text-xs font-black uppercase tracking-wider rounded-full border border-red-200">
                        Öncelik: {PRIORITY_LABELS[ticket.priority] || ticket.priority}
                    </span>
                </div>
                <p className="text-gray-700 font-medium leading-relaxed whitespace-pre-line">
                    {ticket.description}
                </p>
                <div className="mt-6 pt-4 border-t border-gray-50 grid grid-cols-1 sm:grid-cols-3 gap-4 text-sm">
                    <div>
                        <div className="text-xs font-black text-gray-400 uppercase tracking-wider">Açan</div>
                        <div className="font-bold text-gray-800">{ticket.createdBy?.fullName || "Bilinmiyor"}</div>
                    </div>
                    <div>
                        <div className="text-xs font-black text-gray-400 uppercase tracking-wider">Açılış Tarihi</div>
                        <div className="font-bold text-gray-800">{formatDateTime(ticket.createdAt)}</div>
                    </div>
                    <div>
                        <div className="text-xs font-black text-gray-400 uppercase tracking-wider">Atanan Uzman</div>
                        <div className="font-bold text-gray-800">{ticket.assignedTo?.fullName || "Havuzda (atanmadı)"}</div>
                    </div>
                </div>
            </div>

            <TicketAttachments ticketUuid={uuid!} isAdmin={isAdmin} />

            <TicketComments ticketUuid={uuid!} isStaff={isStaff} isAdmin={isAdmin} currentUserId={currentUserId} />

            {/* Worklogs are internal: the backend only serves them to support staff */}
            {isStaff && <TicketWorklogs ticketUuid={uuid!} isStaff={isStaff} />}

            {/* Cancel confirmation */}
            {isCancelModalOpen && (
                <div className="fixed inset-0 z-[70] flex items-center justify-center bg-black/50 backdrop-blur-sm p-4">
                    <div className="bg-white p-8 rounded-3xl shadow-2xl max-w-sm w-full">
                        <div className="w-16 h-16 bg-red-100 rounded-2xl flex items-center justify-center mb-6 text-red-600">
                            <FontAwesomeIcon icon={faBan} size="2x" />
                        </div>
                        <h3 className="text-xl font-black text-gray-800 mb-2">Bilet iptal edilsin mi?</h3>
                        <p className="text-gray-500 mb-8 font-medium">İptal edilen bilet kayıtlarda kalır ama artık üzerinde işlem yapılamaz.</p>
                        <div className="flex gap-3">
                            <button
                                onClick={() => setIsCancelModalOpen(false)}
                                className="flex-1 py-3 bg-gray-100 text-gray-700 rounded-xl font-bold hover:bg-gray-200 transition-colors"
                            >
                                Vazgeç
                            </button>
                            <button
                                onClick={confirmCancel}
                                disabled={isCancelling}
                                className="flex-1 py-3 bg-red-600 text-white rounded-xl font-bold hover:bg-red-700 shadow-lg shadow-red-200 transition-all disabled:opacity-60"
                            >
                                {isCancelling ? "İptal ediliyor..." : "İptal Et"}
                            </button>
                        </div>
                    </div>
                </div>
            )}
        </div>
    )
}

export default TicketDetail
