import { FormEvent, useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import api from "../api/axiosInstance";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faAlignLeft, faArrowLeft, faBoxOpen, faExclamationTriangle, faHeading, faInfoCircle, faSave, faTicketAlt, faUserTie } from "@fortawesome/free-solid-svg-icons";

const UpdateTicket = () => {
    const { uuid } = useParams<{ uuid: string }>();
    const navigate = useNavigate();
    const [formData, setFormData] = useState({
        title: "",
        priority: "LOW",
        status: "NEW",
        description: "",
        productId: "",
        assignedToId: ""
    });

    const [products, setProducts] = useState<any[]>([]);
    const [agents, setAgents] = useState<any[]>([]);
    const [loading, setLoading] = useState(true);
    const [isSubmitting, setIsSubmitting] = useState(false);
    const [error, setError] = useState<string | null>(null);

    useEffect(() => {
        const fetchInitialData = async () => {
            try{
                const [ticketRes, productsRes, usersRes] = await Promise.all([
                    api.get(`/tickets/${uuid}`),
                    api.get(`/products`),
                    api.get(`/users`)
                ]);
                const ticket = ticketRes.data.data;
                const fetchedProducts = productsRes.data.data;
                const rawUsers = usersRes.data.data || usersRes.data;
                const fetchedAgents = Array.isArray(rawUsers) 
                    ? rawUsers.filter(u => ["ITSM_AGENT", "ITSM_ADMIN", "ITSM_MANAGER"].includes(u.role))
                    : [];

                setProducts(fetchedProducts);
                setAgents(fetchedAgents);

                setFormData({
                    title: ticket.title || "",
                    priority: ticket.priority || "LOW",
                    status: ticket.status || "NEW",
                    description: ticket.description || "",
                    productId: ticket.productId ? ticket.productId.toString() : "",
                    assignedToId: ticket.assignedToId ? ticket.assignedToId.toString() : ""
                });
            }
            catch(err: any){
                console.error("Veriler çekilirken hata oluştu", err);
                setError("Bilet bilgileri yüklenemedi. Bilet silinmiş veya yetkiniz olmayabilir.");
            }
            finally {
                setLoading(false);
            }
        };

        fetchInitialData();
    }, [uuid]);

    const handleChange = (e: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement | HTMLSelectElement>) => {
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
                status: formData.status,
                description: formData.description,
                productId: formData.productId ? Number(formData.productId) : null,
                assignedToId: formData.assignedToId ? Number(formData.assignedToId) : null
            };

            await api.put(`/tickets/update/${uuid}`, payload);

            navigate(`/tickets/${uuid}`);
        }
        catch(err: any){
            console.error("Bilet güncelleme hatası:", err);
            setError(err.response?.data?.message || "Bilet güncellenirken beklenmeyen bir hata oluştu!");
        }
        finally {
            setIsSubmitting(false);
        }
    };

    if(loading) return <div className="p-20 text-center font-black text-blue-600 animate-pulse italic">Bilet verileri getiriliyor...</div>;

    return (
        <div className="max-w-5xl mx-auto px-4 py-8">
            {/* Üst Navigasyon ve Başlık */}
            <div className="mb-8">
                <Link to={`/tickets/${uuid}`} className="text-blue-600 font-bold flex items-center gap-2 hover:underline mb-4 w-max">
                    <FontAwesomeIcon icon={faArrowLeft} />
                    Bilet Detayına Dön
                </Link>
                <div className="flex items-center gap-4">
                    <div className="w-14 h-14 bg-gray-900 rounded-2xl flex items-center justify-center text-white shadow-lg shadow-gray-200">
                        <FontAwesomeIcon icon={faTicketAlt} size="xl" />
                    </div>
                    <div>
                        <h1 className="text-3xl font-black text-gray-900">Bileti Düzenle: #{uuid}</h1>
                        <p className="text-gray-500 font-medium italic mt-1">Biletin durumunu, atamasını veya detaylarını güncelleyin.</p>
                    </div>
                </div>
            </div>

            {error && (
                <div className="mb-6 p-4 bg-red-50 text-red-700 rounded-2xl border border-red-100 font-bold flex items-center gap-3">
                    <FontAwesomeIcon icon={faExclamationTriangle} />
                    {error}
                </div>
            )}

            <div className="bg-white rounded-3xl p-8 border border-gray-100 shadow-sm">
                <form onSubmit={handleSubmit} className="space-y-6">
                    
                    {/* ÜST SATIR: Başlık */}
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
                            className="w-full px-5 py-3 rounded-xl border border-gray-200 focus:border-blue-500 focus:ring-4 focus:ring-blue-50 outline-none transition-all font-medium text-gray-800"
                        />
                    </div>

                    {/* ORTA SATIR: Durum, Öncelik, Atama, Ürün (4'lü Grid) */}
                    <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
                        {/* Durum Select */}
                        <div className="space-y-2">
                            <label className="text-sm font-black text-gray-700 flex items-center gap-2 uppercase tracking-wide">
                                <FontAwesomeIcon icon={faInfoCircle} className="text-blue-400" />
                                Durum
                            </label>
                            <select 
                                name="status"
                                value={formData.status}
                                onChange={handleChange}
                                className="w-full px-4 py-3 rounded-xl border border-gray-200 focus:border-blue-500 focus:ring-4 focus:ring-blue-50 outline-none font-bold text-gray-700 bg-white"
                            >
                                <option value="NEW">YENİ (NEW)</option>
                                <option value="IN_PROGRESS">İŞLEMDE (IN_PROGRESS)</option>
                                <option value="RESOLVED">ÇÖZÜLDÜ (RESOLVED)</option>
                                <option value="CLOSED">KAPALI (CLOSED)</option>
                            </select>
                        </div>

                        {/* Öncelik Select */}
                        <div className="space-y-2">
                            <label className="text-sm font-black text-gray-700 flex items-center gap-2 uppercase tracking-wide">
                                <FontAwesomeIcon icon={faExclamationTriangle} className="text-yellow-500" />
                                Öncelik
                            </label>
                            <select 
                                name="priority"
                                value={formData.priority}
                                onChange={handleChange}
                                className="w-full px-4 py-3 rounded-xl border border-gray-200 focus:border-blue-500 focus:ring-4 focus:ring-blue-50 outline-none font-bold text-gray-700 bg-white"
                            >
                                <option value="LOW">Düşük (LOW)</option>
                                <option value="MEDIUM">Orta (MEDIUM)</option>
                                <option value="HIGH">Yüksek (HIGH)</option>
                            </select>
                        </div>

                        {/* Ajan Ata (Assigned To) */}
                        <div className="space-y-2">
                            <label className="text-sm font-black text-gray-700 flex items-center gap-2 uppercase tracking-wide">
                                <FontAwesomeIcon icon={faUserTie} className="text-purple-400" />
                                Atanan Kişi
                            </label>
                            <select 
                                name="assignedToId"
                                value={formData.assignedToId}
                                onChange={handleChange}
                                className="w-full px-4 py-3 rounded-xl border border-gray-200 focus:border-blue-500 focus:ring-4 focus:ring-blue-50 outline-none font-medium text-gray-700 bg-white"
                            >
                                <option value="">Atanmadı (Havuza Düşer)</option>
                                {agents.map(agent => (
                                    <option key={agent.id} value={agent.id}>
                                        {agent.fullName}
                                    </option>
                                ))}
                            </select>
                        </div>

                        {/* İlgili Ürün */}
                        <div className="space-y-2">
                            <label className="text-sm font-black text-gray-700 flex items-center gap-2 uppercase tracking-wide">
                                <FontAwesomeIcon icon={faBoxOpen} className="text-green-500" />
                                İlgili Ürün
                            </label>
                            <select 
                                name="productId"
                                value={formData.productId}
                                onChange={handleChange}
                                className="w-full px-4 py-3 rounded-xl border border-gray-200 focus:border-blue-500 focus:ring-4 focus:ring-blue-50 outline-none font-medium text-gray-700 bg-white"
                            >
                                <option value="">Ürün Yok</option>
                                {products.map(product => (
                                    <option key={product.id} value={product.id}>
                                        {product.serialNumber}
                                    </option>
                                ))}
                            </select>
                        </div>
                    </div>

                    {/* ALT SATIR: Açıklama */}
                    <div className="space-y-2">
                        <label className="text-sm font-black text-gray-700 flex items-center gap-2 uppercase tracking-wide">
                            <FontAwesomeIcon icon={faAlignLeft} className="text-gray-400" />
                            Açıklama <span className="text-red-500">*</span>
                        </label>
                        <textarea 
                            name="description"
                            required
                            rows={6}
                            value={formData.description}
                            onChange={handleChange}
                            className="w-full px-5 py-3 rounded-xl border border-gray-200 focus:border-blue-500 focus:ring-4 focus:ring-blue-50 outline-none transition-all font-medium text-gray-800 resize-none"
                        ></textarea>
                    </div>

                    {/* Submit Butonu */}
                    <div className="pt-6 border-t border-gray-50 flex justify-end">
                        <button 
                            type="submit" 
                            disabled={isSubmitting}
                            className={`w-full md:w-auto px-10 py-4 bg-gray-900 text-white rounded-2xl font-black flex items-center justify-center gap-3 transition-all ${isSubmitting ? 'opacity-70 cursor-not-allowed' : 'hover:bg-black hover:scale-105 shadow-lg shadow-gray-200'}`}
                        >
                            {isSubmitting ? (
                                <span className="animate-pulse">Güncelleniyor...</span>
                            ) : (
                                <>
                                    <FontAwesomeIcon icon={faSave} />
                                    Değişiklikleri Kaydet
                                </>
                            )}
                        </button>
                    </div>

                </form>
            </div>
        </div>
    );
}

export default UpdateTicket;