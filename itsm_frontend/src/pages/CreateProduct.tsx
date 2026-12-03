import { ChangeEvent, FormEvent, useState } from "react";
import { useNavigate } from "react-router-dom";
import { faBarcode, faBox, faCalendarPlus, faCheckCircle, faSave, faShieldAlt, faTag, faUser } from "@fortawesome/free-solid-svg-icons";
import api, { getErrorMessage } from "../api/axiosInstance";
import { PRODUCT_STATUSES, PRODUCT_STATUS_LABELS, ProductStatus } from "../utils/productStatus";
import { PageHeader } from "../components/ui/PageHeader";
import { Button } from "../components/ui/Button";
import { ErrorAlert } from "../components/ui/Feedback";
import { FormField } from "../components/ui/FormField";
import { inputClass, selectClass } from "../components/ui/formStyles";

interface ProductForm {
    name: string;
    serialNumber: string;
    productType: string;
    purchaseDate: string;
    warrantyEndDate: string;
    status: ProductStatus;
    ownerId: string;
}

const CreateProduct = () => {
    const navigate = useNavigate();
    const [isSubmitting, setIsSubmitting] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const [formData, setFormData] = useState<ProductForm>({
        name: "", serialNumber: "", productType: "", purchaseDate: "", warrantyEndDate: "", status: "ACTIVE", ownerId: ""
    });

    const handleChange = (e: ChangeEvent<HTMLInputElement | HTMLSelectElement>) => {
        const { name, value } = e.target;
        setFormData(prev => ({ ...prev, [name]: value }));
    };

    const handleSubmit = async (e: FormEvent) => {
        e.preventDefault();
        setIsSubmitting(true);
        setError(null);
        try {
            await api.post("/products/create", {
                ...formData,
                // Empty owner means "in stock"
                ownerId: formData.ownerId ? Number(formData.ownerId) : null,
                // LocalDateTime expects seconds
                purchaseDate: formData.purchaseDate ? `${formData.purchaseDate}:00` : null,
                warrantyEndDate: formData.warrantyEndDate ? `${formData.warrantyEndDate}:00` : null,
            });
            navigate("/products");
        } catch (err) {
            setError(getErrorMessage(err, "Ürün oluşturulamadı. Lütfen bilgileri kontrol edin."));
        } finally {
            setIsSubmitting(false);
        }
    };

    return (
        <div className="max-w-4xl mx-auto">
            <PageHeader backTo="/products" backLabel="Envantere Dön" icon={faBox} title="Yeni Varlık Kaydı" />

            {error && <ErrorAlert message={error} className="mb-6" />}

            <div className="bg-white rounded-3xl p-6 sm:p-8 shadow-sm border border-gray-100">
                <form onSubmit={handleSubmit} className="space-y-6">
                    <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                        <FormField label="Ürün Adı" icon={faBox} required>
                            <input required type="text" name="name" value={formData.name} onChange={handleChange}
                                placeholder='Örn: MacBook Pro 16"' className={inputClass} />
                        </FormField>
                        <FormField label="Seri Numarası" icon={faBarcode} required>
                            <input required type="text" name="serialNumber" value={formData.serialNumber} onChange={handleChange}
                                placeholder="Örn: SN-12345678" className={inputClass} />
                        </FormField>
                        <FormField label="Ürün Tipi" icon={faTag} required>
                            <input required type="text" name="productType" value={formData.productType} onChange={handleChange}
                                placeholder="Örn: Laptop, Monitör..." className={inputClass} />
                        </FormField>
                        <FormField label="Durum" icon={faCheckCircle} iconColor="text-green-500">
                            <select name="status" value={formData.status} onChange={handleChange} className={selectClass}>
                                {PRODUCT_STATUSES.map(s => (
                                    <option key={s} value={s}>{PRODUCT_STATUS_LABELS[s]}</option>
                                ))}
                            </select>
                        </FormField>
                        <FormField label="Satın Alım Tarihi" icon={faCalendarPlus} required>
                            <input required type="datetime-local" name="purchaseDate" value={formData.purchaseDate} onChange={handleChange} className={inputClass} />
                        </FormField>
                        <FormField label="Garanti Bitiş Tarihi" icon={faShieldAlt} iconColor="text-blue-400" required>
                            <input required type="datetime-local" name="warrantyEndDate" value={formData.warrantyEndDate} onChange={handleChange} className={inputClass} />
                        </FormField>
                        <FormField label="Kullanıcı ID (Opsiyonel)" icon={faUser} iconColor="text-purple-400" className="md:col-span-2">
                            <input type="number" name="ownerId" value={formData.ownerId} onChange={handleChange}
                                placeholder="Atanacak kullanıcının ID'si (Boş bırakılabilir)" className={inputClass} />
                        </FormField>
                    </div>

                    <div className="pt-6 border-t border-gray-50 flex justify-end">
                        <Button type="submit" size="lg" icon={faSave} loading={isSubmitting} loadingText="Kaydediliyor..." className="w-full md:w-auto">
                            Ürünü Kaydet
                        </Button>
                    </div>
                </form>
            </div>
        </div>
    );
};

export default CreateProduct;
