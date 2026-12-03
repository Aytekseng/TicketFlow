import { useState } from "react";
import { Link, NavLink } from "react-router-dom";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faBars, faBoxes, faChartBar, faChevronDown, faHeadset, faLayerGroup, faTicketAlt, faTimes, faUser, IconDefinition } from "@fortawesome/free-solid-svg-icons";
import keycloak from "../auth/keycloak";
import { ALL_ROLES, ROLES, STAFF_ROLES, getRoles } from "../auth/roles";
import { TokenProfile } from "../types";
import { primaryRole, roleLabel } from "../utils/roleLabels";
import { Button } from "./ui/Button";
import { Modal } from "./ui/Modal";

interface MenuItem {
    title: string;
    path: string;
    icon: IconDefinition;
    roles: string[];
}

const MENU_ITEMS: MenuItem[] = [
    { title: "Biletler", path: "/", icon: faTicketAlt, roles: ALL_ROLES },
    { title: "Bilet Havuzu", path: "/pool", icon: faLayerGroup, roles: STAFF_ROLES },
    { title: "Ajanlar", path: "/agents", icon: faHeadset, roles: [ROLES.MANAGER, ROLES.ADMIN] },
    { title: "Ürünler", path: "/products", icon: faBoxes, roles: ALL_ROLES },
    { title: "Kullanıcılar", path: "/users", icon: faUser, roles: [ROLES.MANAGER, ROLES.ADMIN] },
    { title: "Raporlar", path: "/reports", icon: faChartBar, roles: [ROLES.MANAGER, ROLES.ADMIN] },
];

/** Sidebar on large screens, slide-in drawer with a top bar on small screens. */
const Navbar = () => {
    const [isMenuOpen, setIsMenuOpen] = useState(false);
    const [isDropdownOpen, setIsDropdownOpen] = useState(false);
    const [isLogoutModalOpen, setIsLogoutModalOpen] = useState(false);
    // Token is already parsed when the app renders (main.tsx), so read it directly
    const [user] = useState<TokenProfile | null>(() => (keycloak.tokenParsed as TokenProfile | undefined) ?? null);

    if (!user) return null;

    const roles = getRoles();
    const visibleItems = MENU_ITEMS.filter(item => item.roles.some(role => roles.includes(role)));
    const closeMenu = () => { setIsMenuOpen(false); setIsDropdownOpen(false); };

    return (
        <>
            {/* Top bar (small screens) */}
            <header className="lg:hidden fixed top-0 inset-x-0 z-30 h-16 bg-white border-b border-gray-200 flex items-center justify-between px-4">
                <Link to="/" className="text-xl font-black text-blue-600 tracking-tighter">TicketFlow</Link>
                <button type="button" onClick={() => setIsMenuOpen(true)} aria-label="Menüyü aç" className="p-2 text-gray-600 hover:text-blue-600">
                    <FontAwesomeIcon icon={faBars} size="lg" />
                </button>
            </header>

            {/* Backdrop for the drawer */}
            {isMenuOpen && (
                <div className="lg:hidden fixed inset-0 z-40 bg-black/40" onClick={closeMenu} aria-hidden="true" />
            )}

            <aside className={`fixed top-0 left-0 z-50 w-64 h-screen bg-gray-50 border-r border-gray-200 transition-transform lg:translate-x-0 ${isMenuOpen ? "translate-x-0" : "-translate-x-full"}`}>
                <div className="h-full px-3 py-4 overflow-y-auto flex flex-col justify-between">
                    <div>
                        <div className="flex items-center justify-between mb-10 ps-2.5">
                            <Link to="/" onClick={closeMenu} className="text-2xl font-black text-blue-600 tracking-tighter">TicketFlow</Link>
                            <button type="button" onClick={closeMenu} aria-label="Menüyü kapat" className="lg:hidden p-2 text-gray-400 hover:text-red-500">
                                <FontAwesomeIcon icon={faTimes} />
                            </button>
                        </div>

                        <ul className="space-y-2 font-medium">
                            {visibleItems.map(item => (
                                <li key={item.path}>
                                    <NavLink
                                        to={item.path}
                                        end={item.path === "/"}
                                        onClick={closeMenu}
                                        className={({ isActive }) =>
                                            `flex items-center p-3 rounded-xl transition-all ${isActive ? "bg-blue-50 text-blue-600" : "text-gray-900 hover:bg-blue-50 hover:text-blue-600"}`}
                                    >
                                        <FontAwesomeIcon icon={item.icon} className="w-5" />
                                        <span className="ms-3">{item.title}</span>
                                    </NavLink>
                                </li>
                            ))}
                        </ul>
                    </div>

                    <div className="relative border-t border-gray-200 pt-4">
                        <button
                            type="button"
                            onClick={() => setIsDropdownOpen(!isDropdownOpen)}
                            className="flex items-center w-full p-2 text-gray-900 rounded-xl hover:bg-gray-100 transition-all"
                        >
                            <img className="w-10 h-10 rounded-lg shadow-sm" src={`https://ui-avatars.com/api/?name=${encodeURIComponent(user.name ?? "")}&background=0D8ABC&color=fff`} alt="" />
                            <div className="flex-1 ms-3 text-left min-w-0">
                                <div className="text-sm font-bold truncate">{user.name}</div>
                                <div className="text-xs text-blue-600 font-medium uppercase tracking-wider">{roleLabel(primaryRole(roles))}</div>
                            </div>
                            <FontAwesomeIcon icon={faChevronDown} className={`w-3 transition-transform ${isDropdownOpen ? "rotate-180" : ""}`} />
                        </button>

                        {isDropdownOpen && (
                            <div className="absolute bottom-20 left-4 w-56 bg-white rounded-2xl shadow-xl border border-gray-100 py-2 z-50">
                                <Link to="/profile" onClick={closeMenu} className="block px-4 py-3 text-sm text-gray-700 hover:bg-gray-50 font-medium border-b border-gray-50">Profil</Link>
                                <button
                                    type="button"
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

            <Modal
                open={isLogoutModalOpen}
                onClose={() => setIsLogoutModalOpen(false)}
                title="Çıkış yapılsın mı?"
                footer={
                    <>
                        <Button variant="secondary" fullWidth onClick={() => setIsLogoutModalOpen(false)}>Vazgeç</Button>
                        <Button variant="danger" fullWidth onClick={() => keycloak.logout()}>Çıkış Yap</Button>
                    </>
                }
            >
                <p className="text-gray-500 font-medium">Oturumunuz sonlandırılacak, kaydedilmemiş veriler kaybolabilir.</p>
            </Modal>
        </>
    );
};

export default Navbar;
