import { ChangeEvent, FormEvent, useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import api, { getErrorMessage } from "../api/axiosInstance";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faArrowLeft, faBarcode, faBox, faCalendarPlus, faCheckCircle, faSave, faShieldAlt, faTag, faUser } from "@fortawesome/free-solid-svg-icons";
import { PRODUCT_STATUSES, PRODUCT_STATUS_LABELS } from "../utils/productStatus";

const UpdateProduct = () => {
    const { id } = useParams<{ id: string }>();
    const navigate = useNavigate();

    const [formData, setFormData] = useState({
        name: "",
        serialNumber: "",
        productType: "",
        purchaseDate: "",
        warrantyEndDate: "",
        status: "ACTIVE",
        ownerId: ""
    });

    const [users, setUsers] = useState<any[]>([]);
    const [loading, setLoading] = useState(true);
    const [isSubmitting, setIsSubmitting] = useState(false);
    const [error, setError] = useState<string | null>(null);

    useEffect(() => {
        const fetchInitialData = async () =>{
            try{
                const [productRes, usersRes] = await Promise.all([
                        api.get(`/products/${id}`),
                        api.get(`/users`)
                    ]);
                const product = productRes.data.data;
                const fetchedUsers = usersRes.data.data || usersRes.data;
                setUsers(Array.isArray(fetchedUsers) ? fetchedUsers : []);
    
                const formatDateForInput = (dateStr: string) => dateStr ? dateStr.substring(0, 16) : "";
    
                setFormData({
                        name: product.name || "",
                        serialNumber: product.serialNumber || "",
                        productType: product.productType || "",
                        purchaseDate: formatDateForInput(product.purchaseDate),
                        warrantyEndDate: formatDateForInput(product.warrantyEndDate),
                        status: product.status || "ACTIVE",
                        ownerId: product.ownerId ? product.ownerId.toString() : ""
                    });
            }
            catch(err){
                setError(getErrorMessage(err, "Ürün bilgileri getirilemedi."));
            }
            finally {
                setLoading(false);
            }
        };
        fetchInitialData();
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
            const payload = {
                ...formData,
                // ownerId boşsa null gönder
                ownerId: formData.ownerId ? Number(formData.ownerId) : null,
                // LocalDateTime formatı için saniye ekle
                purchaseDate: formData.purchaseDate ? `${formData.purchaseDate}:00` : null,
                warrantyEndDate: formData.warrantyEndDate ? `${formData.warrantyEndDate}:00` : null
            };

            await api.put(`/products/update/${id}`, payload);
            navigate(`/products/${id}`); // Güncelleme sonrası detay sayfasına dön
        } catch (err) {
            setError(getErrorMessage(err, "Güncelleme sırasında bir hata oluştu."));
        } finally {
            setIsSubmitting(false);
        }
    };


    if(loading) return <div className="p-20 text-center font-black text-blue-600 animate-pulse italic">Varlık verileri taranıyor...</div>;
    
    return (
        <div className="max-w-5xl mx-auto px-4 py-8">
            <div className="mb-8">
                <Link to={`/products/${id}`} className="text-blue-600 font-bold flex items-center gap-2 hover:underline mb-4 w-max">
                    <FontAwesomeIcon icon={faArrowLeft} />
                    Geri Dön
                </Link>
                <div className="flex items-center gap-4">
                    <div className="w-14 h-14 bg-blue-600 rounded-2xl flex items-center justify-center text-white shadow-lg shadow-blue-200">
                        <FontAwesomeIcon icon={faBox} size="xl" />
                    </div>
                    <div>
                        <h1 className="text-3xl font-black text-gray-900">Varlığı Düzenle</h1>
                        <p className="text-gray-500 font-medium italic mt-1">{formData.name} - {formData.serialNumber}</p>
                    </div>
                </div>
            </div>

            {error && (
                <div className="mb-6 p-4 bg-red-50 text-red-700 rounded-2xl border border-red-100 font-bold">
                    {error}
                </div>
            )}

            <div className="bg-white rounded-3xl p-8 border border-gray-100 shadow-sm">
                <form onSubmit={handleSubmit} className="space-y-6">
                    <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                        
                        <div className="space-y-2">
                            <label className="text-sm font-black text-gray-700 flex items-center gap-2 uppercase tracking-wide">
                                <FontAwesomeIcon icon={faBox} className="text-gray-400" /> Ürün Adı
                            </label>
                            <input type="text" name="name" required value={formData.name} onChange={handleChange}
                                className="w-full px-5 py-3 rounded-xl border border-gray-200 focus:border-blue-500 outline-none font-medium" />
                        </div>

                        <div className="space-y-2">
                            <label className="text-sm font-black text-gray-700 flex items-center gap-2 uppercase tracking-wide">
                                <FontAwesomeIcon icon={faBarcode} className="text-gray-400" /> Seri Numarası
                            </label>
                            <input type="text" name="serialNumber" required value={formData.serialNumber} onChange={handleChange}
                                className="w-full px-5 py-3 rounded-xl border border-gray-200 focus:border-blue-500 outline-none font-medium" />
                        </div>

                        <div className="space-y-2">
                            <label className="text-sm font-black text-gray-700 flex items-center gap-2 uppercase tracking-wide">
                                <FontAwesomeIcon icon={faTag} className="text-gray-400" /> Ürün Tipi
                            </label>
                            <input type="text" name="productType" required value={formData.productType} onChange={handleChange}
                                className="w-full px-5 py-3 rounded-xl border border-gray-200 focus:border-blue-500 outline-none font-medium" />
                        </div>

                        <div className="space-y-2">
                            <label className="text-sm font-black text-gray-700 flex items-center gap-2 uppercase tracking-wide">
                                <FontAwesomeIcon icon={faCheckCircle} className="text-green-500" /> Durum
                            </label>
                            <select name="status" value={formData.status} onChange={handleChange}
                                className="w-full px-4 py-3 rounded-xl border border-gray-200 focus:border-blue-500 outline-none font-bold bg-white">
                                {PRODUCT_STATUSES.map(s => (
                                    <option key={s} value={s}>{PRODUCT_STATUS_LABELS[s]}</option>
                                ))}
                            </select>
                        </div>

                        <div className="space-y-2">
                            <label className="text-sm font-black text-gray-700 flex items-center gap-2 uppercase tracking-wide">
                                <FontAwesomeIcon icon={faCalendarPlus} className="text-gray-400" /> Satın Alım Tarihi
                            </label>
                            <input type="datetime-local" name="purchaseDate" required value={formData.purchaseDate} onChange={handleChange}
                                className="w-full px-5 py-3 rounded-xl border border-gray-200 focus:border-blue-500 outline-none font-medium" />
                        </div>

                        <div className="space-y-2">
                            <label className="text-sm font-black text-gray-700 flex items-center gap-2 uppercase tracking-wide">
                                <FontAwesomeIcon icon={faShieldAlt} className="text-blue-400" /> Garanti Bitiş Tarihi
                            </label>
                            <input type="datetime-local" name="warrantyEndDate" required value={formData.warrantyEndDate} onChange={handleChange}
                                className="w-full px-5 py-3 rounded-xl border border-gray-200 focus:border-blue-500 outline-none font-medium" />
                        </div>

                        <div className="space-y-2 md:col-span-2">
                            <label className="text-sm font-black text-gray-700 flex items-center gap-2 uppercase tracking-wide">
                                <FontAwesomeIcon icon={faUser} className="text-purple-400" /> Zimmetlenen Kullanıcı
                            </label>
                            <select name="ownerId" value={formData.ownerId} onChange={handleChange}
                                className="w-full px-4 py-3 rounded-xl border border-gray-200 focus:border-blue-500 outline-none font-medium bg-white">
                                {/* <option value="">Sahipsiz (Stokta)</option> */}
                                {users.map(u => (
                                    <option key={u.id} value={u.id}>{u.fullName} ({u.email})</option>
                                ))}
                            </select>
                        </div>
                    </div>

                    <div className="pt-6 border-t border-gray-50 flex justify-end">
                        <button type="submit" disabled={isSubmitting}
                            className={`w-full md:w-auto px-10 py-4 bg-gray-900 text-white rounded-2xl font-black flex items-center justify-center gap-3 transition-all ${isSubmitting ? 'opacity-70 cursor-not-allowed' : 'hover:bg-black hover:scale-105 shadow-lg'}`}>
                            {isSubmitting ? <span className="animate-pulse tracking-widest">GÜNCELLENİYOR...</span> : <><FontAwesomeIcon icon={faSave} /> Değişiklikleri Kaydet</>}
                        </button>
                    </div>
                </form>
            </div>
        </div>
    );
};

export default UpdateProduct;