import { ChangeEvent, FormEvent, useEffect, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faAlignLeft, faBoxOpen, faExclamationTriangle, faHeading, faInfoCircle, faLock, faSave, faTicketAlt } from "@fortawesome/free-solid-svg-icons";
import api, { getErrorMessage } from "../api/axiosInstance";
import { isStaff } from "../auth/roles";
import { ALLOWED_TRANSITIONS, TicketStatus, isFinalStatus, statusLabel } from "../utils/ticketStatus";
import { PRIORITIES, PRIORITY_LABELS, TicketPriority } from "../utils/ticketPriority";
import { ApiResponse, Product, Ticket } from "../types";
import { PageHeader } from "../components/ui/PageHeader";
import { Button } from "../components/ui/Button";
import { ErrorAlert, Loading, WarningAlert } from "../components/ui/Feedback";
import { FormField } from "../components/ui/FormField";
import { inputClass, selectClass, textareaClass } from "../components/ui/formStyles";

interface TicketForm {
    title: string;
    priority: TicketPriority;
    status: TicketStatus;
    description: string;
    productId: string;
}

const UpdateTicket = () => {
    const { uuid } = useParams<{ uuid: string }>();
    const navigate = useNavigate();
    const staff = isStaff();

    const [formData, setFormData] = useState<TicketForm>({ title: "", priority: "LOW", status: "NEW", description: "", productId: "" });
    const [currentStatus, setCurrentStatus] = useState<TicketStatus>("NEW");
    const [products, setProducts] = useState<Product[]>([]);
    const [loading, setLoading] = useState(true);
    const [isSubmitting, setIsSubmitting] = useState(false);
    const [error, setError] = useState<string | null>(null);

    useEffect(() => {
        Promise.all([
            api.get<ApiResponse<Ticket>>(`/tickets/${uuid}`),
            api.get<ApiResponse<Product[]>>("/products"),
        ])
            .then(([ticketRes, productsRes]) => {
                const ticket = ticketRes.data.data;
                setProducts(productsRes.data.data ?? []);
                setCurrentStatus(ticket.status);
                setFormData({
                    title: ticket.title || "",
                    priority: ticket.priority || "LOW",
                    status: ticket.status || "NEW",
                    description: ticket.description || "",
                    productId: ticket.productId ? ticket.productId.toString() : "",
                });
            })
            .catch(err => setError(getErrorMessage(err, "Bilet bilgileri yüklenemedi. Bilet silinmiş veya yetkiniz olmayabilir.")))
            .finally(() => setLoading(false));
    }, [uuid]);

    const handleChange = (e: ChangeEvent<HTMLInputElement | HTMLTextAreaElement | HTMLSelectElement>) => {
        const { name, value } = e.target;
        setFormData(prev => ({ ...prev, [name]: value }));
    };

    const handleSubmit = async (e: FormEvent<HTMLFormElement>) => {
        e.preventDefault();
        setIsSubmitting(true);
        setError(null);
        try {
            // Priority and status are only applied for staff; the backend ignores them for standard users
            await api.put(`/tickets/update/${uuid}`, {
                title: formData.title,
                description: formData.description,
                priority: formData.priority,
                status: staff ? formData.status : null,
                productId: formData.productId ? Number(formData.productId) : null,
            });
            navigate(`/tickets/${uuid}`);
        } catch (err) {
            setError(getErrorMessage(err, "Bilet güncellenirken beklenmeyen bir hata oluştu!"));
        } finally {
            setIsSubmitting(false);
        }
    };

    if (loading) return <Loading text="Bilet verileri getiriliyor..." />;

    const readOnly = isFinalStatus(currentStatus);
    const selectedProduct = products.find(p => String(p.id) === formData.productId);
    const statusOptions: TicketStatus[] = [currentStatus, ...(ALLOWED_TRANSITIONS[currentStatus] ?? [])];

    return (
        <div className="max-w-5xl mx-auto">
            <PageHeader
                backTo={`/tickets/${uuid}`}
                backLabel="Bilet Detayına Dön"
                icon={faTicketAlt}
                iconColor="bg-gray-900"
                title={`Bileti Düzenle: #${uuid?.substring(0, 8)}`}
                subtitle={staff ? "Biletin durumunu, önceliğini veya detaylarını güncelleyin." : "Biletinizin başlığını, açıklamasını veya ilgili ürününü güncelleyin."}
            />

            {error && <ErrorAlert message={error} className="mb-6" />}

            {readOnly ? (
                <div className="bg-white rounded-3xl p-8 border border-gray-100 shadow-sm text-center text-gray-600 font-bold flex flex-col items-center gap-3">
                    <FontAwesomeIcon icon={faLock} size="2x" className="text-gray-300" />
                    Bu bilet "{statusLabel(currentStatus)}" durumunda olduğu için düzenlenemez.
                </div>
            ) : (
                <div className="bg-white rounded-3xl p-6 sm:p-8 border border-gray-100 shadow-sm">
                    <form onSubmit={handleSubmit} className="space-y-6">
                        <FormField label="Başlık" icon={faHeading} required>
                            <input type="text" name="title" required value={formData.title} onChange={handleChange} className={inputClass} />
                        </FormField>

                        <div className={`grid grid-cols-1 gap-6 ${staff ? "md:grid-cols-3" : ""}`}>
                            {staff && (
                                <>
                                    {/* Current status plus the transitions the backend allows */}
                                    <FormField
                                        label="Durum"
                                        icon={faInfoCircle}
                                        iconColor="text-blue-400"
                                        hint={currentStatus === "NEW" ? "Yeni bilet, havuzdan üstlenilince veya atanınca \"İşlemde\" olur." : undefined}
                                    >
                                        <select name="status" value={formData.status} onChange={handleChange} className={selectClass}>
                                            {statusOptions.map(s => <option key={s} value={s}>{statusLabel(s)}</option>)}
                                        </select>
                                    </FormField>
                                    <FormField label="Öncelik" icon={faExclamationTriangle} iconColor="text-yellow-500">
                                        <select name="priority" value={formData.priority} onChange={handleChange} className={selectClass}>
                                            {PRIORITIES.map(p => <option key={p} value={p}>{PRIORITY_LABELS[p]}</option>)}
                                        </select>
                                    </FormField>
                                </>
                            )}

                            {/* Standard users only see their own products */}
                            <FormField label="İlgili Ürün" icon={faBoxOpen} iconColor="text-green-500">
                                <select name="productId" value={formData.productId} onChange={handleChange} className={inputClass}>
                                    <option value="">Ürün Yok</option>
                                    {products.map(product => (
                                        <option key={product.id} value={product.id}>{product.name} ({product.serialNumber})</option>
                                    ))}
                                </select>
                            </FormField>
                        </div>

                        {selectedProduct?.outOfWarranty && (
                            <WarningAlert>Garanti Dışı - Ücretlendirilebilir İşlem: "{selectedProduct.name}" ürününün garanti süresi dolmuş.</WarningAlert>
                        )}

                        <FormField label="Açıklama" icon={faAlignLeft} required>
                            <textarea name="description" required rows={6} value={formData.description} onChange={handleChange} className={textareaClass} />
                        </FormField>

                        <div className="pt-6 border-t border-gray-50 flex justify-end">
                            <Button type="submit" variant="dark" size="lg" icon={faSave} loading={isSubmitting} loadingText="Güncelleniyor..." className="w-full md:w-auto">
                                Değişiklikleri Kaydet
                            </Button>
                        </div>
                    </form>
                </div>
            )}
        </div>
    );
};

export default UpdateTicket;
