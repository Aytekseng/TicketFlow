import { ChangeEvent, FormEvent, useEffect, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { faBarcode, faBox, faCalendarPlus, faCheckCircle, faSave, faShieldAlt, faTag, faUser } from "@fortawesome/free-solid-svg-icons";
import api, { getErrorMessage } from "../api/axiosInstance";
import { PRODUCT_STATUSES, PRODUCT_STATUS_LABELS, ProductStatus } from "../utils/productStatus";
import { ApiResponse, Product, User } from "../types";
import { PageHeader } from "../components/ui/PageHeader";
import { Button } from "../components/ui/Button";
import { ErrorAlert, Loading } from "../components/ui/Feedback";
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

/** "2024-05-01T10:00:00" -> "2024-05-01T10:00" for datetime-local inputs */
const toInputDate = (value: string | null) => value ? value.substring(0, 16) : "";

const UpdateProduct = () => {
    const { id } = useParams<{ id: string }>();
    const navigate = useNavigate();

    const [formData, setFormData] = useState<ProductForm>({
        name: "", serialNumber: "", productType: "", purchaseDate: "", warrantyEndDate: "", status: "ACTIVE", ownerId: ""
    });
    const [users, setUsers] = useState<User[]>([]);
    const [loading, setLoading] = useState(true);
    const [isSubmitting, setIsSubmitting] = useState(false);
    const [error, setError] = useState<string | null>(null);

    useEffect(() => {
        Promise.all([
            api.get<ApiResponse<Product>>(`/products/${id}`),
            api.get<ApiResponse<User[]>>("/users"),
        ])
            .then(([productRes, usersRes]) => {
                const product = productRes.data.data;
                setUsers(usersRes.data.data ?? []);
                setFormData({
                    name: product.name || "",
                    serialNumber: product.serialNumber || "",
                    productType: product.productType || "",
                    purchaseDate: toInputDate(product.purchaseDate),
                    warrantyEndDate: toInputDate(product.warrantyEndDate),
                    status: product.status || "ACTIVE",
                    ownerId: product.ownerId ? product.ownerId.toString() : "",
                });
            })
            .catch(err => setError(getErrorMessage(err, "Ürün bilgileri getirilemedi.")))
            .finally(() => setLoading(false));
    }, [id]);

    const handleChange = (e: ChangeEvent<HTMLInputElement | HTMLSelectElement>) => {
        const { name, value } = e.target;
        setFormData(prev => ({ ...prev, [name]: value }));
    };

    const handleSubmit = async (e: FormEvent<HTMLFormElement>) => {
        e.preventDefault();
        setIsSubmitting(true);
        setError(null);
        try {
            await api.put(`/products/update/${id}`, {
                ...formData,
                ownerId: formData.ownerId ? Number(formData.ownerId) : null,
                // LocalDateTime expects seconds
                purchaseDate: formData.purchaseDate ? `${formData.purchaseDate}:00` : null,
                warrantyEndDate: formData.warrantyEndDate ? `${formData.warrantyEndDate}:00` : null,
            });
            navigate(`/products/${id}`);
        } catch (err) {
            setError(getErrorMessage(err, "Güncelleme sırasında bir hata oluştu."));
        } finally {
            setIsSubmitting(false);
        }
    };

    if (loading) return <Loading text="Varlık verileri taranıyor..." />;

    return (
        <div className="max-w-5xl mx-auto">
            <PageHeader
                backTo={`/products/${id}`}
                icon={faBox}
                title="Varlığı Düzenle"
                subtitle={`${formData.name} - ${formData.serialNumber}`}
            />

            {error && <ErrorAlert message={error} className="mb-6" />}

            <div className="bg-white rounded-3xl p-6 sm:p-8 border border-gray-100 shadow-sm">
                <form onSubmit={handleSubmit} className="space-y-6">
                    <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                        <FormField label="Ürün Adı" icon={faBox} required>
                            <input type="text" name="name" required value={formData.name} onChange={handleChange} className={inputClass} />
                        </FormField>
                        <FormField label="Seri Numarası" icon={faBarcode} required>
                            <input type="text" name="serialNumber" required value={formData.serialNumber} onChange={handleChange} className={inputClass} />
                        </FormField>
                        <FormField label="Ürün Tipi" icon={faTag} required>
                            <input type="text" name="productType" required value={formData.productType} onChange={handleChange} className={inputClass} />
                        </FormField>
                        <FormField label="Durum" icon={faCheckCircle} iconColor="text-green-500">
                            <select name="status" value={formData.status} onChange={handleChange} className={selectClass}>
                                {PRODUCT_STATUSES.map(s => (
                                    <option key={s} value={s}>{PRODUCT_STATUS_LABELS[s]}</option>
                                ))}
                            </select>
                        </FormField>
                        <FormField label="Satın Alım Tarihi" icon={faCalendarPlus} required>
                            <input type="datetime-local" name="purchaseDate" required value={formData.purchaseDate} onChange={handleChange} className={inputClass} />
                        </FormField>
                        <FormField label="Garanti Bitiş Tarihi" icon={faShieldAlt} iconColor="text-blue-400" required>
                            <input type="datetime-local" name="warrantyEndDate" required value={formData.warrantyEndDate} onChange={handleChange} className={inputClass} />
                        </FormField>
                        <FormField label="Zimmetlenen Kullanıcı" icon={faUser} iconColor="text-purple-400" className="md:col-span-2">
                            <select name="ownerId" value={formData.ownerId} onChange={handleChange} className={inputClass}>
                                {users.map(u => (
                                    <option key={u.id} value={u.id}>{u.fullName} ({u.email})</option>
                                ))}
                            </select>
                        </FormField>
                    </div>

                    <div className="pt-6 border-t border-gray-50 flex justify-end">
                        <Button type="submit" variant="dark" size="lg" icon={faSave} loading={isSubmitting} loadingText="Güncelleniyor..." className="w-full md:w-auto">
                            Değişiklikleri Kaydet
                        </Button>
                    </div>
                </form>
            </div>
        </div>
    );
};

export default UpdateProduct;
