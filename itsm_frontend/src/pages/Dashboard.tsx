import { useEffect, useState } from "react";
import api from '../api/axiosInstance.ts';
import { Link, useNavigate } from "react-router-dom";
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';
import { faTicketAlt, faExclamationCircle, faClock, faClipboardList, faInbox, faArrowRight, faPlus, faEdit } from '@fortawesome/free-solid-svg-icons';
import keycloak from "../auth/keycloak.ts";

interface Ticket {
  id: number;
  uuid: string;
  title: string;
  description: string;
  priority: string;
  status: string;
  assignedToId: number | null;
  productId: number | null;
}

const Dashboard = () => {
  const navigate = useNavigate();
  const [tickets, setTickets] = useState<Ticket[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const fetchTickets = async () => {
      try {
        const response = await api.get('/tickets');
        setTickets(response.data.data);
      } catch (err) {
        console.error("Error during fetch to tickets: ", err);
        setError("Biletler yüklenemedi. Sunucu bağlantısı reddedildi!");
      } finally {
        setLoading(false);
      }
    };
    fetchTickets();
  }, []);

  const user_roles = keycloak.tokenParsed?.realm_access?.roles;

  const getPriorityBadge = (priority: string) => {
    const colors = {
      HIGH: "bg-red-100 text-red-700 border-red-200",
      MEDIUM: "bg-yellow-100 text-yellow-700 border-yellow-200",
      LOW: "bg-green-100 text-green-700 border-green-200",
    };
    return (
      <span className={`px-3 py-1 rounded-full text-[10px] font-black uppercase border ${colors[priority as keyof typeof colors] || "bg-gray-100 text-gray-700"}`}>
        {priority}
      </span>
    );
  };

  const getStatusBadge = (status: string) => {
      const colors = {
          NEW: "text-blue-600 bg-blue-50",
          IN_PROGRESS: "text-orange-600 bg-orange-50",
          RESOLVED: "text-green-600 bg-green-50",
          CLOSED: "text-gray-600 bg-gray-50"
      };
      return (
          <span className={`px-3 py-1 rounded-xl text-xs font-black uppercase tracking-wider ${colors[status as keyof typeof colors] || "text-gray-600 bg-gray-50"}`}>
              {status}
          </span>
      )
  }

  if (loading) return (
      <div className="flex justify-center items-center min-h-[60vh]">
          <div className="p-10 text-center font-black text-blue-600 animate-pulse italic text-lg">Biletler taranıyor...</div>
      </div>
  );
  if (error) return <div className="max-w-3xl mx-auto p-10 text-center text-red-500 font-bold bg-red-50 rounded-2xl m-8 border border-red-100">{error}</div>;

  return(
    <div className="max-w-7xl mx-auto py-8 px-4">
      <div className="flex items-center gap-4 mb-10">
        <div className="w-14 h-14 bg-blue-600 rounded-2xl flex items-center justify-center text-white shadow-lg shadow-gray-200 transform transition-transform hover:scale-105">
            <FontAwesomeIcon icon={faClipboardList} size="xl" />
        </div>
        <div>
            <h1 className="text-3xl font-black text-gray-900">Biletlerim</h1>
            <p className="text-gray-500 font-medium italic mt-1">Sistemdeki aktif ve geçmiş talepleriniz.</p>
        </div>
        <Link to="/tickets/create" className="flex items-center gap-2 bg-blue-600 text-white px-5 py-2.5 rounded-xl font-bold hover:bg-blue-700 transition-all shadow-lg shadow-blue-200">
          <FontAwesomeIcon icon={faPlus}></FontAwesomeIcon>
            Yeni Bilet Oluştur
        </Link>
      </div>
      {tickets.length === 0 ? (
        <div className="bg-white rounded-[2.5rem] p-20 border border-gray-100 shadow-sm flex flex-col items-center text-center">
          <div className="w-20 h-20 bg-gray-50 rounded-full flex items-center justify-center mb-6 text-gray-300">
                <FontAwesomeIcon icon={faInbox} size="2x" />
            </div>
            <h2 className="text-2xl font-black text-gray-800 mb-2">Henüz Bir Bilet Yok!</h2>
            <p className="text-gray-500 font-medium max-w-sm">
                Sistemde size ait veya atanmış herhangi bir destek talebi bulunmuyor.
            </p>
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          {tickets.map((ticket) => (
            <div key={ticket.uuid} className="relative group">
              <Link 
                  to={`/tickets/${ticket.uuid}`} 
                  key={ticket.uuid} 
                  className="bg-white rounded-3xl p-6 border border-gray-100 shadow-sm hover:shadow-xl hover:border-blue-100 transition-all duration-300 group flex flex-col h-full"
              >
                <div className="flex justify-between items-start mb-4">
                  <div className="flex items-center gap-2">
                      <span className="text-xs font-black text-gray-400 bg-gray-50 px-2 py-1 rounded-lg">#{ticket.uuid.substring(0,8)}</span>
                      {getPriorityBadge(ticket.priority)}
                  </div>
                  {user_roles?.includes('ITSM_MANAGER') && (
                  <div className="flex items-center gap-2">
                      <button 
                        onClick={(e) => {
                        e.preventDefault(); 
                        e.stopPropagation();
                        navigate(`/tickets/update/${ticket.uuid}`);
                      }}
                        className="p-2 text-gray-400 hover:text-blue-600 transition-colors"
                        title="Düzenle"
                      >
                        <FontAwesomeIcon icon={faEdit} size="sm" />
                      </button>
                      <div className="w-8 h-8 rounded-full bg-blue-50 text-blue-600 flex items-center justify-center group-hover:bg-blue-600 group-hover:text-white transition-colors">
                          <FontAwesomeIcon icon={faTicketAlt} className="text-sm" />
                      </div>
                  </div>
                  )}
                  {user_roles?.includes('ITSM_ADMIN') && (
                  <div className="flex items-center gap-2">
                      <button 
                        onClick={(e) => {
                        e.preventDefault(); 
                        e.stopPropagation();
                        navigate(`/tickets/update/${ticket.uuid}`);
                      }}
                        className="p-2 text-gray-400 hover:text-blue-600 transition-colors"
                        title="Düzenle"
                      >
                        <FontAwesomeIcon icon={faEdit} size="sm" />
                      </button>
                      <div className="w-8 h-8 rounded-full bg-blue-50 text-blue-600 flex items-center justify-center group-hover:bg-blue-600 group-hover:text-white transition-colors">
                          <FontAwesomeIcon icon={faTicketAlt} className="text-sm" />
                      </div>
                  </div>
                  )}
                </div>
                <div className="flex-1">
                    <h2 className="text-lg font-black text-gray-900 mb-2 group-hover:text-blue-600 transition-colors line-clamp-1">
                      {ticket.title}
                    </h2>
                    <p className="text-gray-500 mb-6 font-medium text-sm line-clamp-2 leading-relaxed">
                        {ticket.description}
                    </p>
                </div>
                <div className="flex justify-between items-center pt-4 border-t border-gray-50 mt-auto">
                  <div className="flex items-center gap-1.5">
                    <FontAwesomeIcon icon={faClock} className="text-gray-400 text-xs" />
                    {getStatusBadge(ticket.status)}
                  </div>
                  <div className="text-blue-600 text-sm font-bold flex items-center gap-2 opacity-0 group-hover:opacity-100 transform translate-x-[-10px] group-hover:translate-x-0 transition-all">
                      İncele
                      <FontAwesomeIcon icon={faArrowRight} />
                  </div>
                </div>
              </Link>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};

export default Dashboard;