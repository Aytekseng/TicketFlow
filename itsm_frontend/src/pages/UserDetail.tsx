import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import api from "../api/axiosInstance";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faArrowLeft, faEnvelope, faFingerprint, faUserCircle, faUserShield } from "@fortawesome/free-solid-svg-icons";


interface User {
    id: number;
    username: string;
    fullName: string;
    email: string;
    role: string;
}

const UserDetail = () => {
    const { keycloakId } = useParams<{ keycloakId: string }>();
    const [user, setUser] = useState<User | null>(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);

    const fetchUserDetails = async () => {
        if (!keycloakId) return;

        try{
            const response = await api.get(`/users/${keycloakId}`);
            setUser(response.data.data);
        }
        catch (err) {
            console.error("Kullanıcı detayı çekilirken hata:", err);
            setError("Kullanıcı bilgileri yüklenemedi veya bulunamadı!");
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        fetchUserDetails();
    }, [keycloakId]);

    const getRoleBadge = (role: string) => {
        switch (role) {
            case 'ITSM_ADMIN':
                return <span className="px-4 py-1.5 bg-red-100 text-red-700 text-sm font-black uppercase rounded-full border border-red-200 shadow-sm">Sistem Yöneticisi (Admin)</span>;
            case 'ITSM_MANAGER':
                return <span className="px-4 py-1.5 bg-purple-100 text-purple-700 text-sm font-black uppercase rounded-full border border-purple-200 shadow-sm">Yönetici (Manager)</span>;
            case 'ITSM_AGENT':
                return <span className="px-4 py-1.5 bg-blue-100 text-blue-700 text-sm font-black uppercase rounded-full border border-blue-200 shadow-sm">Destek Uzmanı (Agent)</span>;
            case 'ITSM_USER':
            default:
                return <span className="px-4 py-1.5 bg-gray-100 text-gray-700 text-sm font-black uppercase rounded-full border border-gray-200 shadow-sm">Müşteri (User)</span>;
        }
    };

    if (loading) return <div className="p-20 text-center font-black text-blue-600 animate-pulse italic">Kullanıcı profili yükleniyor...</div>;
    if (error || !user) return <div className="max-w-3xl mx-auto p-10 text-center text-red-500 font-bold bg-red-50 rounded-2xl m-8 border border-red-100">{error}</div>;

    return(
        <div className="max-w-4xl mx-auto px-4 py-8">
            <div className="mb-6">
                <Link to="/users" className="text-blue-600 font-bold flex items-center gap-2 hover:underline w-max">
                    <FontAwesomeIcon icon={faArrowLeft} />
                    Kullanıcı Listesine Dön
                </Link>
            </div>
            <div className="bg-white rounded-[2.5rem] p-8 md:p-12 border border-gray-100 shadow-xl relative overflow-hidden">
                <div className="absolute top-0 right-0 w-64 h-64 bg-blue-50 rounded-full blur-3xl -z-10 opacity-60 translate-x-1/2 -translate-y-1/2"></div>
                <div className="flex flex-col md:flex-row gap-8 items-start">
                    <div className="flex-shrink-0">
                        <div className="w-32 h-32 bg-gray-50 rounded-full flex items-center justify-center border-4 border-white shadow-lg shadow-gray-200 text-gray-300">
                            <FontAwesomeIcon icon={faUserCircle} className="w-full h-full p-2" />
                        </div>
                    </div>
                    <div className="flex-1 w-full">
                        <div className="flex flex-col md:flex-row md:justify-between md:items-start gap-4 mb-6">
                            <div>
                                <h1 className="text-3xl font-black text-gray-900 mb-1">{user.fullName}</h1>
                                <p className="text-gray-500 font-medium">@{user.username}</p>
                            </div>
                            <div>
                                {getRoleBadge(user.role)}
                            </div>
                        </div>
                        <div className="grid grid-cols-1 md:grid-cols-2 gap-6 mt-8 p-6 bg-gray-50 rounded-3xl border border-gray-100">
                            <div className="space-y-1">
                                <p className="text-xs font-bold text-gray-400 uppercase tracking-wider flex items-center gap-2">
                                    <FontAwesomeIcon icon={faEnvelope} /> E-Posta Adresi
                                </p>
                                <p className="text-gray-800 font-medium">{user.email}</p>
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
                                    {keycloakId}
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