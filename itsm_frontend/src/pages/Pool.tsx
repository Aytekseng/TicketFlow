import { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faClock, faInbox, faLayerGroup, faPlus, faUserPlus } from "@fortawesome/free-solid-svg-icons";
import api, { getErrorMessage } from "../api/axiosInstance";
import { ROLES, hasAnyRole } from "../auth/roles";
import { getCurrentUser } from "../auth/currentUser";
import { ApiResponse, Ticket, User } from "../types";
import { PageHeader } from "../components/ui/PageHeader";
import { Button } from "../components/ui/Button";
import { PriorityBadge, SlaBreachedBadge } from "../components/ui/Badge";
import { formatDateTime } from "../utils/ticketStatus";
import { EmptyState, Loading } from "../components/ui/Feedback";
import { useToast } from "../components/toast/toastContext";

const Pool = () => {
    const toast = useToast();
    const [tickets, setTickets] = useState<Ticket[]>([]);
    const [agents, setAgents] = useState<User[]>([]);
    const [loading, setLoading] = useState(true);

    const canClaim = hasAnyRole(ROLES.AGENT);
    const canAssign = hasAnyRole(ROLES.MANAGER);
    const iAmAvailable = getCurrentUser()?.available ?? true;

    const fetchTickets = useCallback(() =>
        api.get<ApiResponse<Ticket[]>>("/tickets")
            .then(response => setTickets(response.data.data))
            .catch(err => toast.error(getErrorMessage(err, "Biletler yüklenemedi!")))
            .finally(() => setLoading(false)),
    [toast]);

    // Only managers assign tickets, so only they need the agent list
    const fetchAgents = useCallback(() => {
        if (!canAssign) return;
        api.get<ApiResponse<User[]>>("/users")
            // Unavailable agents cannot take tickets, so they are not offered
            .then(response => setAgents(response.data.data.filter(u => u.role === ROLES.AGENT && u.available)))
            .catch(err => toast.error(getErrorMessage(err, "Ajan listesi çekilemedi.")));
    }, [canAssign, toast]);

    useEffect(() => {
        fetchTickets();
        fetchAgents();
    }, [fetchTickets, fetchAgents]);

    const poolTickets = tickets.filter(ticket => ticket.status === "NEW" && ticket.assignedTo === null);

    const handleClaimTicket = async (uuid: string) => {
        try {
            await api.put(`/tickets/${uuid}/claim`);
            toast.success(`Bilet #${uuid.substring(0, 8)} üzerinize alındı.`);
            fetchTickets();
        } catch (err) {
            toast.error(getErrorMessage(err, "Bilet üzerinize alınırken bir hata oluştu."));
        }
    };

    const handleAssignTicket = async (uuid: string, agentId: string) => {
        try {
            await api.put(`/tickets/${uuid}/assign/${agentId}`);
            toast.success(`Bilet #${uuid.substring(0, 8)} atandı.`);
            fetchTickets();
        } catch (err) {
            toast.error(getErrorMessage(err, "Bilet atanırken bir hata oluştu."));
        }
    };

    if (loading) return <Loading text="Havuz taranıyor..." />;

    return (
        <div className="max-w-7xl mx-auto">
            <PageHeader
                icon={faLayerGroup}
                title="Bilet Havuzu"
                subtitle="Atanmayı bekleyen yeni talepler."
                actions={
                    <div className="bg-white px-4 py-2 rounded-xl border border-gray-100 shadow-sm">
                        <span className="text-gray-400 font-bold text-sm">Boştaki Bilet: </span>
                        <span className="text-blue-600 font-black">{poolTickets.length}</span>
                    </div>
                }
            />

            {poolTickets.length === 0 ? (
                <EmptyState icon={faInbox} title="Havuz Şu An Boş!" description="Harika iş! Atanmayı bekleyen yeni bir bilet bulunmuyor." />
            ) : (
                <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-6">
                    {poolTickets.map(ticket => (
                        <div key={ticket.uuid} className="bg-white rounded-3xl p-6 border border-gray-100 shadow-sm hover:shadow-xl transition-all duration-300 flex flex-col">
                            <div className="flex justify-between items-center gap-2 mb-6">
                                <span className="text-xs font-black text-blue-600 bg-blue-50 px-2 py-1 rounded-lg">#{ticket.uuid.substring(0, 8)}</span>
                                <div className="flex items-center gap-2">
                                    {ticket.slaBreached && <SlaBreachedBadge />}
                                    <PriorityBadge value={ticket.priority} size="xs" />
                                </div>
                            </div>

                            <div className="flex-1 min-w-0">
                                <Link to={`/tickets/${ticket.uuid}`} className="hover:text-blue-600">
                                    <h3 className="text-xl font-black text-gray-800 mb-3 line-clamp-1">{ticket.title}</h3>
                                </Link>
                                <p className="text-gray-500 text-sm font-medium mb-6 line-clamp-2 leading-relaxed break-words">
                                    {ticket.description || "Açıklama belirtilmemiş."}
                                </p>
                            </div>

                            <div className="flex items-center justify-between text-xs font-bold mb-6">
                                <span className="text-gray-400 uppercase tracking-tighter flex items-center gap-1">
                                    <FontAwesomeIcon icon={faClock} /> SLA Hedefi
                                </span>
                                <span className={ticket.slaBreached ? "text-red-600" : "text-gray-700"}>
                                    {ticket.slaTargetDate ? formatDateTime(ticket.slaTargetDate) : "Belirtilmemiş"}
                                </span>
                            </div>

                            <div className="pt-6 border-t border-gray-50 space-y-3">
                                {canClaim && (
                                    <Button
                                        variant="dark"
                                        size="lg"
                                        fullWidth
                                        icon={faPlus}
                                        disabled={!iAmAvailable}
                                        title={iAmAvailable ? undefined : "Profil sayfasından durumunuzu Müsait yapın"}
                                        onClick={() => handleClaimTicket(ticket.uuid)}
                                    >
                                        {iAmAvailable ? "Bileti Üzerine Al" : "Müsait Değilsiniz"}
                                    </Button>
                                )}
                                {canAssign && (
                                    <div className="space-y-2">
                                        <p className="text-[10px] font-black text-gray-400 uppercase tracking-widest ml-1">Personel Ata</p>
                                        <div className="relative">
                                            <select
                                                onChange={(e) => handleAssignTicket(ticket.uuid, e.target.value)}
                                                className="w-full p-3 bg-gray-50 border border-gray-200 rounded-xl text-sm font-bold focus:ring-2 focus:ring-blue-500 outline-none appearance-none cursor-pointer"
                                                defaultValue=""
                                            >
                                                <option value="" disabled>{agents.length ? "Ajan Seçiniz..." : "Müsait ajan yok"}</option>
                                                {agents.map(agent => (
                                                    <option key={agent.id} value={agent.id}>{agent.fullName}</option>
                                                ))}
                                            </select>
                                            <div className="absolute right-4 top-1/2 -translate-y-1/2 pointer-events-none text-gray-400">
                                                <FontAwesomeIcon icon={faUserPlus} size="sm" />
                                            </div>
                                        </div>
                                    </div>
                                )}
                            </div>
                        </div>
                    ))}
                </div>
            )}
        </div>
    );
};

export default Pool;
