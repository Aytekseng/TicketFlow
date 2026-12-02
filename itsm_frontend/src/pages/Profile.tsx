import { useEffect, useState } from "react";
import keycloak from "../auth/keycloak";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faUserShield, faEnvelope, faUserTag, faFingerprint } from '@fortawesome/free-solid-svg-icons';

const Profile = () => {
    const [user, setUser] = useState<any>(null);

    useEffect(() => {
        if (keycloak.tokenParsed)
            setUser(keycloak.tokenParsed);
    }, []);

    if (!user) {
        return (
            <div className="flex justify-center items-center min-h-screen">
                <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-blue-600"></div>
            </div>
        );
    }

    const ROLE_CONFIGS = [
        { key: 'ITSM_ADMIN', label: 'Admin', color: 'bg-red-50 text-red-700 border-red-200' },
        { key: 'ITSM_MANAGER', label: 'Manager', color: 'bg-purple-50 text-purple-700 border-purple-200' },
        { key: 'ITSM_AGENT', label: 'Support Agent', color: 'bg-blue-50 text-blue-700 border-blue-200' },
        { key: 'ITSM_USER', label: 'User', color: 'bg-green-50 text-green-700 border-green-200' }
    ];

    const userRole = user?.realm_access?.roles || [];
    const activeRole = ROLE_CONFIGS.find(config => userRole.includes(config.key)) || { label: 'Guest', color: 'bg-gray-50 text-gray-700 border-gray-200' };

    return (
        <div className="max-w-5xl mx-auto">
            {/* Header Kısmı */}
            <div className="mb-8">
                <h1 className="text-3xl font-black text-gray-800 tracking-tight">Profil Bilgileri</h1>
                <p className="text-gray-500 font-medium">Hesap detaylarını ve sistem yetkilerini buradan görüntüleyebilirsin.</p>
            </div>

            <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
                {/* Sol Kart: Ana Bilgiler */}
                <div className="lg:col-span-1 bg-white rounded-3xl shadow-sm border border-gray-100 p-8 text-center h-fit">
                    <img 
                        className="w-32 h-32 rounded-3xl mx-auto shadow-lg mb-6 object-cover" 
                        src={`https://ui-avatars.com/api/?name=${user.name}&background=0D8ABC&color=fff&size=128`} 
                        alt="Profile" 
                    />
                    <span className={`px-4 py-1.5 rounded-full text-xs font-black uppercase tracking-widest border ${activeRole.color}`}>
                        {activeRole.label}
                    </span>
                    <h2 className="text-2xl font-black text-gray-900 flex items-center gap-3">
                        <FontAwesomeIcon icon={faUserShield} className="text-blue-600" />
                        {user.name}
                        </h2>
                    <p className="text-sm font-bold text-gray-700 flex items-center gap-2">
                        <FontAwesomeIcon icon={faEnvelope} className="text-gray-400" />
                        {user.email}
                        </p>
                </div>

                {/* Sağ Kart: Teknik Detaylar */}
                <div className="lg:col-span-2 bg-white rounded-3xl shadow-sm border border-gray-100 p-8">
                    <h3 className="text-lg font-bold text-gray-800 mb-6">Sistem Detayları</h3>
                    <div className="space-y-4">
                        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                            <div className="p-4 bg-gray-50 rounded-2xl border border-gray-100">
                                <p className="text-[10px] text-gray-400 uppercase font-black tracking-widest mb-1">Kullanıcı Adı</p>
                                <p className="text-sm font-bold text-gray-700">{user.preferred_username}</p>
                            </div>
                            <div className="p-4 bg-gray-50 rounded-2xl border border-gray-100">
                                <p className="text-[10px] text-gray-400 uppercase font-black tracking-widest mb-1">E-Posta Durumu</p>
                                <p className="text-sm font-bold text-green-600">✓ Doğrulanmış</p>
                            </div>
                        </div>
                        <div className="p-4 bg-gray-50 rounded-2xl border border-gray-100">
                            <p className="text-[10px] text-gray-400 uppercase font-black tracking-widest mb-1">Keycloak Identity (SUB)</p>
                            <p className="text-[11px] font-mono text-gray-600 break-all">{user.sub}</p>
                        </div>
                    </div>

                    <div className="mt-8 pt-6 border-t border-gray-50 text-right">
                        <p className="text-[10px] text-gray-300 font-black uppercase tracking-[0.2em]">
                            TicketFlow Platform Security v1.0
                        </p>
                    </div>
                </div>
            </div>
        </div>
    );
};

export default Profile;