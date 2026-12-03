import { useEffect, useState } from "react";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faEnvelope, faHeadset, faUsersSlash, faUserTie } from "@fortawesome/free-solid-svg-icons";
import api, { getErrorMessage } from "../api/axiosInstance";
import { ROLES } from "../auth/roles";
import { ApiResponse, User } from "../types";
import { PageHeader } from "../components/ui/PageHeader";
import { EmptyState, Loading, PageError } from "../components/ui/Feedback";
import { AvailabilityBadge } from "../components/ui/Badge";

const Agents = () => {
    const [agents, setAgents] = useState<User[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);

    useEffect(() => {
        api.get<ApiResponse<User[]>>("/users")
            .then(response => setAgents(response.data.data.filter(u => u.role === ROLES.AGENT)))
            .catch(err => setError(getErrorMessage(err, "Destek ekibini çekerken hata oluştu!")))
            .finally(() => setLoading(false));
    }, []);

    if (loading) return <Loading text="Destek ekibi yükleniyor..." />;
    if (error) return <PageError message={error} />;

    return (
        <div className="max-w-7xl mx-auto">
            <PageHeader icon={faHeadset} title="Destek Ekibi" subtitle="Sistemdeki destek uzmanları." />

            {agents.length === 0 ? (
                <EmptyState icon={faUsersSlash} title="Ekip Üyesi Bulunamadı!" description="Sistemde şu an kayıtlı bir destek personeli bulunmuyor." />
            ) : (
                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-6">
                    {agents.map(agent => (
                        <div
                            key={agent.id}
                            className="bg-white rounded-3xl p-6 border border-gray-100 shadow-sm hover:shadow-xl hover:border-blue-100 transition-all duration-300 group flex flex-col items-center text-center"
                        >
                            <div className="w-24 h-24 bg-blue-50 text-blue-600 rounded-full flex items-center justify-center mb-5 group-hover:bg-blue-600 group-hover:text-white transition-colors shadow-inner">
                                <FontAwesomeIcon icon={faUserTie} size="2x" />
                            </div>
                            <h3 className="text-xl font-black text-gray-900 mb-2 line-clamp-1 w-full" title={agent.fullName}>
                                {agent.fullName}
                            </h3>
                            <AvailabilityBadge available={agent.available} size="sm" />
                            <div className="flex items-center justify-center gap-2 text-xs font-bold text-gray-500 mt-3 bg-gray-50 px-4 py-2 rounded-xl border border-gray-100 w-full">
                                <FontAwesomeIcon icon={faEnvelope} className="text-gray-400" />
                                <span className="truncate" title={agent.email}>{agent.email}</span>
                            </div>
                        </div>
                    ))}
                </div>
            )}
        </div>
    );
};

export default Agents;
