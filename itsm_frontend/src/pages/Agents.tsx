import { useEffect, useState } from "react";
import api from "../api/axiosInstance";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faEnvelope, faExclamationCircle, faHeadset, faUsersSlash, faUserTie } from "@fortawesome/free-solid-svg-icons";

const Agents = () => {
    const [agents, setAgents] = useState<any[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);

    const fetchAgents = async () => {
        try{
            const response = await api.get(`/users`);
            setAgents(response.data.data);
        }
        catch(err){
            console.error("Error fetching users.");
            setError("Destek ekibini çekerken hata oluştu!");
        }
        finally{
            setLoading(false);
        }
    };

    useEffect(() => {
        fetchAgents();
    }, []);

    const poolAgents = agents.filter(
    (agent) => agent.role === "ITSM_AGENT"
    );

    if (loading) return (
        <div className="flex justify-center items-center min-h-[60vh]">
            <div className="p-10 text-center font-black text-blue-600 animate-pulse italic text-lg">
                Destek ekibi yükleniyor...
            </div>
        </div>
    );

    if (error) return (
        <div className="max-w-3xl mx-auto mt-10 p-6 bg-red-50 text-red-700 rounded-2xl border border-red-100 flex items-center justify-center gap-3 font-bold shadow-sm">
            <FontAwesomeIcon icon={faExclamationCircle} className="text-xl" />
            {error}
        </div>
    );
    
    return (
        <div className="max-w-7xl mx-auto px-4 py-8">
            <div className="flex items-center gap-4 mb-10">
                <div className="w-14 h-14 bg-blue-600 rounded-2xl flex items-center justify-center text-white shadow-lg shadow-blue-200 transform transition-transform hover:scale-105">
                    <FontAwesomeIcon icon={faHeadset} size="xl" />
                </div>
                <div>
                    <h1 className="text-3xl font-black text-gray-900">Destek Ekibi</h1>
                    <p className="text-gray-500 font-medium italic mt-1">Sistemdeki tüm aktif ajanlar ve yöneticiler.</p>
                </div>
            </div>

            {agents.length === 0 ? (
                <div className="bg-white rounded-[2.5rem] p-20 border border-gray-100 shadow-sm flex flex-col items-center text-center">
                    <div className="w-20 h-20 bg-gray-50 rounded-full flex items-center justify-center mb-6 text-gray-300">
                        <FontAwesomeIcon icon={faUsersSlash} size="2x" />
                    </div>
                    <h2 className="text-2xl font-black text-gray-800 mb-2">Ekip Üyesi Bulunamadı!</h2>
                    <p className="text-gray-500 font-medium max-w-sm">
                        Sistemde şu an kayıtlı bir destek personeli bulunmuyor.
                    </p>
                </div>
            ) : (
                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-6">
                    {poolAgents.map((agent) => (
                        <div 
                            key={agent.id}
                            className="bg-white rounded-3xl p-6 border border-gray-100 shadow-sm hover:shadow-xl hover:border-blue-100 transition-all duration-300 group flex flex-col items-center text-center cursor-default"
                        >
                            <div className="w-24 h-24 bg-blue-50 text-blue-600 rounded-full flex items-center justify-center mb-5 group-hover:bg-blue-600 group-hover:text-white transition-colors shadow-inner">
                                <FontAwesomeIcon icon={faUserTie} size="2x" />
                            </div>

                            <h3 className="text-xl font-black text-gray-900 mb-1 line-clamp-1 w-full" title={agent.fullName}>
                                {agent.fullName}
                            </h3>

                            <div className="flex items-center justify-center gap-2 text-xs font-bold text-gray-500 mt-3 bg-gray-50 px-4 py-2 rounded-xl border border-gray-100 w-full hover:bg-gray-100 transition-colors">
                                <FontAwesomeIcon icon={faEnvelope} className="text-gray-400" />
                                <span className="truncate" title={agent.email}>{agent.email}</span>
                            </div>

                        </div>
                    ))}
                </div>
            )}
        </div>
    )
}

export default Agents;