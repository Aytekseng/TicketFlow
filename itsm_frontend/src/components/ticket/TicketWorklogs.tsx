import { FormEvent, useState, useEffect, useCallback } from "react";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faClock, faHistory, faPlus, faSave } from "@fortawesome/free-solid-svg-icons";
import api, { getErrorMessage } from "../../api/axiosInstance";
import { formatDateTime } from "../../utils/ticketStatus";
import { ApiResponse, Worklog } from "../../types";
import { Badge } from "../ui/Badge";
import { Button } from "../ui/Button";
import { Modal } from "../ui/Modal";
import { ErrorAlert } from "../ui/Feedback";
import { FormField } from "../ui/FormField";
import { inputClass, textareaClass } from "../ui/formStyles";
import { useToast } from "../toast/toastContext";

interface WorklogProps {
    ticketUuid: string;
    isStaff: boolean;
    /** Closed or cancelled ticket: worklogs can be read but not added */
    readOnly?: boolean;
}

/** Minutes as a short human-readable text, e.g. 90 -> "1sa 30dk". */
const formatTime = (minutes: number) => {
    const h = Math.floor(minutes / 60);
    const m = minutes % 60;
    return h > 0 ? `${h}sa ${m}dk` : `${m}dk`;
};

const EMPTY_FORM = { timeSpent: "", description: "" };

const TicketWorklogs = ({ ticketUuid, isStaff, readOnly = false }: WorklogProps) => {
    const toast = useToast();
    const [worklogs, setWorklogs] = useState<Worklog[]>([]);
    const [isModalOpen, setIsModalOpen] = useState(false);
    const [loading, setLoading] = useState(true);
    const [loadError, setLoadError] = useState<string | null>(null);
    const [isSaving, setIsSaving] = useState(false);
    const [formData, setFormData] = useState(EMPTY_FORM);

    const fetchWorklogs = useCallback(() =>
        api.get<ApiResponse<Worklog[]>>(`/tickets/${ticketUuid}/worklogs`)
            .then(res => setWorklogs(res.data.data))
            .catch(err => setLoadError(getErrorMessage(err, "Efor kayıtları yüklenemedi.")))
            .finally(() => setLoading(false)),
    [ticketUuid]);

    useEffect(() => {
        fetchWorklogs();
    }, [fetchWorklogs]);

    const closeModal = useCallback(() => setIsModalOpen(false), []);

    const handleSubmit = async (e: FormEvent) => {
        e.preventDefault();
        setIsSaving(true);
        try {
            await api.post(`/tickets/${ticketUuid}/worklogs`, {
                timeSpent: Number(formData.timeSpent),
                description: formData.description,
            });
            setFormData(EMPTY_FORM);
            setIsModalOpen(false);
            toast.success("Efor kaydedildi.");
            fetchWorklogs();
        } catch (err) {
            toast.error(getErrorMessage(err, "Efor kaydedilemedi!"));
        } finally {
            setIsSaving(false);
        }
    };

    if (loading) return <div className="mt-12 text-sm text-gray-400 italic">Eforlar yükleniyor...</div>;

    return (
        <div className="mt-12 border-t border-gray-200 pt-8">
            <div className="flex flex-wrap justify-between items-center gap-3 mb-6">
                <h3 className="text-xl font-black text-gray-800 flex items-center gap-3">
                    <FontAwesomeIcon icon={faHistory} className="text-blue-500" />
                    Efor Kayıtları ({worklogs.length})
                </h3>
                {isStaff && !readOnly && (
                    <Button size="sm" icon={faPlus} onClick={() => setIsModalOpen(true)}>Efor Ekle</Button>
                )}
            </div>

            {loadError && <ErrorAlert message={loadError} className="mb-4" />}

            <div className="space-y-4">
                {worklogs.length === 0 ? (
                    <p className="text-sm text-gray-500 italic">Bu bilet için henüz efor girilmemiş.</p>
                ) : (
                    worklogs.map(log => (
                        <div key={log.id} className="bg-gray-50 p-4 rounded-2xl border border-gray-100 flex justify-between items-start gap-3">
                            <div className="min-w-0">
                                <p className="text-gray-700 text-sm font-medium mb-2 whitespace-pre-line">{log.description}</p>
                                <div className="flex flex-wrap items-center gap-3">
                                    <Badge size="xs" color="bg-blue-100 text-blue-700 border-blue-100">{log.agentName}</Badge>
                                    <span className="text-[10px] text-gray-400">{formatDateTime(log.createdAt)}</span>
                                </div>
                            </div>
                            <div className="shrink-0 bg-white px-3 py-1 rounded-lg border border-gray-200 shadow-sm text-blue-600 font-black text-xs flex items-center gap-1.5">
                                <FontAwesomeIcon icon={faClock} size="xs" />
                                {formatTime(log.timeSpent)}
                            </div>
                        </div>
                    ))
                )}
            </div>

            <Modal open={isModalOpen} onClose={closeModal} title="Efor Kaydet" size="md">
                <form onSubmit={handleSubmit} className="space-y-4">
                    <FormField label="Harcanan Süre (Dakika)" required>
                        <input
                            type="number"
                            required
                            min="1"
                            value={formData.timeSpent}
                            onChange={(e) => setFormData({ ...formData, timeSpent: e.target.value })}
                            placeholder="Örn: 45"
                            className={inputClass}
                        />
                    </FormField>
                    <FormField label="Yapılan İşlem" required>
                        <textarea
                            required
                            rows={5}
                            value={formData.description}
                            onChange={(e) => setFormData({ ...formData, description: e.target.value })}
                            className={textareaClass}
                            placeholder="Neler yaptınız?..."
                        />
                    </FormField>
                    <div className="flex gap-3 pt-4">
                        <Button variant="secondary" fullWidth onClick={closeModal}>Vazgeç</Button>
                        <Button type="submit" fullWidth icon={faSave} loading={isSaving} loadingText="Kaydediliyor...">Kaydet</Button>
                    </div>
                </form>
            </Modal>
        </div>
    );
};

export default TicketWorklogs;
