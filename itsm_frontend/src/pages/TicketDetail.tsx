import { useEffect, useState, useCallback } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import api from "../api/axiosInstance";
import keycloak from "../auth/keycloak";
import { faPlus, faPaperclip, faCommentDots, faTrash, faLock, faGlobe, faEdit, faTicketAlt, faArrowLeft } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import TicketWorklogs from "./TicketWorklogs";
import TicketAttachments from "./TicketAttachments";
import TicketComments from "./TicketComments";

const TicketDetail = () => {
    const { uuid } = useParams();
    const navigate = useNavigate();
    const [ticket, setTicket] = useState<any>(null);
    const [loading, setLoading] = useState(true);
    
    // Yorum Silme Modalı State'leri
    
    // Dosya Silme Modalı State'leri
    
    const userRoles = keycloak.tokenParsed?.realm_access?.roles || [];
    const isStaff = userRoles.some(role => ['ITSM_ADMIN', 'ITSM_MANAGER', 'ITSM_AGENT'].includes(role));
    const currentUserId = keycloak.tokenParsed?.sub;
    const isAdmin = userRoles.includes('ITSM_ADMIN');

    const fetchTicketData = useCallback(async () => {
        try {
            const ticketRes = await api.get(`/tickets/${uuid}`);
            setTicket(ticketRes.data.data);
        } catch (err) {
            console.error("Veriler çekilirken hata:", err);
        } finally {
            setLoading(false);
        }
    }, [uuid]);

    useEffect(() => {
        if (uuid) fetchTicketData();    
    }, [uuid, fetchTicketData]);

    // Dosya indirme

    if (loading) return <div className="p-8 text-center font-bold text-blue-600 animate-pulse">Bilet yükleniyor...</div>;
    if (!ticket) return <div className="p-8 text-center text-red-500 font-bold">Bilet bulunamadı!</div>;
    
    return (
        <div className="max-w-5xl mx-auto p-8">
            {/* Başarı mesajı = sağ üstte toast */}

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
                    {isStaff && (
                        <button 
                            onClick={() => navigate(`/tickets/update/${uuid}`)}
                            className="p-2 text-gray-400 hover:text-blue-600 transition-colors"
                            title="Bileti Düzenle"
                        >
                            <FontAwesomeIcon icon={faEdit} size="sm" />
                        </button>
                    )}
                </div>
                <p className="text-gray-500 font-mono font-medium">Bilet No: #{ticket.uuid.substring(0,8)}</p>
            </div>

            
            <div className="bg-white p-6 rounded-2xl shadow-sm border border-gray-100">
                <div className="flex gap-3 mb-4">
                    <span className="text-xs font-black text-gray-400 bg-gray-50 px-2 py-1 rounded-lg">#{ticket.uuid.substring(0,8)}</span>
                    <span className="px-3 py-1 bg-blue-50 text-blue-700 text-xs font-black uppercase tracking-wider rounded-full border border-blue-200">
                        Durum: {ticket.status}
                    </span>
                    <span className="px-3 py-1 bg-red-50 text-red-700 text-xs font-black uppercase tracking-wider rounded-full border border-red-200">
                        Öncelik: {ticket.priority}
                    </span>
                </div>
                <p className="text-gray-700 font-medium leading-relaxed">
                    {ticket.description}
                </p>
            </div>
            <TicketAttachments ticketUuid={uuid!} isAdmin={isAdmin} />

            <TicketComments ticketUuid={uuid!} isStaff={isStaff} isAdmin={isAdmin} currentUserId="{currentUserId}"/>

            <TicketWorklogs ticketUuid={uuid!} isStaff={isStaff} />

            {/* Yorum Silme Modalı */}
            

            {/* Dosya Silme Modalı */}
        </div>
    )
}

export default TicketDetail;