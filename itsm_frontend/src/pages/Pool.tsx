import { useEffect, useState } from "react";
import api from "../api/axiosInstance";
import { faClock, faInbox, faLayerGroup, faPlus, faTicketAlt, faUserPlus } from "@fortawesome/free-solid-svg-icons";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { Link } from "react-router-dom";
import keycloak from "../auth/keycloak";

const Pool = () => {
    const [tickets, setTickets] = useState<any[]>([]);
    const [agents, setAgents] = useState<any[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);

    const fetchTickets =  async () => {
        try{
            const response = await api.get(`/tickets`);
            setTickets(response.data.data);
        }
        catch{
            console.error("Error fetching tickets!");
            setError("Biletler yüklenemedi!");
        }
        finally{
            setLoading(false);
        }
    };

    const user_roles = keycloak.tokenParsed?.realm_access?.roles || [];

    const fetchAgents = async () => {
        if(user_roles.includes('ITSM_MANAGER')){
            try{
                const response = await api.get('/users');
                const agentList = response.data.data.filter((u: any) => u.role === 'ITSM_AGENT');
                setAgents(agentList);
            }
            catch(err) {
                console.error(err);
                setError("Ajan listesi çekilemedi");
            }
        }
    }

    useEffect(() => {
        fetchTickets();
        fetchAgents();
    }, []);

    const poolTickets = tickets.filter(
    (ticket) => ticket.status === "NEW" && ticket.assignedTo === null
    );

    const handleClaimTicket = async (uuid: string) => {
        try{
            await api.put(`/tickets/${uuid}/claim`);
            alert(`Bilet #${uuid} başarıyla üzerinize alındı!`);
            fetchTickets();
        }
        catch(err){
            alert("Bilet üzerinize alınırken bir hata oluştu.");
        }
    };

    const handleAssignTicket = async (uuid: string, agentId: number) => {
        try{
            await api.put(`/tickets/${uuid}/assign/${agentId}`);
        }
        catch(err){
            alert("Bilet üzerinize alınırken bir hata oluştu.");
        }
    };

    if (loading) return <div className="p-20 text-center font-black text-blue-600 animate-pulse italic">Havuz taranıyor...</div>;

    return (

        <div className="max-w-7xl mx-auto px-4 py-8">
            <div className="flex items-center justify-between mb-10">
                <div className="flex items-center gap-4">
                    <div className="w-14 h-14 bg-blue-600 rounded-2xl flex items-center justify-center text-white shadow-lg shadow-blue-200">
                        <FontAwesomeIcon icon={faLayerGroup} size="lg" />
                    </div>
                    <div>
                        <h1 className="text-3xl font-black text-gray-900">Bilet Havuzu</h1>
                        <p className="text-gray-500 font-medium italic">Atanmayı bekleyen yeni talepler.</p>
                    </div>
                </div>
                <div className="bg-white px-4 py-2 rounded-xl border border-gray-100 shadow-sm">
                    <span className="text-gray-400 font-bold text-sm">Boştaki Bilet: </span>
                    <span className="text-blue-600 font-black">{poolTickets.length}</span>
                </div>
            </div>

            {tickets.length === 0 ? (
                <div className="bg-white rounded-[2.5rem] p-20 border border-gray-100 shadow-sm flex flex-col items-center text-center">
                    <div className="w-20 h-20 bg-gray-50 rounded-full flex items-center justify-center mb-6 text-gray-300">
                        <FontAwesomeIcon icon={faInbox} size="2x" />
                    </div>
                    <h2 className="text-2xl font-black text-gray-800 mb-2">Havuz Şu An Boş!</h2>
                    <p className="text-gray-500 font-medium max-w-sm">
                        Harika iş! Atanmayı bekleyen yeni bir bilet bulunmuyor. Şantiyede her şey kontrol altında.
                    </p>
                </div>
            ) : (
                <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
                    {poolTickets.map((ticket) => (
                        <div key={ticket.uuid} className="bg-white rounded-3xl p-6 border border-gray-100 shadow-sm hover:shadow-xl transition-all duration-300 group">
                            <div className="flex justify-between items-start mb-6">
                                <span className="text-xs font-black text-blue-600 bg-blue-50 px-2 py-1 rounded-lg">#{ticket.uuid.substring(0,8)}</span>
                                {ticket.priority}
                                <FontAwesomeIcon icon={faTicketAlt} className="text-gray-200 group-hover:text-blue-100 transition-colors" />
                            </div>

                            <div className="flex-1">
                                <Link to={`/tickets/${ticket.uuid}`}>
                                    <h3 className="text-xl font-black text-gray-800 mb-3 line-clamp-1">{ticket.title}</h3>
                                </Link>
                                <p className="text-gray-500 text-sm font-medium mb-6 line-clamp-2 leading-relaxed">
                                    {ticket.description || "Açıklama belirtilmemiş."}
                                </p>
                            </div>

                            <div className="space-y-3 mb-8">
                                <div className="flex items-center justify-between text-xs font-bold">
                                    <span className="text-gray-400 uppercase tracking-tighter flex items-center gap-1">
                                        <FontAwesomeIcon icon={faClock} /> SLA Hedefi
                                    </span>
                                    <span className="text-gray-700">
                                        {ticket.slaTargetDate ? new Date(ticket.slaTargetDate).toLocaleDateString('tr-TR') : "Belirtilmemiş"}
                                    </span>
                                </div>
                            </div>

                            <div className="mt-auto pt-6 border-t border-gray-50">
                                {user_roles.includes('ITSM_AGENT') && (
                                    <button
                                        onClick={() => handleClaimTicket(ticket.uuid)}
                                        className="w-full py-4 bg-gray-900 text-white rounded-2xl font-black flex items-center justify-center gap-3 hover:bg-blue-600 transition-all shadow-lg"
                                    >
                                        <FontAwesomeIcon icon={faPlus} />
                                        Bileti Üzerine Al
                                    </button>
                                )}

                                {user_roles.includes('ITSM_MANAGER') && (
                                    <div className="space-y-3">
                                        <p className="text-[10px] font-black text-gray-400 uppercase tracking-widest ml-1">Personel Ata</p>
                                        <div className="relative flex gap-2">
                                            <select 
                                                onChange={(e) => handleAssignTicket(ticket.uuid, e.target.value)}
                                                className="w-full p-3 bg-gray-50 border border-gray-200 rounded-xl text-sm font-bold focus:ring-2 focus:ring-blue-500 outline-none appearance-none cursor-pointer"
                                                defaultValue=""
                                            >
                                                <option value="" disabled>Ajan Seçiniz...</option>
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