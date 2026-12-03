import { faArrowLeft, faBarcode, faBox, faCalendarPlus, faCheckCircle, faSave, faShieldAlt, faTag, faUser } from "@fortawesome/free-solid-svg-icons";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { ChangeEvent, FormEvent, useState } from "react";
import { useNavigate } from "react-router-dom";
import api from "../api/axiosInstance";
import { PRODUCT_STATUSES, PRODUCT_STATUS_LABELS } from "../utils/productStatus";

const CreateProduct = () => {
    const navigate = useNavigate();
    const [isSubmitting, setIsSubmitting] = useState(false);
    const [error, setError] = useState<string | null>(null);

    const [formData, setFormData] = useState({
        name: "",
        serialNumber: "",
        productType: "",
        purchaseDate: "",
        warrantyEndDate: "",
        status: "ACTIVE", // Product.Status enum varsayılanı
        ownerId: "" // Opsiyonel: Boş string null olarak gönderilecek
    });

    const handleChange = (e: ChangeEvent<HTMLInputElement | HTMLSelectElement>) => {
        const { name, value } = e.target;
        setFormData(prev => ({ ...prev, [name]: value }));
    };

    const handleSubmit = async (e: FormEvent) => {
        e.preventDefault();
        setIsSubmitting(true);
        setError(null);

        const payload = {
            ...formData,
            // ownerId boşsa null gönder, değilse sayıya çevir
            ownerId: formData.ownerId ? parseInt(formData.ownerId) : null,
            // LocalDateTime formatı için saniye ekle
            purchaseDate: formData.purchaseDate ? `${formData.purchaseDate}:00` : null,
            warrantyEndDate: formData.warrantyEndDate ? `${formData.warrantyEndDate}:00` : null
        };

        try{
            await api.post("/products/create", payload);
            navigate("/products");
        }
        catch(err: any){
            console.error("Ürün eklenirken hata oluştu:", err);
            setError(err.response?.data?.message || "Ürün oluşturulamadı. Lütfen bilgileri kontrol edin.");
        }
        finally {
            setIsSubmitting(false);
        }
    };

    return (
        <div className="max-w-4xl mx-auto p-6">
            {/* Header */}
            <div className="flex items-center justify-between mb-8">
                <button 
                    onClick={() => navigate(-1)}
                    className="flex items-center gap-2 text-gray-500 hover:text-blue-600 transition-colors font-bold"
                >
                    <FontAwesomeIcon icon={faArrowLeft} />
                    Geri Dön
                </button>
                <h1 className="text-3xl font-black text-gray-900 tracking-tight">Yeni Varlık Kaydı</h1>
            </div>

            <div className="bg-white rounded-[2.5rem] p-8 shadow-xl border border-gray-100">
                {error && (
                    <div className="mb-6 p-4 bg-red-50 border border-red-100 text-red-600 rounded-2xl font-bold text-sm">
                        {error}
                    </div>
                )}

                <form onSubmit={handleSubmit} className="space-y-6">
                    <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                        
                        {/* Ürün Adı */}
                        <div className="space-y-2">
                            <label className="text-xs font-black text-gray-400 uppercase tracking-widest ml-1">Ürün Adı</label>
                            <div className="relative">
                                <FontAwesomeIcon icon={faBox} className="absolute left-4 top-1/2 -translate-y-1/2 text-gray-400" />
                                <input
                                    required
                                    type="text"
                                    name="name"
                                    value={formData.name}
                                    onChange={handleChange}
                                    placeholder="Örn: MacBook Pro 16\"
                                    className="w-full pl-12 pr-5 py-4 rounded-2xl border border-gray-100 bg-gray-50 focus:bg-white focus:border-blue-500 focus:ring-4 focus:ring-blue-50 outline-none transition-all font-bold text-gray-700"
                                />
                            </div>
                        </div>

                        {/* Seri Numarası */}
                        <div className="space-y-2">
                            <label className="text-xs font-black text-gray-400 uppercase tracking-widest ml-1">Seri Numarası</label>
                            <div className="relative">
                                <FontAwesomeIcon icon={faBarcode} className="absolute left-4 top-1/2 -translate-y-1/2 text-gray-400" />
                                <input
                                    required
                                    type="text"
                                    name="serialNumber"
                                    value={formData.serialNumber}
                                    onChange={handleChange}
                                    placeholder="Örn: SN-12345678"
                                    className="w-full pl-12 pr-5 py-4 rounded-2xl border border-gray-100 bg-gray-50 focus:bg-white focus:border-blue-500 focus:ring-4 focus:ring-blue-50 outline-none transition-all font-bold text-gray-700"
                                />
                            </div>
                        </div>

                        {/* Ürün Tipi */}
                        <div className="space-y-2">
                            <label className="text-xs font-black text-gray-400 uppercase tracking-widest ml-1">Ürün Tipi</label>
                            <div className="relative">
                                <FontAwesomeIcon icon={faTag} className="absolute left-4 top-1/2 -translate-y-1/2 text-gray-400" />
                                <input
                                    required
                                    type="text"
                                    name="productType"
                                    value={formData.productType}
                                    onChange={handleChange}
                                    placeholder="Örn: Laptop, Monitör..."
                                    className="w-full pl-12 pr-5 py-4 rounded-2xl border border-gray-100 bg-gray-50 focus:bg-white focus:border-blue-500 focus:ring-4 focus:ring-blue-50 outline-none transition-all font-bold text-gray-700"
                                />
                            </div>
                        </div>

                        {/* Durum (Status) */}
                        <div className="space-y-2">
                            <label className="text-xs font-black text-gray-400 uppercase tracking-widest ml-1">Durum</label>
                            <div className="relative">
                                <FontAwesomeIcon icon={faCheckCircle} className="absolute left-4 top-1/2 -translate-y-1/2 text-gray-400" />
                                <select
                                    name="status"
                                    value={formData.status}
                                    onChange={handleChange}
                                    className="w-full pl-12 pr-5 py-4 rounded-2xl border border-gray-100 bg-gray-50 focus:bg-white focus:border-blue-500 focus:ring-4 focus:ring-blue-50 outline-none transition-all font-bold text-gray-700 appearance-none"
                                >
                                    {PRODUCT_STATUSES.map(s => (
                                        <option key={s} value={s}>{PRODUCT_STATUS_LABELS[s]}</option>
                                    ))}
                                </select>
                            </div>
                        </div>

                        {/* Satın Alım Tarihi */}
                        <div className="space-y-2">
                            <label className="text-xs font-black text-gray-400 uppercase tracking-widest ml-1">Satın Alım Tarihi</label>
                            <div className="relative">
                                <FontAwesomeIcon icon={faCalendarPlus} className="absolute left-4 top-1/2 -translate-y-1/2 text-gray-400" />
                                <input
                                    required
                                    type="datetime-local"
                                    name="purchaseDate"
                                    value={formData.purchaseDate}
                                    onChange={handleChange}
                                    className="w-full pl-12 pr-5 py-4 rounded-2xl border border-gray-100 bg-gray-50 focus:bg-white focus:border-blue-500 focus:ring-4 focus:ring-blue-50 outline-none transition-all font-bold text-gray-700"
                                />
                            </div>
                        </div>

                        {/* Garanti Bitiş Tarihi */}
                        <div className="space-y-2">
                            <label className="text-xs font-black text-gray-400 uppercase tracking-widest ml-1">Garanti Bitiş Tarihi</label>
                            <div className="relative">
                                <FontAwesomeIcon icon={faShieldAlt} className="absolute left-4 top-1/2 -translate-y-1/2 text-gray-400" />
                                <input
                                    required
                                    type="datetime-local"
                                    name="warrantyEndDate"
                                    value={formData.warrantyEndDate}
                                    onChange={handleChange}
                                    className="w-full pl-12 pr-5 py-4 rounded-2xl border border-gray-100 bg-gray-50 focus:bg-white focus:border-blue-500 focus:ring-4 focus:ring-blue-50 outline-none transition-all font-bold text-gray-700"
                                />
                            </div>
                        </div>

                        {/* Sahip ID (Owner ID) - Opsiyonel */}
                        <div className="space-y-2 md:col-span-2">
                            <label className="text-xs font-black text-gray-400 uppercase tracking-widest ml-1">Kullanıcı ID (Opsiyonel)</label>
                            <div className="relative">
                                <FontAwesomeIcon icon={faUser} className="absolute left-4 top-1/2 -translate-y-1/2 text-gray-400" />
                                <input
                                    type="number"
                                    name="ownerId"
                                    value={formData.ownerId}
                                    onChange={handleChange}
                                    placeholder="Atanacak kullanıcının ID'si (Boş bırakılabilir)"
                                    className="w-full pl-12 pr-5 py-4 rounded-2xl border border-gray-100 bg-gray-50 focus:bg-white focus:border-blue-500 focus:ring-4 focus:ring-blue-50 outline-none transition-all font-bold text-gray-700"
                                />
                            </div>
                        </div>
                    </div>

                    {/* Kaydet Butonu */}
                    <div className="pt-6 border-t border-gray-50 flex justify-end">
                        <button 
                            type="submit" 
                            disabled={isSubmitting}
                            className={`px-12 py-4 bg-blue-600 text-white rounded-2xl font-black flex items-center justify-center gap-3 transition-all ${isSubmitting ? 'opacity-70 cursor-not-allowed' : 'hover:bg-blue-700 hover:scale-105 shadow-xl shadow-blue-200'}`}
                        >
                            {isSubmitting ? (
                                <span className="animate-pulse text-sm uppercase tracking-widest">Kaydediliyor...</span>
                            ) : (
                                <>
                                    <FontAwesomeIcon icon={faSave} />
                                    Ürünü Kaydet
                                </>
                            )}
                        </button>
                    </div>

                </form>
            </div>
        </div>
    );
}

export default CreateProduct;