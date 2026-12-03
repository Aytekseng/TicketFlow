import { useState, useEffect, useCallback } from "react";
import { faTrashAlt } from "@fortawesome/free-solid-svg-icons";
import api, { getErrorMessage } from "../../api/axiosInstance";
import { formatDateTime } from "../../utils/ticketStatus";
import { ApiResponse, Comment } from "../../types";
import { Badge } from "../ui/Badge";
import { Button, IconButton } from "../ui/Button";
import { ConfirmDialog } from "../ui/Modal";
import { ErrorAlert } from "../ui/Feedback";
import { textareaClass } from "../ui/formStyles";

interface Props {
    ticketUuid: string;
    isStaff: boolean;
    isAdmin: boolean;
    currentUserId: number | null;
    /** Closed or cancelled ticket: comments can be read but not added */
    readOnly?: boolean;
}

const TicketComments = ({ ticketUuid, isStaff, isAdmin, currentUserId, readOnly = false }: Props) => {
    const [comments, setComments] = useState<Comment[]>([]);
    const [commentText, setCommentText] = useState("");
    const [isInternal, setIsInternal] = useState(false);
    const [isSending, setIsSending] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const [commentToDelete, setCommentToDelete] = useState<number | null>(null);
    const [isDeleting, setIsDeleting] = useState(false);

    const fetchComments = useCallback(() =>
        api.get<ApiResponse<Comment[]>>(`/tickets/${ticketUuid}/comments`)
            .then(response => setComments(response.data.data))
            .catch(err => setError(getErrorMessage(err, "Yorumlar yüklenemedi."))),
    [ticketUuid]);

    useEffect(() => {
        if (ticketUuid) fetchComments();
    }, [ticketUuid, fetchComments]);

    const handleAddComment = async () => {
        if (!commentText.trim()) return;
        setIsSending(true);
        try {
            await api.post(`/tickets/${ticketUuid}/comments`, {
                content: commentText,
                isInternal: isStaff ? isInternal : false,
            });
            setCommentText("");
            setIsInternal(false);
            setError(null);
            fetchComments();
        } catch (err) {
            setError(getErrorMessage(err, "Yorum eklenemedi."));
        } finally {
            setIsSending(false);
        }
    };

    const confirmDelete = async () => {
        if (commentToDelete === null) return;
        setIsDeleting(true);
        try {
            await api.delete(`/tickets/comments/${commentToDelete}`);
            setError(null);
            fetchComments();
        } catch (err) {
            setError(getErrorMessage(err, "Yorum silinemedi."));
        } finally {
            setIsDeleting(false);
            setCommentToDelete(null);
        }
    };

    const canDelete = (comment: Comment) =>
        isAdmin || (currentUserId !== null && comment.userId === currentUserId);

    return (
        <>
            <div className="mt-12 border-t border-gray-200 pt-8">
                <h3 className="text-xl font-black text-gray-800 mb-6">Yorumlar ({comments.length})</h3>
                {error && <ErrorAlert message={error} onClose={() => setError(null)} className="mb-4" />}
                <div className="space-y-4">
                    {comments.length === 0 ? (
                        <p className="text-sm text-gray-500 italic">Henüz yorum yapılmamış.</p>
                    ) : (
                        comments.map(comment => (
                            <div key={comment.id} className="bg-white p-5 rounded-2xl shadow-sm border border-gray-100">
                                <div className="flex flex-wrap justify-between items-center gap-2 mb-3">
                                    <div className="flex items-center gap-3">
                                        <span className="font-bold text-gray-800">{comment.fullName || "Bilinmiyor"}</span>
                                        {comment.type === "INTERNAL" && (
                                            <Badge size="xs" color="bg-orange-100 text-orange-700 border-orange-200">İç Not</Badge>
                                        )}
                                    </div>
                                    <div className="flex items-center gap-1">
                                        <span className="text-xs font-mono text-gray-400">{formatDateTime(comment.createdAt)}</span>
                                        {canDelete(comment) && (
                                            <IconButton icon={faTrashAlt} label="Yorumu Sil" tone="danger" onClick={() => setCommentToDelete(comment.id)} />
                                        )}
                                    </div>
                                </div>
                                <p className="text-gray-600 text-sm leading-relaxed whitespace-pre-line">{comment.content}</p>
                            </div>
                        ))
                    )}
                </div>
            </div>

            {!readOnly && (
            <div className="mt-8 bg-white p-6 rounded-2xl shadow-sm border border-gray-100">
                <h3 className="text-lg font-bold text-gray-800 mb-4">Yorum Ekle</h3>
                <textarea
                    value={commentText}
                    onChange={(e) => setCommentText(e.target.value)}
                    className={textareaClass}
                    placeholder="Yorumunuzu buraya yazın..."
                    rows={3}
                />
                <div className="flex flex-wrap items-center justify-between gap-4 mt-4">
                    {isStaff ? (
                        <div className="flex flex-wrap items-center gap-4">
                            <label className="flex items-center gap-2 cursor-pointer">
                                <input type="radio" name="internal_toggle" checked={!isInternal} onChange={() => setIsInternal(false)} className="w-4 h-4 text-blue-600" />
                                <span className="text-sm font-medium text-gray-600">Müşteriye görünür</span>
                            </label>
                            <label className="flex items-center gap-2 cursor-pointer">
                                <input type="radio" name="internal_toggle" checked={isInternal} onChange={() => setIsInternal(true)} className="w-4 h-4 text-orange-600" />
                                <span className="text-sm font-medium text-orange-600">İç not (sadece ekip)</span>
                            </label>
                        </div>
                    ) : <span />}
                    <Button onClick={handleAddComment} loading={isSending} loadingText="Gönderiliyor..." disabled={!commentText.trim()}>
                        Gönder
                    </Button>
                </div>
            </div>
            )}

            <ConfirmDialog
                open={commentToDelete !== null}
                title="Yorum silinsin mi?"
                message="Bu işlem geri alınamaz. Yorum sistem kayıtlarından kalıcı olarak kaldırılacaktır."
                icon={faTrashAlt}
                confirmLabel="Sil"
                loading={isDeleting}
                onConfirm={confirmDelete}
                onCancel={() => setCommentToDelete(null)}
            />
        </>
    );
};

export default TicketComments;
