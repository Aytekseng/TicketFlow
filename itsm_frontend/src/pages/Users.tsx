import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faEnvelope, faIdCard, faShieldAlt, faUserPlus } from "@fortawesome/free-solid-svg-icons";
import api, { getErrorMessage } from "../api/axiosInstance";
import { isAdmin as hasAdminRole } from "../auth/roles";
import { ApiResponse, User } from "../types";
import { PageHeader } from "../components/ui/PageHeader";
import { LinkButton } from "../components/ui/Button";
import { RoleBadge } from "../components/ui/Badge";
import { Loading, PageError } from "../components/ui/Feedback";

const Users = () => {
    const navigate = useNavigate();
    const [users, setUsers] = useState<User[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);

    useEffect(() => {
        api.get<ApiResponse<User[]>>("/users")
            .then(response => setUsers(response.data.data))
            .catch(err => setError(getErrorMessage(err, "Kullanıcı listesi yüklenemedi!")))
            .finally(() => setLoading(false));
    }, []);

    const isAdmin = hasAdminRole();

    if (loading) return <Loading text="Personel kayıtları taranıyor..." />;
    if (error) return <PageError message={error} />;

    return (
        <div className="max-w-7xl mx-auto">
            <PageHeader
                icon={faShieldAlt}
                iconColor="bg-gray-900"
                title="Sistem Kullanıcıları"
                subtitle="Personel ve müşteri yetki yönetimi."
                actions={isAdmin && <LinkButton to="/users/create" icon={faUserPlus}>Yeni Kullanıcı Ekle</LinkButton>}
            />
            <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-6">
                {users.map(user => (
                    <button
                        type="button"
                        key={user.id}
                        onClick={() => navigate(`/users/${user.keycloakId || user.id}`)}
                        className="text-left bg-white rounded-3xl p-6 border border-gray-100 shadow-sm hover:shadow-xl hover:border-blue-100 transition-all duration-300 group min-w-0"
                    >
                        <div className="flex justify-between items-start mb-4">
                            <RoleBadge value={user.role} />
                            <span className="text-gray-300 text-xs font-mono group-hover:text-blue-500 transition-colors">#{user.id}</span>
                        </div>
                        <h2 className="text-xl font-black text-gray-800 mb-1 group-hover:text-blue-600 transition-colors truncate">
                            {user.fullName}
                        </h2>
                        <div className="space-y-2 mt-4">
                            <div className="flex items-center gap-2 text-sm text-gray-500 font-medium">
                                <FontAwesomeIcon icon={faIdCard} className="text-gray-400 w-4" />
                                <span className="truncate">{user.username}</span>
                            </div>
                            <div className="flex items-center gap-2 text-sm text-gray-500 font-medium">
                                <FontAwesomeIcon icon={faEnvelope} className="text-gray-400 w-4" />
                                <span className="truncate">{user.email}</span>
                            </div>
                        </div>
                    </button>
                ))}
            </div>
        </div>
    );
};

export default Users;
