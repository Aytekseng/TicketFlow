import { useState, useEffect, useCallback } from "react";
import api, { getErrorMessage } from "../api/axiosInstance";
import { formatDateTime } from "../utils/ticketStatus";

interface Props {
    ticketUuid: string;
    isStaff: boolean;
    isAdmin: boolean;
    currentUserId: number | null;
}

const TicketComments = ({ ticketUuid, isStaff, isAdmin, currentUserId }: Props) => {
    const [comments, setComments] = useState<any[]>([]);
    const [commentText, setCommentText] = useState("");
    const [isInternal, setIsInternal] = useState(false);
    const [error, setError] = useState<string | null>(null);
    
    // Yorum Silme Modalı State'leri
    const [isDeleteModalOpen, setIsDeleteModalOpen] = useState(false);
    const [commentToDelete, setCommentToDelete] = useState<number | null>(null);

    // Yorumları Çeken Fonksiyon
    const fetchComments = useCallback(() =>
        api.get(`/tickets/${ticketUuid}/comments`)
            .then(response => setComments(response.data.data))
            .catch(err => setError(getErrorMessage(err, "Yorumlar yüklenemedi."))),
    [ticketUuid]);

    useEffect(() => {
        if (ticketUuid) fetchComments();
    }, [ticketUuid, fetchComments]);

    const handleAddComment = async () => {
        if (!commentText.trim()) return;
        try {
            const payload = {
                content: commentText,
                isInternal: isStaff ? isInternal : false,
            };

            await api.post(`/tickets/${ticketUuid}/comments`, payload);

            setCommentText("");
            setIsInternal(false);
            setError(null);
            fetchComments();
        } catch (err) {
            setError(getErrorMessage(err, "Yorum eklenemedi."));
        }
    };

    const openDeleteModal = (commentId: number) => {
        setCommentToDelete(commentId);
        setIsDeleteModalOpen(true);
    };

    const confirmDelete = async () => {
        if (!commentToDelete) return;
        try {
            await api.delete(`/tickets/comments/${commentToDelete}`);
            setIsDeleteModalOpen(false);
            setCommentToDelete(null);
            setError(null);
            fetchComments();
        } catch (err) {
            setIsDeleteModalOpen(false);
            setError(getErrorMessage(err, "Yorum silinemedi."));
        }
    };

    return (
        <>
            {/* Yorumları Listeleme Alanı */}
            <div className="mt-12 border-t border-gray-200 pt-8">
                <h3 className="text-xl font-black text-gray-800 mb-6">Yorumlar ({comments.length})</h3>
                {error && (
                    <div className="mb-4 p-3 bg-red-50 text-red-700 rounded-xl border border-red-100 text-sm font-bold">{error}</div>
                )}
                <div className="space-y-4">
                    {comments.length === 0 ? (
                        <p className="text-sm text-gray-500 italic">Henüz yorum yapılmamış.</p>
                    ) : (
                        comments.map((comment: any) => (
                            <div key={comment.id} className="bg-white p-5 rounded-2xl shadow-sm border border-gray-100">
                                <div className="flex justify-between items-center mb-3">
                                    <div className="flex items-center gap-3">
                                        <span className="font-bold text-gray-800">{comment.fullName || 'Bilinmiyor'}</span>
                                        {comment.type === 'INTERNAL' && (
                                            <span className="px-2 py-0.5 bg-orange-100 text-orange-700 text-[10px] font-black uppercase tracking-wider rounded-md border border-orange-200">
                                                İç Not
                                            </span>
                                        )}
                                    </div>
                                    <span className="text-xs font-mono text-gray-400">{formatDateTime(comment.createdAt)}</span>
                                    {(isAdmin || (currentUserId !== null && comment.userId === currentUserId)) && (
                                        <button 
                                            onClick={() => openDeleteModal(comment.id)}
                                            className="text-red-400 hover:text-red-600 transition-colors p-1"
                                            title="Yorumu Sil"
                                        >
                                            <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v3M4 7h16" /></svg>
                                        </button>
                                    )}
                                </div>
                                <p className="text-gray-600 text-sm leading-relaxed">{comment.content}</p>
                            </div>
                        ))
                    )}
                </div>
            </div>

            {/* Yorum Ekleme Alanı */}
            <div className="mt-8 bg-white p-6 rounded-2xl shadow-sm border border-gray-100">
                <h3 className="text-lg font-bold text-gray-800 mb-4">Yorum Ekle</h3>
                <textarea 
                    value={commentText}
                    onChange={(e) => setCommentText(e.target.value)}
                    className="w-full p-4 bg-gray-50 border border-gray-200 rounded-xl focus:ring-2 focus:ring-blue-500 outline-none transition-all"
                    placeholder="Yorumunuzu buraya yazın..."
                    rows={3}
                />
                <div className="flex items-center justify-between mt-4">
                    {isStaff && (
                        <div className="flex items-center gap-4">
                            <label className="flex items-center gap-2 cursor-pointer">
                                <input 
                                    type="radio"
                                    name="internal_toggle"
                                    checked={isInternal === false}
                                    onChange={() => setIsInternal(false)}
                                    className="w-4 h-4 text-blue-600"
                                />
                                <span className="text-sm font-medium text-gray-600">Müşteriye görünür</span>
                            </label>
                            <label className="flex items-center gap-2 cursor-pointer">
                                <input 
                                    type="radio" 
                                    name="internal_toggle"
                                    checked={isInternal === true} 
                                    onChange={() => setIsInternal(true)}
                                    className="w-4 h-4 text-orange-600"
                                />
                                <span className="text-sm font-medium text-orange-600">İç not (sadece ekip)</span>
                            </label>
                        </div>
                    )}
                    
                    <button 
                        onClick={handleAddComment}
                        className="px-8 py-3 bg-blue-600 text-white font-black rounded-xl shadow-lg shadow-blue-200 hover:bg-blue-700 hover:-translate-y-0.5 transition-all"
                        >
                        Gönder
                    </button>
                </div>
            </div>

            {/* Yorum Silme Modalı */}
            {isDeleteModalOpen && (
                <div className="fixed inset-0 z-[70] flex items-center justify-center bg-black/50 backdrop-blur-sm p-4">
                    <div className="bg-white p-8 rounded-3xl shadow-2xl max-w-sm w-full animate-in fade-in zoom-in duration-200">
                        <div className="w-16 h-16 bg-red-100 rounded-2xl flex items-center justify-center mb-6">
                            <svg className="w-8 h-8 text-red-600" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v3M4 7h16" />
                            </svg>
                        </div>
                        <h3 className="text-xl font-black text-gray-800 mb-2">Yorum Silinsin mi?</h3>
                        <p className="text-gray-500 mb-8 font-medium">Bu işlem geri alınamaz. Yorum sistem kayıtlarından kalıcı olarak kaldırılacaktır.</p>
                        <div className="flex gap-3">
                            <button 
                                onClick={() => setIsDeleteModalOpen(false)} 
                                className="flex-1 py-3 bg-gray-100 text-gray-700 rounded-xl font-bold hover:bg-gray-200 transition-colors"
                            >
                                Vazgeç
                            </button>
                            <button 
                                onClick={confirmDelete} 
                                className="flex-1 py-3 bg-red-600 text-white rounded-xl font-bold hover:bg-red-700 shadow-lg shadow-red-200 transition-all"
                            >
                                Sil
                            </button>
                        </div>
                    </div>
                </div>
            )}
        </>
    );
};

export default TicketComments;