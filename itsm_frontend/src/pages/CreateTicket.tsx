import { ChangeEvent, FormEvent, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { faAlignLeft, faBoxOpen, faExclamationTriangle, faHeading, faPaperPlane, faTicketAlt } from "@fortawesome/free-solid-svg-icons";
import api, { getErrorMessage } from "../api/axiosInstance";
import { PRIORITIES, PRIORITY_LABELS, TicketPriority } from "../utils/ticketPriority";
import { ApiResponse, Product } from "../types";
import { PageHeader } from "../components/ui/PageHeader";
import { Button } from "../components/ui/Button";
import { ErrorAlert, WarningAlert } from "../components/ui/Feedback";
import { FormField } from "../components/ui/FormField";
import { inputClass, selectClass, textareaClass } from "../components/ui/formStyles";

interface TicketForm {
    title: string;
    priority: TicketPriority;
    description: string;
    productId: string;
}

const CreateTicket = () => {
    const navigate = useNavigate();
    const [formData, setFormData] = useState<TicketForm>({ title: "", priority: "LOW", description: "", productId: "" });
    const [products, setProducts] = useState<Product[]>([]);
    const [isSubmitting, setIsSubmitting] = useState(false);
    const [error, setError] = useState<string | null>(null);

    useEffect(() => {
        api.get<ApiResponse<Product[]>>("/products")
            .then(response => setProducts(response.data.data))
            .catch(err => setError(getErrorMessage(err, "Ürün listesi yüklenemedi; bileti ürün seçmeden açabilirsiniz.")));
    }, []);

    const selectedProduct = products.find(p => String(p.id) === formData.productId);

    const handleChange =(e: ChangeEvent<HTMLInputElement | HTMLTextAreaElement | HTMLSelectElement>) => {
        const { name, value } = e.target;
        setFormData(prev => ({ ...prev, [name]: value }));
    };

    const handleSubmit = async (e: FormEvent<HTMLFormElement>) => {
        e.preventDefault();
        setIsSubmitting(true);
        setError(null);
        try {
            await api.post("/tickets/create", {
                title: formData.title,
                priority: formData.priority,
                description: formData.description,
                productId: formData.productId ? Number(formData.productId) : null,
            });
            navigate("/");
        } catch (err) {
            setError(getErrorMessage(err, "Bilet oluşturulurken hata oluştu!"));
        } finally {
            setIsSubmitting(false);
        }
    };

    return (
        <div className="max-w-4xl mx-auto">
            <PageHeader
                backTo="/"
                backLabel="Dashboard'a Dön"
                icon={faTicketAlt}
                title="Yeni Bilet Oluştur"
                subtitle="Destek talebinizi detaylı bir şekilde açıklayın."
            />

            {error && <ErrorAlert message={error} className="mb-6" />}

            <div className="bg-white rounded-3xl p-6 sm:p-8 border border-gray-100 shadow-sm">
                <form onSubmit={handleSubmit} className="space-y-6">
                    <FormField label="Başlık" icon={faHeading} required>
                        <input type="text" name="title" required value={formData.title} onChange={handleChange}
                            placeholder="Örn: Bilgisayarım açılmıyor" className={inputClass} />
                    </FormField>

                    <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                        <FormField label="Önem Derecesi" icon={faExclamationTriangle} required>
                            <select name="priority" value={formData.priority} onChange={handleChange} className={selectClass}>
                                {PRIORITIES.map(p => <option key={p} value={p}>{PRIORITY_LABELS[p]}</option>)}
                            </select>
                        </FormField>
                        <FormField label="İlgili Ürün / Varlık" icon={faBoxOpen}>
                            <select name="productId" value={formData.productId} onChange={handleChange} className={inputClass}>
                                <option value="">Ürün Seçilmedi (Opsiyonel)</option>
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
                        <textarea name="description" required rows={5} value={formData.description} onChange={handleChange}
                            placeholder="Yaşadığınız sorunu detaylı bir şekilde anlatın..." className={textareaClass} />
                    </FormField>

                    <div className="pt-4 border-t border-gray-50">
                        <Button type="submit" size="lg" icon={faPaperPlane} loading={isSubmitting} loadingText="Oluşturuluyor..." className="w-full md:w-auto">
                            Talebi Gönder
                        </Button>
                    </div>
                </form>
            </div>
        </div>
    );
};

export default CreateTicket;
