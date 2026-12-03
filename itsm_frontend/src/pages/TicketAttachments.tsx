import { useState, useEffect, useCallback } from "react";
import api, { getErrorMessage } from "../api/axiosInstance";

interface Props {
    ticketUuid: string;
    isAdmin: boolean;
}

const TicketAttachments = ({ ticketUuid, isAdmin }: Props) => {
    const [attachments, setAttachments] = useState<any[]>([]);
    const [selectedFiles, setSelectedFiles] = useState<File[]>([]);
    const [uploadStatus, setUploadStatus] = useState<{ type: 'success' | 'error', message: string } | null>(null);
    const [isUploading, setIsUploading] = useState(false);
    
    // Dosya Silme Modalı State'leri
    const [isAttachDeleteModalOpen, setIsAttachDeleteModalOpen] = useState(false);
    const [attachToDelete, setAttachToDelete] = useState<number | null>(null);

    // Sadece bu bileşene ait olan dosyaları çeken fonksiyon
    const fetchAttachments = useCallback(async () => {
        try {
            const response = await api.get(`/attachments/ticket/${ticketUuid}`);
            setAttachments(response.data.data);
        } catch (err) {
            console.error("Dosyalar çekilirken hata:", err);
        }
    }, [ticketUuid]);

    useEffect(() => {
        if (ticketUuid) fetchAttachments();
    }, [ticketUuid, fetchAttachments]);

    const handleDownload = async (attachmentId: number, fileName: string) => {
        try {
            const response = await api.get(`/attachments/${attachmentId}/download`, {
                responseType: 'blob'
            });

            const url = window.URL.createObjectURL(new Blob([response.data]));
            const link = document.createElement('a');
            link.href = url;
            link.setAttribute('download', fileName);
            document.body.appendChild(link);
            link.click();
            link.remove();
            window.URL.revokeObjectURL(url);
        } catch (err) {
            console.error("İndirme hatası: ", err);
            setUploadStatus({ type: 'error', message: 'Dosya indirilemedi!' });
            setTimeout(() => setUploadStatus(null), 3000);
        }
    };

    const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
        if(e.target.files){
            setSelectedFiles(Array.from(e.target.files));
        }
    };

    const handleUploadFiles = async () => {
        if(selectedFiles.length === 0) return;
        setIsUploading(true);
        setUploadStatus(null);

        const fromData = new FormData();
        selectedFiles.forEach(file => {
            fromData.append("file", file); 
        });

        try {
            await api.post(`/attachments/ticket/${ticketUuid}`, fromData, {
                headers: { "Content-Type": "multipart/form-data"}
            });

            setUploadStatus({ type: 'success', message: 'Dosyalar başarıyla yüklendi!'});
            setSelectedFiles([]);
            fetchAttachments();

            setTimeout(() => setUploadStatus(null), 5000);
        } catch(err) {
            setUploadStatus({ type: 'error', message: getErrorMessage(err, 'Dosya yüklenemedi, lütfen tekrar deneyin!')});
        } finally {
            setIsUploading(false);
        }
    };

    const openAttachDeleteModal = (id: number) => {
        setAttachToDelete(id);
        setIsAttachDeleteModalOpen(true);
    };

    const confirmDeleteAttachment = async () => {
        if (!attachToDelete) return;
        try {
            await api.delete(`/attachments/${attachToDelete}`);
            setIsAttachDeleteModalOpen(false);
            setAttachToDelete(null);
            setUploadStatus({ type: 'success', message: 'Dosya başarıyla silindi.' });
            fetchAttachments();
            setTimeout(() => setUploadStatus(null), 3000);
        } catch(err) {
            console.error("Dosya silme hatası:", err);
            setUploadStatus({ type: 'error', message: 'Dosya silinirken hata oluştu.' });
            setIsAttachDeleteModalOpen(false);
            setAttachToDelete(null);
        }
    };

    return (
        <div className="mt-6">
            {/* Başarı/Hata Toast Mesajı */}
            {uploadStatus?.type === 'success' && (
                <div className="fixed top-24 right-8 z-[100] bg-green-600 text-white px-6 py-4 rounded-2xl shadow-2xl flex items-center gap-3 animate-in slide-in-from-right duration-300">
                    <svg className="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="3" d="M5 13l4 4L19 7" />
                    </svg>
                    <span className="font-bold">{uploadStatus.message}</span>
                </div>
            )}

            {/* Listeleme Alanı */}
            {attachments.length > 0 && (
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                    {attachments.map((file) => (
                        <div key={file.id} className="flex items-center justify-between p-4 bg-white rounded-2xl border border-gray-100 shadow-sm hover:shadow-md transition-all group">
                            <div className="flex items-center gap-3 overflow-hidden">
                                <div className="p-2.5 bg-blue-50 rounded-xl">
                                    <svg className="w-5 h-5 text-blue-600" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                                        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M15.172 7l-6.586 6.586a2 2 0 102.828 2.828l6.414-6.586a4 4 0 00-5.656-5.656l-6.415 6.585a6 6 0 108.486 8.486L20.5 13" />
                                    </svg>
                                </div>
                                <div className="flex flex-col truncate">
                                    <span className="text-sm font-bold text-gray-800 truncate">{file.fileName}</span>
                                    <span className="text-[10px] text-gray-400 font-bold uppercase tracking-wider">{file.fileSize ? `${(file.fileSize / 1024).toFixed(1)} KB` : 'Dosya'}</span>
                                </div>
                            </div>

                            <div className="flex items-center gap-1">
                                <button onClick={() => handleDownload(file.id, file.fileName)} className="p-2 text-gray-400 hover:text-blue-600 transition-colors" title="İndir">
                                    <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M4 16v1a2 2 0 002 2h12a2 2 0 002-2v-1m-4-4l-4 4m0 0l-4-4m4 4V4" /></svg>
                                </button>

                                {isAdmin && (
                                    <button onClick={() => openAttachDeleteModal(file.id)} className="p-2 text-gray-300 hover:text-red-600 transition-colors" title="Dosyayı Sil">
                                        <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v3M4 7h16" /></svg>
                                    </button>
                                )}
                            </div>
                        </div>
                    ))}
                </div>
            )}

            {/* Yükleme Alanı */}
            <div className="mt-6 p-4 border-2 border-dashed border-gray-200 rounded-2xl bg-gray-50">
                <div className="flex items-center justify-between">
                    <label className="flex items-center gap-2 cursor-pointer bg-white px-4 py-2 rounded-xl border border-gray-200 hover:bg-gray-100 transition-all">
                        <svg className="w-5 h-5 text-blue-600" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M15.172 7l-6.586 6.586a2 2 0 102.828 2.828l6.414-6.586a4 4 0 00-5.656-5.656l-6.415 6.585a6 6 0 108.486 8.486L20.5 13" /></svg>
                        <span className="text-sm font-bold text-gray-700">Dosya Seç</span>
                        <input type="file" multiple onChange={handleFileChange} className="hidden" />
                    </label>
        
                    {selectedFiles.length > 0 && (
                        <button onClick={handleUploadFiles} disabled={isUploading} className="bg-blue-600 text-white px-6 py-2 rounded-xl font-black text-sm hover:bg-blue-700 shadow-md shadow-blue-100 disabled:opacity-50">
                            {isUploading ? "Yükleniyor..." : `${selectedFiles.length} Dosyayı Yükle`}
                        </button>
                    )}
                </div>

                {selectedFiles.length > 0 && (
                    <div className="mt-3 flex flex-wrap gap-2">
                        {selectedFiles.map((file, idx) => (
                            <span key={idx} className="bg-blue-100 text-blue-700 px-3 py-1 rounded-full text-xs font-bold">{file.name}</span>
                        ))}
                    </div>
                )}
                {uploadStatus?.type === 'error' && (
                    <div className="mt-3 flex items-center gap-2 text-red-600 font-bold text-xs animate-pulse">
                        <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M12 8v4m0 4h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z" /></svg>
                        {uploadStatus.message}
                    </div>
                )}
            </div>

            {/* Dosya Silme Modalı */}
            {isAttachDeleteModalOpen && (
                <div className="fixed inset-0 z-[70] flex items-center justify-center bg-black/50 backdrop-blur-sm p-4">
                    <div className="bg-white p-8 rounded-3xl shadow-2xl max-w-sm w-full animate-in fade-in zoom-in duration-200">
                        <div className="w-16 h-16 bg-red-100 rounded-2xl flex items-center justify-center mb-6">
                            <svg className="w-8 h-8 text-red-600" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v3M4 7h16" /></svg>
                        </div>
                        <h3 className="text-xl font-black text-gray-800 mb-2">Dosya Silinsin mi?</h3>
                        <p className="text-gray-500 mb-8 font-medium">Bu dosya sistemden kalıcı olarak silinecek. Emin misiniz?</p>
                        <div className="flex gap-3">
                            <button onClick={() => {setIsAttachDeleteModalOpen(false); setAttachToDelete(null); }} className="flex-1 py-3 bg-gray-100 text-gray-700 rounded-xl font-bold hover:bg-gray-200 transition-colors">Vazgeç</button>
                            <button onClick={confirmDeleteAttachment} className="flex-1 py-3 bg-red-600 text-white rounded-xl font-bold hover:bg-red-700 shadow-lg shadow-red-200 transition-all">Sil gitsin!</button>
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
};

export default TicketAttachments;