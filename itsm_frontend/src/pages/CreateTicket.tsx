import { ChangeEvent, FormEvent, useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import api from "../api/axiosInstance";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faAlignLeft, faArrowLeft, faBoxOpen, faExclamationTriangle, faHeading, faPaperPlane, faTicketAlt } from "@fortawesome/free-solid-svg-icons";

const CreateTicket = () => {
    const navigate = useNavigate();

    const [formData, setFormData] = useState({
        title: "",
        priority: "LOW",
        description: "",
        productId: ""
    });

    const [products, setProducts] = useState<any[]>([]);
    const [isSubmitting, setIsSubmitting] = useState(false);
    const [error, setError] = useState<string | null>(null);

    useEffect(() => {
        const fetchProducts = async () => {
            try{
                const response = await api.get(`/products`);
                setProducts(response.data.data);
            }
            catch (err){
                console.error("Ürünler yüklenirken hata oluştu", err);
            }
        };
        fetchProducts();
    }, []);

    const handleChange = async (e: ChangeEvent<HTMLInputElement | HTMLTextAreaElement | HTMLSelectElement>) => {
        const { name, value } = e.target;
        setFormData(prev => ({ ...prev, [name]: value }));
    };

    const handleSubmit = async (e: FormEvent<HTMLFormElement>) => {
        e.preventDefault();
        setIsSubmitting(true);
        setError(null);

        try{
            const payload = {
                title: formData.title,
                priority: formData.priority,
                description: formData.description,
                productId: formData.productId ? Number(formData.productId) : null
            };

            await api.post('/tickets/create', payload);
            navigate('/');
        }
        catch(err: any){
            setError(err.response?.data?.message || "Bilet oluşturulurken hata oluştu!");
        }
        finally{
            setIsSubmitting(false);
        }
    }

    return (
        <div className="max-w-4xl mx-auto px-4 py-8">
            {/* Üst Navigasyon ve Başlık */}
            <div className="mb-8">
                <Link to="/" className="text-blue-600 font-bold flex items-center gap-2 hover:underline mb-4 w-max">
                    <FontAwesomeIcon icon={faArrowLeft} />
                    Dashboard'a Dön
                </Link>
                <div className="flex items-center gap-4">
                    <div className="w-14 h-14 bg-blue-600 rounded-2xl flex items-center justify-center text-white shadow-lg shadow-blue-200">
                        <FontAwesomeIcon icon={faTicketAlt} size="xl" />
                    </div>
                    <div>
                        <h1 className="text-3xl font-black text-gray-900">Yeni Bilet Oluştur</h1>
                        <p className="text-gray-500 font-medium italic mt-1">Destek talebinizi detaylı bir şekilde açıklayın.</p>
                    </div>
                </div>
            </div>

            {/* Hata Mesajı */}
            {error && (
                <div className="mb-6 p-4 bg-red-50 text-red-700 rounded-2xl border border-red-100 font-bold flex items-center gap-3">
                    <FontAwesomeIcon icon={faExclamationTriangle} />
                    {error}
                </div>
            )}

            {/* Form Kartı */}
            <div className="bg-white rounded-3xl p-8 border border-gray-100 shadow-sm">
                <form onSubmit={handleSubmit} className="space-y-6">
                    
                    {/* Başlık Input */}
                    <div className="space-y-2">
                        <label className="text-sm font-black text-gray-700 flex items-center gap-2 uppercase tracking-wide">
                            <FontAwesomeIcon icon={faHeading} className="text-gray-400" />
                            Başlık <span className="text-red-500">*</span>
                        </label>
                        <input 
                            type="text" 
                            name="title"
                            required
                            value={formData.title}
                            onChange={handleChange}
                            placeholder="Örn: Bilgisayarım açılmıyor"
                            className="w-full px-5 py-3 rounded-xl border border-gray-200 focus:border-blue-500 focus:ring-4 focus:ring-blue-50 outline-none transition-all font-medium text-gray-800"
                        />
                    </div>

                    <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                        {/* Öncelik Select */}
                        <div className="space-y-2">
                            <label className="text-sm font-black text-gray-700 flex items-center gap-2 uppercase tracking-wide">
                                <FontAwesomeIcon icon={faExclamationTriangle} className="text-gray-400" />
                                Önem Derecesi <span className="text-red-500">*</span>
                            </label>
                            <select 
                                name="priority"
                                value={formData.priority}
                                onChange={handleChange}
                                className="w-full px-5 py-3 rounded-xl border border-gray-200 focus:border-blue-500 focus:ring-4 focus:ring-blue-50 outline-none transition-all font-bold text-gray-700 bg-white"
                            >
                                <option value="LOW">Düşük (LOW)</option>
                                <option value="MEDIUM">Orta (MEDIUM)</option>
                                <option value="HIGH">Yüksek (HIGH)</option>
                            </select>
                        </div>

                        {/* Ürün Select (Opsiyonel) */}
                        <div className="space-y-2">
                            <label className="text-sm font-black text-gray-700 flex items-center gap-2 uppercase tracking-wide">
                                <FontAwesomeIcon icon={faBoxOpen} className="text-gray-400" />
                                İlgili Ürün / Varlık
                            </label>
                            <select 
                                name="productId"
                                value={formData.productId}
                                onChange={handleChange}
                                className="w-full px-5 py-3 rounded-xl border border-gray-200 focus:border-blue-500 focus:ring-4 focus:ring-blue-50 outline-none transition-all font-medium text-gray-700 bg-white"
                            >
                                <option value="">Ürün Seçilmedi (Opsiyonel)</option>
                                {products.map(product => (
                                    <option key={product.id} value={product.id}>
                                        {product.name} ({product.serialNumber})
                                    </option>
                                ))}
                            </select>
                        </div>
                    </div>

                    {/* Açıklama Textarea */}
                    <div className="space-y-2">
                        <label className="text-sm font-black text-gray-700 flex items-center gap-2 uppercase tracking-wide">
                            <FontAwesomeIcon icon={faAlignLeft} className="text-gray-400" />
                            Açıklama <span className="text-red-500">*</span>
                        </label>
                        <textarea 
                            name="description"
                            required
                            rows={5}
                            value={formData.description}
                            onChange={handleChange}
                            placeholder="Yaşadığınız sorunu detaylı bir şekilde anlatın..."
                            className="w-full px-5 py-3 rounded-xl border border-gray-200 focus:border-blue-500 focus:ring-4 focus:ring-blue-50 outline-none transition-all font-medium text-gray-800 resize-none"
                        ></textarea>
                    </div>

                    {/* Submit Butonu */}
                    <div className="pt-4 border-t border-gray-50">
                        <button 
                            type="submit" 
                            disabled={isSubmitting}
                            className={`w-full md:w-auto md:px-12 py-4 bg-blue-600 text-white rounded-2xl font-black flex items-center justify-center gap-3 transition-all ${isSubmitting ? 'opacity-70 cursor-not-allowed' : 'hover:bg-blue-700 hover:scale-105 shadow-lg shadow-blue-200'}`}
                        >
                            {isSubmitting ? (
                                <span className="animate-pulse">Oluşturuluyor...</span>
                            ) : (
                                <>
                                    <FontAwesomeIcon icon={faPaperPlane} />
                                    Talebi Gönder
                                </>
                            )}
                        </button>
                    </div>

                </form>
            </div>
        </div>
    );
};

export default CreateTicket;