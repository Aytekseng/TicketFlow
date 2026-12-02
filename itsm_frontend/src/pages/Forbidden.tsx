import { faArrowLeft, faLock, faShieldAlt } from "@fortawesome/free-solid-svg-icons";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { Link } from "react-router-dom";

const Forbidden = () => {
    return(
        <div className="min-h-[80vh] flex items-center justify-center p-4">
            <div className="max-w-md w-full text-center">
                <div className="relative mb-8">
                    <div className="w-24 h-24 bg-red-100 rounded-3xl flex items-center justify-center mx-auto transform -rotate-12 shadow-lg shadow-red-100">
                        <FontAwesomeIcon icon={faLock} size="3x" className="text-red-600" />
                    </div>
                    <div className="absolute top-0 right-1/3 w-10 h-10 bg-white rounded-xl shadow-md flex items-center justify-center text-blue-600 animate-bounce">
                        <FontAwesomeIcon icon={faShieldAlt} />
                    </div>
                </div>
                <h1 className="text-5xl font-black text-gray-900 mb-4 tracking-tight">403</h1>
                <h2 className="text-2xl font-black text-gray-800 mb-3 uppercase italic">Yetkisiz Erişim!</h2>
                <p className="text-gray-500 font-medium mb-10 leading-relaxed">Üzgünüz, Bu sayfaya erişmek için yetkiniz bulunmamaktadır!</p>
                <Link
                    to="/" 
                    className="inline-flex items-center gap-2 bg-blue-600 text-white px-8 py-4 rounded-2xl font-black shadow-lg shadow-blue-200 hover:bg-blue-700 hover:-translate-y-1 transition-all"
                    >
                    <FontAwesomeIcon icon={faArrowLeft} />
                    Dashboard'a Geri Dön
                </Link>

                <div className="mt-12 text-gray-300 text-xs font-mono uppercase tracking-[0.2em]">
                    ITSM Security Protocol Active
                </div>
            </div>
        </div>
    );
};

export default Forbidden;