import { useEffect, useState } from "react";
import api from "../api/axiosInstance";
import keycloak from "../auth/keycloak";
import { Link, useNavigate } from "react-router-dom";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faEnvelope, faIdCard, faShieldAlt, faUserPlus } from "@fortawesome/free-solid-svg-icons";

interface User {
    id: number;
    username: string;
    fullName: string;
    email: string;
    role: string;
    keycloakId?: string;
}

const Users = () => {
    const navigate = useNavigate();
    const [users, setUsers] = useState<any[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);

    const fetchUsers = async () => {
        try{
            const response = await api.get(`/users`);
            setUsers(response.data.data);
        }
        catch(err){
            console.error("Kullanıcılar çekilirken hata:", err);
            setError("Kullanıcı listesi yüklenemedi!");
        }
        finally{
            setLoading(false);
        }
    };

    useEffect(() => {
        fetchUsers();
    }, []);

    const isAdmin = keycloak.tokenParsed?.realm_access?.roles.includes('ITSM_ADMIN');

    const getRoleBadge = (role: string) => {
        switch (role) {
            case 'ITSM_ADMIN':
                return <span className="px-3 py-1 bg-red-100 text-red-700 text-xs font-black uppercase rounded-full border border-red-200">Admin</span>;
            case 'ITSM_MANAGER':
                return <span className="px-3 py-1 bg-purple-100 text-purple-700 text-xs font-black uppercase rounded-full border border-purple-200">Yönetici</span>;
            case 'ITSM_AGENT':
                return <span className="px-3 py-1 bg-blue-100 text-blue-700 text-xs font-black uppercase rounded-full border border-blue-200">Destek Uzmanı</span>;
            case 'ITSM_USER':
            default:
                return <span className="px-3 py-1 bg-gray-100 text-gray-700 text-xs font-black uppercase rounded-full border border-gray-200">Müşteri</span>;
        }
    };

    const handleUserClick = (user: User) => {
        const targetId = user.keycloakId || user.id;
        navigate(`/users/${targetId}`);
    }

    if (loading) return <div className="p-20 text-center font-black text-blue-600 animate-pulse italic">Personel kayıtları taranıyor...</div>;
    if (error) return <div className="max-w-3xl mx-auto p-10 text-center text-red-500 font-bold bg-red-50 rounded-2xl m-8 border border-red-100">{error}</div>;


    return(
        <div className="max-w-7xl mx-auto px-4 py-8">
            <div className="flex items-center justify-between mb-10">
                <div className="flex items-center gap-4">
                    <div className="w-14 h-14 bg-gray-900 rounded-2xl flex items-center justify-center text-white shadow-lg shadow-gray-300">
                        <FontAwesomeIcon icon={faShieldAlt} size="lg" />
                    </div>
                    <div>
                        <h1 className="text-3xl font-black text-gray-900">Sistem Kullanıcıları</h1>
                        <p className="text-gray-500 font-medium italic">Personel ve müşteri yetki yönetimi.</p>
                    </div>
                </div>
                {isAdmin && (
                    <Link 
                        to="/users/create" 
                        className="flex items-center gap-2 bg-blue-600 text-white px-5 py-3 rounded-xl font-bold hover:bg-blue-700 transition-all shadow-lg shadow-blue-200 hover:-translate-y-0.5"
                    >
                        <FontAwesomeIcon icon={faUserPlus} />
                        Yeni Kullanıcı Ekle
                    </Link>
                )}
            </div>
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
                {users.map((user) => (
                    <div 
                        key={user.id}
                        onClick={() => handleUserClick(user)}
                        className="bg-white rounded-3xl p-6 border border-gray-100 shadow-sm hover:shadow-xl hover:border-blue-100 transition-all duration-300 cursor-pointer group"
                    >
                        <div className="flex justify-between items-start mb-4">
                            {getRoleBadge(user.role)}
                            <span className="text-gray-300 text-xs font-mono group-hover:text-blue-500 transition-colors">#{user.id}</span>
                        </div>

                        <h2 className="text-xl font-black text-gray-800 mb-1 group-hover:text-blue-600 transition-colors">
                            {user.fullName}
                        </h2>

                        <div className="space-y-2 mt-4">
                            <div className="flex items-center gap-2 text-sm text-gray-500 font-medium">
                                <FontAwesomeIcon icon={faIdCard} className="text-gray-400 w-4" />
                                <span>{user.username}</span>
                            </div>
                            <div className="flex items-center gap-2 text-sm text-gray-500 font-medium">
                                <FontAwesomeIcon icon={faEnvelope} className="text-gray-400 w-4" />
                                <span>{user.email}</span>
                            </div>
                        </div>
                    </div>
                ))}
            </div>
        </div>
    );
};

export default Users;