import React, { useState, useEffect, useCallback } from "react";
import api, { getErrorMessage } from "../api/axiosInstance";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faClock, faHistory, faPlus, faTimes, faSave } from '@fortawesome/free-solid-svg-icons';

interface WorklogProps {
    ticketUuid: string;
    isStaff: boolean;
}

const TicketWorklogs = ({ ticketUuid, isStaff }: WorklogProps) => {
    const [worklogs, setWorklogs] = useState<any[]>([]);
    const [isModalOpen, setIsModalOpen] = useState(false);
    const [loading, setLoading] = useState(true);
    const [formData, setFormData] = useState({ timeSpent: "", description: "" });

    // Efor kayıtlarını getir
    const fetchWorklogs = useCallback(() =>
        api.get(`/tickets/${ticketUuid}/worklogs`)
            .then(res => setWorklogs(res.data.data))
            .catch(err => console.error("Workloglar yüklenemedi:", err))
            .finally(() => setLoading(false)),
    [ticketUuid]);

    useEffect(() => {
        fetchWorklogs();
    }, [fetchWorklogs]);

    // Dakikayı insancıl formata çevir (Örn: 90 -> 1sa 30dk)
    const formatTime = (minutes: number) => {
        const h = Math.floor(minutes / 60);
        const m = minutes % 60;
        return h > 0 ? `${h}sa ${m}dk` : `${m}dk`;
    };

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        try {
            const payload = {
                timeSpent: Number(formData.timeSpent),
                description: formData.description
            };
            await api.post(`/tickets/${ticketUuid}/worklogs`, payload);
            setFormData({ timeSpent: "", description: "" });
            setIsModalOpen(false);
            fetchWorklogs(); // Listeyi tazele
        } catch (err) {
            alert(getErrorMessage(err, "Efor kaydedilemedi!"));
        }
    };

    if (loading) return <div className="text-sm text-gray-400 italic">Eforlar yükleniyor...</div>;

    return (
        <div className="mt-12 border-t border-gray-200 pt-8">
            <div className="flex justify-between items-center mb-6">
                <h3 className="text-xl font-black text-gray-800 flex items-center gap-3">
                    <FontAwesomeIcon icon={faHistory} className="text-blue-500" />
                    Efor Kayıtları ({worklogs.length})
                </h3>
                {isStaff && (
                    <button 
                        onClick={() => setIsModalOpen(true)}
                        className="bg-blue-600 text-white px-4 py-2 rounded-xl font-bold text-sm hover:bg-blue-700 transition-all flex items-center gap-2"
                    >
                        <FontAwesomeIcon icon={faPlus} />
                        Efor Ekle
                    </button>
                )}
            </div>

            {/* Kayıt Listesi */}
            <div className="space-y-4">
                {worklogs.length === 0 ? (
                    <p className="text-sm text-gray-500 italic">Bu bilet için henüz efor girilmemiş.</p>
                ) : (
                    worklogs.map((log: any) => (
                        <div key={log.id} className="bg-gray-50 p-4 rounded-2xl border border-gray-100 flex justify-between items-start">
                            <div>
                                <p className="text-gray-700 text-sm font-medium mb-2">{log.description}</p>
                                <div className="flex items-center gap-3">
                                    <span className="text-[10px] font-black uppercase bg-blue-100 text-blue-700 px-2 py-0.5 rounded-md">
                                        {log.agentName}
                                    </span>
                                    <span className="text-[10px] text-gray-400">
                                        {new Date(log.createdAt).toLocaleString()}
                                    </span>
                                </div>
                            </div>
                            <div className="bg-white px-3 py-1 rounded-lg border border-gray-200 shadow-sm text-blue-600 font-black text-xs flex items-center gap-1.5">
                                <FontAwesomeIcon icon={faClock} size="xs" />
                                {formatTime(log.timeSpent)}
                            </div>
                        </div>
                    ))
                )}
            </div>

            {/* Efor Ekleme Modalı */}
            {isModalOpen && (
                <div className="fixed inset-0 z-[80] flex items-center justify-center bg-black/50 backdrop-blur-sm p-4">
                    <form onSubmit={handleSubmit} className="bg-white p-8 rounded-3xl shadow-2xl max-w-md w-full animate-in zoom-in duration-200">
                        <div className="flex justify-between items-center mb-6">
                            <h3 className="text-xl font-black text-gray-800">Efor Kaydet</h3>
                            <button type="button" onClick={() => setIsModalOpen(false)} className="text-gray-400 hover:text-red-500">
                                <FontAwesomeIcon icon={faTimes} />
                            </button>
                        </div>
                        
                        <div className="space-y-4">
                            <div>
                                <label className="block text-xs font-black text-gray-400 uppercase mb-2">Harcanan Süre (Dakika)</label>
                                <input 
                                    type="number" 
                                    required
                                    min="1"
                                    value={formData.timeSpent}
                                    onChange={(e) => setFormData({...formData, timeSpent: e.target.value})}
                                    placeholder="Örn: 45"
                                    className="w-full p-4 bg-gray-50 border border-gray-200 rounded-xl outline-none focus:ring-2 focus:ring-blue-500"
                                />
                            </div>
                            <div>
                                <label className="block text-xs font-black text-gray-400 uppercase mb-2">Yapılan İşlem</label>
                                <textarea 
                                    required
                                    value={formData.description}
                                    onChange={(e) => setFormData({...formData, description: e.target.value})}
                                    className="w-full p-4 bg-gray-50 border border-gray-200 rounded-xl outline-none focus:ring-2 focus:ring-blue-500 h-32 resize-none"
                                    placeholder="Neler yaptınız?..."
                                />
                            </div>
                        </div>

                        <div className="flex gap-3 mt-8">
                            <button type="button" onClick={() => setIsModalOpen(false)} className="flex-1 py-3 bg-gray-100 text-gray-700 rounded-xl font-bold hover:bg-gray-200 transition-colors">Vazgeç</button>
                            <button type="submit" className="flex-1 py-3 bg-blue-600 text-white rounded-xl font-bold hover:bg-blue-700 shadow-lg shadow-blue-200 flex items-center justify-center gap-2">
                                <FontAwesomeIcon icon={faSave} />
                                Kaydet
                            </button>
                        </div>
                    </form>
                </div>
            )}
        </div>
    );
}

export default TicketWorklogs;