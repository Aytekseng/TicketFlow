import { useState } from "react";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faUserShield, faEnvelope } from "@fortawesome/free-solid-svg-icons";
import keycloak from "../auth/keycloak";
import { TokenProfile } from "../types";
import { primaryRole } from "../utils/roleLabels";
import { PageHeader } from "../components/ui/PageHeader";
import { RoleBadge } from "../components/ui/Badge";
import { Loading } from "../components/ui/Feedback";

const Profile = () => {
    // Token is already parsed when the app renders (main.tsx)
    const [user] = useState<TokenProfile | null>(() => (keycloak.tokenParsed as TokenProfile | undefined) ?? null);

    if (!user) return <Loading />;

    const role = primaryRole(user.realm_access?.roles ?? []);

    return (
        <div className="max-w-5xl mx-auto">
            <PageHeader title="Profil Bilgileri" subtitle="Hesap detaylarını ve sistem yetkilerini buradan görüntüleyebilirsin." />

            <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
                <div className="lg:col-span-1 bg-white rounded-3xl shadow-sm border border-gray-100 p-8 text-center h-fit flex flex-col items-center gap-3">
                    <img
                        className="w-32 h-32 rounded-3xl shadow-lg mb-3 object-cover"
                        src={`https://ui-avatars.com/api/?name=${encodeURIComponent(user.name ?? "")}&background=0D8ABC&color=fff&size=128`}
                        alt="Profil"
                    />
                    <RoleBadge value={role} />
                    <h2 className="text-2xl font-black text-gray-900 flex items-center gap-3 break-words">
                        <FontAwesomeIcon icon={faUserShield} className="text-blue-600" />
                        {user.name}
                    </h2>
                    <p className="text-sm font-bold text-gray-700 flex items-center gap-2 break-all">
                        <FontAwesomeIcon icon={faEnvelope} className="text-gray-400" />
                        {user.email}
                    </p>
                </div>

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
                </div>
            </div>
        </div>
    );
};

export default Profile;
