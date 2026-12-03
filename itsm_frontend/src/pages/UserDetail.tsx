import { useEffect, useState } from "react";
import { useParams } from "react-router-dom";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faEnvelope, faFingerprint, faUserCircle, faUserShield } from "@fortawesome/free-solid-svg-icons";
import api, { getErrorMessage } from "../api/axiosInstance";
import { ApiResponse, User } from "../types";
import { PageHeader } from "../components/ui/PageHeader";
import { RoleBadge } from "../components/ui/Badge";
import { Loading, PageError } from "../components/ui/Feedback";

const UserDetail = () => {
    const { keycloakId } = useParams<{ keycloakId: string }>();
    const [user, setUser] = useState<User | null>(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);

    useEffect(() => {
        if (!keycloakId) return;
        api.get<ApiResponse<User>>(`/users/${keycloakId}`)
            .then(response => setUser(response.data.data))
            .catch(err => setError(getErrorMessage(err, "Kullanıcı bilgileri yüklenemedi veya bulunamadı!")))
            .finally(() => setLoading(false));
    }, [keycloakId]);

    if (loading) return <Loading text="Kullanıcı profili yükleniyor..." />;
    if (error || !user) return <PageError message={error || "Kullanıcı bulunamadı!"} />;

    return (
        <div className="max-w-4xl mx-auto">
            <PageHeader backTo="/users" backLabel="Kullanıcı Listesine Dön" title="Kullanıcı Detayı" />
            <div className="bg-white rounded-[2.5rem] p-6 sm:p-12 border border-gray-100 shadow-xl relative overflow-hidden">
                <div className="absolute top-0 right-0 w-64 h-64 bg-blue-50 rounded-full blur-3xl -z-10 opacity-60 translate-x-1/2 -translate-y-1/2"></div>
                <div className="flex flex-col md:flex-row gap-8 items-start">
                    <div className="w-32 h-32 shrink-0 bg-gray-50 rounded-full flex items-center justify-center border-4 border-white shadow-lg shadow-gray-200 text-gray-300">
                        <FontAwesomeIcon icon={faUserCircle} className="w-full h-full p-2" />
                    </div>
                    <div className="flex-1 w-full min-w-0">
                        <div className="flex flex-col md:flex-row md:justify-between md:items-start gap-4 mb-6">
                            <div className="min-w-0">
                                <h1 className="text-3xl font-black text-gray-900 mb-1 break-words">{user.fullName}</h1>
                                <p className="text-gray-500 font-medium">@{user.username}</p>
                            </div>
                            <RoleBadge value={user.role} size="md" />
                        </div>
                        <div className="grid grid-cols-1 md:grid-cols-2 gap-6 mt-8 p-6 bg-gray-50 rounded-3xl border border-gray-100">
                            <div className="space-y-1 min-w-0">
                                <p className="text-xs font-bold text-gray-400 uppercase tracking-wider flex items-center gap-2">
                                    <FontAwesomeIcon icon={faEnvelope} /> E-Posta Adresi
                                </p>
                                <p className="text-gray-800 font-medium break-all">{user.email}</p>
                            </div>
                            <div className="space-y-1">
                                <p className="text-xs font-bold text-gray-400 uppercase tracking-wider flex items-center gap-2">
                                    <FontAwesomeIcon icon={faFingerprint} /> Sistem ID
                                </p>
                                <p className="text-gray-800 font-medium font-mono">#{user.id}</p>
                            </div>
                            <div className="space-y-1 md:col-span-2">
                                <p className="text-xs font-bold text-gray-400 uppercase tracking-wider flex items-center gap-2">
                                    <FontAwesomeIcon icon={faUserShield} /> Keycloak Referans ID
                                </p>
                                <p className="text-gray-500 font-mono text-sm break-all bg-white p-3 rounded-xl border border-gray-200">
                                    {user.keycloakId}
                                </p>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    );
};

export default UserDetail;
