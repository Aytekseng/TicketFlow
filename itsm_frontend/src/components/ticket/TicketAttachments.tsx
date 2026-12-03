import { ChangeEvent, useState, useEffect, useCallback } from "react";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faDownload, faPaperclip, faTrashAlt } from "@fortawesome/free-solid-svg-icons";
import api, { getErrorMessage } from "../../api/axiosInstance";
import { ApiResponse, Attachment } from "../../types";
import { Button, IconButton } from "../ui/Button";
import { ConfirmDialog } from "../ui/Modal";
import { useToast } from "../toast/toastContext";

interface Props {
    ticketUuid: string;
    isAdmin: boolean;
    /** Closed or cancelled ticket: files can be downloaded but not uploaded */
    readOnly?: boolean;
}

const formatSize = (bytes: number | null) => bytes ? `${(bytes / 1024).toFixed(1)} KB` : "Dosya";

const TicketAttachments = ({ ticketUuid, isAdmin, readOnly = false }: Props) => {
    const toast = useToast();
    const [attachments, setAttachments] = useState<Attachment[]>([]);
    const [selectedFiles, setSelectedFiles] = useState<File[]>([]);
    const [isUploading, setIsUploading] = useState(false);
    const [attachToDelete, setAttachToDelete] = useState<number | null>(null);
    const [isDeleting, setIsDeleting] = useState(false);

    const fetchAttachments = useCallback(() =>
        api.get<ApiResponse<Attachment[]>>(`/attachments/ticket/${ticketUuid}`)
            .then(response => setAttachments(response.data.data))
            .catch(err => toast.error(getErrorMessage(err, "Dosyalar yüklenemedi."))),
    [ticketUuid, toast]);

    useEffect(() => {
        if (ticketUuid) fetchAttachments();
    }, [ticketUuid, fetchAttachments]);

    const handleDownload = async (attachmentId: number, fileName: string) => {
        try {
            const response = await api.get<Blob>(`/attachments/${attachmentId}/download`, { responseType: "blob" });
            const url = window.URL.createObjectURL(new Blob([response.data]));
            const link = document.createElement("a");
            link.href = url;
            link.setAttribute("download", fileName);
            document.body.appendChild(link);
            link.click();
            link.remove();
            window.URL.revokeObjectURL(url);
        } catch (err) {
            toast.error(getErrorMessage(err, "Dosya indirilemedi!"));
        }
    };

    const handleFileChange = (e: ChangeEvent<HTMLInputElement>) => {
        if (e.target.files) setSelectedFiles(Array.from(e.target.files));
    };

    const handleUploadFiles = async () => {
        if (selectedFiles.length === 0) return;
        setIsUploading(true);
        const formData = new FormData();
        selectedFiles.forEach(file => formData.append("file", file));

        try {
            await api.post(`/attachments/ticket/${ticketUuid}`, formData, {
                headers: { "Content-Type": "multipart/form-data" }
            });
            toast.success("Dosyalar başarıyla yüklendi!");
            setSelectedFiles([]);
            fetchAttachments();
        } catch (err) {
            toast.error(getErrorMessage(err, "Dosya yüklenemedi, lütfen tekrar deneyin!"));
        } finally {
            setIsUploading(false);
        }
    };

    const confirmDeleteAttachment = async () => {
        if (attachToDelete === null) return;
        setIsDeleting(true);
        try {
            await api.delete(`/attachments/${attachToDelete}`);
            toast.success("Dosya silindi.");
            fetchAttachments();
        } catch (err) {
            toast.error(getErrorMessage(err, "Dosya silinirken hata oluştu."));
        } finally {
            setIsDeleting(false);
            setAttachToDelete(null);
        }
    };

    return (
        <div className="mt-6">
            {attachments.length > 0 && (
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                    {attachments.map(file => (
                        <div key={file.id} className="flex items-center justify-between gap-2 p-4 bg-white rounded-2xl border border-gray-100 shadow-sm hover:shadow-md transition-all">
                            <div className="flex items-center gap-3 overflow-hidden">
                                <div className="p-2.5 bg-blue-50 rounded-xl text-blue-600">
                                    <FontAwesomeIcon icon={faPaperclip} />
                                </div>
                                <div className="flex flex-col truncate">
                                    <span className="text-sm font-bold text-gray-800 truncate" title={file.fileName}>{file.fileName}</span>
                                    <span className="text-[10px] text-gray-400 font-bold uppercase tracking-wider">{formatSize(file.fileSize)}</span>
                                </div>
                            </div>
                            <div className="flex items-center gap-1 shrink-0">
                                <IconButton icon={faDownload} label="İndir" onClick={() => handleDownload(file.id, file.fileName)} />
                                {isAdmin && (
                                    <IconButton icon={faTrashAlt} label="Dosyayı Sil" tone="danger" onClick={() => setAttachToDelete(file.id)} />
                                )}
                            </div>
                        </div>
                    ))}
                </div>
            )}

            {!readOnly && (
            <div className="mt-6 p-4 border-2 border-dashed border-gray-200 rounded-2xl bg-gray-50">
                <div className="flex flex-wrap items-center justify-between gap-3">
                    <label className="flex items-center gap-2 cursor-pointer bg-white px-4 py-2 rounded-xl border border-gray-200 hover:bg-gray-100 transition-all">
                        <FontAwesomeIcon icon={faPaperclip} className="text-blue-600" />
                        <span className="text-sm font-bold text-gray-700">Dosya Seç</span>
                        <input type="file" multiple onChange={handleFileChange} className="hidden" />
                    </label>
                    {selectedFiles.length > 0 && (
                        <Button size="sm" onClick={handleUploadFiles} loading={isUploading} loadingText="Yükleniyor...">
                            {selectedFiles.length} Dosyayı Yükle
                        </Button>
                    )}
                </div>
                {selectedFiles.length > 0 && (
                    <div className="mt-3 flex flex-wrap gap-2">
                        {selectedFiles.map((file, idx) => (
                            <span key={idx} className="bg-blue-100 text-blue-700 px-3 py-1 rounded-full text-xs font-bold">{file.name}</span>
                        ))}
                    </div>
                )}
            </div>
            )}

            <ConfirmDialog
                open={attachToDelete !== null}
                title="Dosya silinsin mi?"
                message="Bu dosya sistemden kalıcı olarak silinecek."
                icon={faTrashAlt}
                confirmLabel="Sil"
                loading={isDeleting}
                onConfirm={confirmDeleteAttachment}
                onCancel={() => setAttachToDelete(null)}
            />
        </div>
    );
};

export default TicketAttachments;
