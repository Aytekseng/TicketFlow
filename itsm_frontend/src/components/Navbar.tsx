import { JSX, useEffect, useState } from "react";
import keycloak from "../auth/keycloak";
import { Link } from "react-router-dom";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faTicketAlt, faUser } from "@fortawesome/free-solid-svg-icons";

const Navbar = () => {
  const [isDropdownOpen,setIsDropdownOpen] = useState(false);
  const [isLogoutModalOpen,setIsLogoutModalOpen] = useState(false);
  const [user,setUser] = useState<any>(null);

  useEffect(() => {
      if(keycloak.tokenParsed)
        setUser(keycloak.tokenParsed);
  },[]);

  if (!user) return <div className="animate-pulse bg-gray-200 w-64 h-screen"></div>;

  const ROLE_CONFIGS = [
    {
      key: 'ITSM_ADMIN',
      label: 'Admin'
    },
    {
      key: 'ITSM_MANAGER',
      label: 'Manager'
    },
    {
      key: 'ITSM_AGENT',
      label: 'Agent'
    },
    {
      key: 'ITSM_USER',
      label: 'User'
    }
  ];

  const userRole = user?.realm_access?.roles || [];
  const activeRole = ROLE_CONFIGS.find(config => userRole.includes(config.key)) || {label: 'Guest'}

  interface MenuItem {
  title: string;
  path: string;
  icon: JSX.Element;
  roles: string[];
}

  const menuItems = [
    { 
      title: "Biletler", 
      path: "/", 
      icon: <FontAwesomeIcon icon={faTicketAlt} />,
      roles: ['ITSM_ADMIN', 'ITSM_MANAGER', 'ITSM_AGENT', 'ITSM_USER']
    },
    { 
      title: "Bilet Havuzu", 
      path: "/pool", 
      icon: <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M19 11H5m14 0a2 2 0 012 2v6a2 2 0 01-2 2H5a2 2 0 01-2-2v-6a2 2 0 012-2m14 0V9a2 2 0 00-2-2M5 11V9a2 2 0 012-2m0 0V5a2 2 0 012-2h6a2 2 0 012 2v2M7 7h10"></path></svg>,
      roles: ['ITSM_ADMIN', 'ITSM_MANAGER', 'ITSM_AGENT'] // Sadece yetkililer havuzu görür
    },
    { 
      title: "Ajanlar", 
      path: "/agents", 
      icon: <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M12 4.354a4 4 0 110 5.292M15 21H3v-1a6 6 0 0112 0v1zm0 0h6v-1a6 6 0 00-9-5.197M13 7a4 4 0 11-8 0 4 4 0 018 0z"></path></svg>,
      roles: ['ITSM_ADMIN', 'ITSM_MANAGER'] 
    },
    { 
      title: "Raporlar", 
      path: "/reports", 
      icon: <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M9 19v-6a2 2 0 00-2-2H5a2 2 0 00-2 2v6a2 2 0 002 2h2a2 2 0 002-2zm0 0V9a2 2 0 012-2h2a2 2 0 012 2v10m-6 0a2 2 0 002 2h2a2 2 0 002-2m0 0V5a2 2 0 012-2h2a2 2 0 012 2v14a2 2 0 01-2 2h-2a2 2 0 01-2-2z"></path></svg>,
      roles: ['ITSM_ADMIN', 'ITSM_MANAGER']
    },
    {
      title: "Ürünler",
      path: "/products",
      icon: (
        <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M20 7l-8-4-8 4m16 0l-8 4m8-4v10l-8 4m0-10L4 7m8 4v10M4 7v10l8 4" />
        </svg>
      ),
      roles: ['ITSM_USER','ITSM_ADMIN']
    },
    {
      title: "Kullanıcılar",
      path: "/users",
      icon: (
        <FontAwesomeIcon icon={faUser}></FontAwesomeIcon>
      ),
      roles: ['ITSM_MANAGER','ITSM_ADMIN']
    }
  ];

  return (
    <>
      <aside className="fixed top-0 left-0 z-40 w-64 h-screen transition-transform bg-white border-r border-gray-200 sm:translate-x-0">
        <div className="h-full px-3 py-4 overflow-y-auto bg-gray-50 flex flex-col justify-between">
        <div>
          <Link to="/" className="flex items-center ps-2.5 mb-10">
            <span className="self-center text-2xl font-black text-blue-600 tracking-tighter">TicketFlow</span>
          </Link>

          <ul className="space-y-2 font-medium">
          {menuItems.map((item) => (
            // Yetki kontrolü: Kullanıcının rollerinden biri, menü elemanının rollerinde var mı?
            userRole.some((role: string) => item.roles.includes(role)) && (
              <li key={item.path}>
                <Link 
                  to={item.path} 
                  className="flex items-center p-3 text-gray-900 rounded-xl hover:bg-blue-50 hover:text-blue-600 transition-all group"
                >
                  <span className="text-gray-500 group-hover:text-blue-600">
                    {item.icon}
                  </span>
                  <span className="ms-3">{item.title}</span>
                </Link>
              </li>
            )
          ))}
        </ul>
        </div>

          {/* Profil ve Dropdown Alanı (En Alt) */}
          <div className="relative border-t border-gray-200 pt-4">
            <button 
              onClick={() => setIsDropdownOpen(!isDropdownOpen)}
              className="flex items-center w-full p-2 text-gray-900 rounded-xl hover:bg-gray-100 transition-all"
            >
              <img className="w-10 h-10 rounded-lg shadow-sm" src={`https://ui-avatars.com/api/?name=${user.name}&background=0D8ABC&color=fff`} alt="user" />
              <div className="flex-1 ms-3 text-left">
                <div className="text-sm font-bold truncate w-32">{user.name}</div>
                <div className="text-xs text-blue-600 font-medium uppercase tracking-wider">{activeRole.label}</div>
              </div>
              <svg className={`w-4 h-4 transition-transform ${isDropdownOpen ? 'rotate-180' : ''}`} fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M19 9l-7 7-7-7"></path></svg>
            </button>

            {/* Dropdown Menü */}
            {isDropdownOpen && (
              <div className="absolute bottom-20 left-4 w-56 bg-white rounded-2xl shadow-xl border border-gray-100 py-2 z-50 animate-in fade-in slide-in-from-bottom-2">
                <Link to="/profile" className="block px-4 py-3 text-sm text-gray-700 hover:bg-gray-50 font-medium border-b border-gray-50">Profil Ayarları</Link>
                <button 
                  onClick={() => { setIsLogoutModalOpen(true); setIsDropdownOpen(false); }}
                  className="w-full text-left px-4 py-3 text-sm text-red-600 hover:bg-red-50 font-bold"
                >
                  Güvenli Çıkış
                </button>
              </div>
            )}
          </div>
        </div>
      </aside>

      {/* Logout Modalı */}
      {isLogoutModalOpen && (
        <div className="fixed inset-0 z-[60] flex items-center justify-center bg-black/50 backdrop-blur-sm">
            <div className="bg-white p-8 rounded-3xl shadow-2xl max-w-sm w-full mx-4">
                <h3 className="text-xl font-black text-gray-800 mb-2">Çıkış Yapılsın mı?</h3>
                <p className="text-gray-500 mb-6 font-medium">Oturumunuz sonlandırılacak, kaydedilmemiş veriler kaybolabilir.</p>
                <div className="flex gap-3">
                    <button onClick={() => setIsLogoutModalOpen(false)} className="flex-1 py-3 bg-gray-100 text-gray-700 rounded-xl font-bold">Vazgeç</button>
                    <button onClick={() => keycloak.logout()} className="flex-1 py-3 bg-red-600 text-white rounded-xl font-bold shadow-lg shadow-red-200">Çıkış Yap</button>
                </div>
            </div>
        </div>
      )}
    </>
  );
};

export default Navbar;