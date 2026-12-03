import { FormEvent, useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import api, { getErrorMessage } from "../api/axiosInstance";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faAlignLeft, faArrowLeft, faBoxOpen, faExclamationTriangle, faHeading, faInfoCircle, faLock, faSave, faTicketAlt } from "@fortawesome/free-solid-svg-icons";
import { isStaff } from "../auth/roles";
import { ALLOWED_TRANSITIONS, TicketStatus, isFinalStatus, statusLabel } from "../utils/ticketStatus";

const UpdateTicket = () => {
    const { uuid } = useParams<{ uuid: string }>();
    const navigate = useNavigate();
    const staff = isStaff();

    const [formData, setFormData] = useState({
        title: "",
        priority: "LOW",
        status: "NEW",
        description: "",
        productId: ""
    });
    const [currentStatus, setCurrentStatus] = useState<string>("NEW");
    const [products, setProducts] = useState<any[]>([]);
    const [loading, setLoading] = useState(true);
    const [isSubmitting, setIsSubmitting] = useState(false);
    const [error, setError] = useState<string | null>(null);

    useEffect(() => {
        const fetchInitialData = async () => {
            try {
                const [ticketRes, productsRes] = await Promise.all([
                    api.get(`/tickets/${uuid}`),
                    api.get(`/products`)
                ]);
                const ticket = ticketRes.data.data;
                setProducts(productsRes.data.data || []);
                setCurrentStatus(ticket.status);
                setFormData({
                    title: ticket.title || "",
                    priority: ticket.priority || "LOW",
                    status: ticket.status || "NEW",
                    description: ticket.description || "",
                    productId: ticket.productId ? ticket.productId.toString() : ""
                });
            }
            catch (err: any) {
                setError(getErrorMessage(err, "Bilet bilgileri yüklenemedi. Bilet silinmiş veya yetkiniz olmayabilir."));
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

        try {
            // Priority and status are only applied for staff; the backend ignores them for standard users
            const payload = {
                title: formData.title,
                description: formData.description,
                priority: formData.priority,
                status: staff ? formData.status : null,
                productId: formData.productId ? Number(formData.productId) : null
            };

            await api.put(`/tickets/update/${uuid}`, payload);
            navigate(`/tickets/${uuid}`);
        }
        catch (err: any) {
            setError(getErrorMessage(err, "Bilet güncellenirken beklenmeyen bir hata oluştu!"));
        }
        finally {
            setIsSubmitting(false);
        }
    };

    if (loading) return <div className="p-20 text-center font-black text-blue-600 animate-pulse italic">Bilet verileri getiriliyor...</div>;

    const readOnly = isFinalStatus(currentStatus);
    const statusOptions = [currentStatus, ...(ALLOWED_TRANSITIONS[currentStatus as TicketStatus] || [])];
    const selectClass = "w-full px-4 py-3 rounded-xl border border-gray-200 focus:border-blue-500 focus:ring-4 focus:ring-blue-50 outline-none font-bold text-gray-700 bg-white";

    return (
        <div className="max-w-5xl mx-auto px-4 py-8">
            {/* Header */}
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
                        <h1 className="text-3xl font-black text-gray-900">Bileti Düzenle: #{uuid?.substring(0, 8)}</h1>
                        <p className="text-gray-500 font-medium italic mt-1">
                            {staff ? "Biletin durumunu, önceliğini veya detaylarını güncelleyin." : "Biletinizin başlığını, açıklamasını veya ilgili ürününü güncelleyin."}
                        </p>
                    </div>
                </div>
            </div>

            {error && (
                <div className="mb-6 p-4 bg-red-50 text-red-700 rounded-2xl border border-red-100 font-bold flex items-center gap-3">
                    <FontAwesomeIcon icon={faExclamationTriangle} />
                    {error}
                </div>
            )}

            {readOnly ? (
                <div className="bg-white rounded-3xl p-8 border border-gray-100 shadow-sm text-center text-gray-600 font-bold flex flex-col items-center gap-3">
                    <FontAwesomeIcon icon={faLock} size="2x" className="text-gray-300" />
                    Bu bilet "{statusLabel(currentStatus)}" durumunda olduğu için düzenlenemez.
                </div>
            ) : (
            <div className="bg-white rounded-3xl p-8 border border-gray-100 shadow-sm">
                <form onSubmit={handleSubmit} className="space-y-6">

                    {/* Title */}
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

                    <div className={`grid grid-cols-1 gap-6 ${staff ? "md:grid-cols-3" : ""}`}>
                        {staff && (
                            <>
                                {/* Status: current status plus the transitions the backend allows */}
                                <div className="space-y-2">
                                    <label className="text-sm font-black text-gray-700 flex items-center gap-2 uppercase tracking-wide">
                                        <FontAwesomeIcon icon={faInfoCircle} className="text-blue-400" />
                                        Durum
                                    </label>
                                    <select name="status" value={formData.status} onChange={handleChange} className={selectClass}>
                                        {statusOptions.map(s => (
                                            <option key={s} value={s}>{statusLabel(s)}</option>
                                        ))}
                                    </select>
                                    {currentStatus === "NEW" && (
                                        <p className="text-xs text-gray-400 font-medium">Yeni bilet, havuzdan üstlenilince veya atanınca "İşlemde" olur.</p>
                                    )}
                                </div>

                                {/* Priority */}
                                <div className="space-y-2">
                                    <label className="text-sm font-black text-gray-700 flex items-center gap-2 uppercase tracking-wide">
                                        <FontAwesomeIcon icon={faExclamationTriangle} className="text-yellow-500" />
                                        Öncelik
                                    </label>
                                    <select name="priority" value={formData.priority} onChange={handleChange} className={selectClass}>
                                        <option value="LOW">Düşük</option>
                                        <option value="MEDIUM">Orta</option>
                                        <option value="HIGH">Yüksek</option>
                                    </select>
                                </div>
                            </>
                        )}

                        {/* Related product (standard users only see their own products) */}
                        <div className="space-y-2">
                            <label className="text-sm font-black text-gray-700 flex items-center gap-2 uppercase tracking-wide">
                                <FontAwesomeIcon icon={faBoxOpen} className="text-green-500" />
                                İlgili Ürün
                            </label>
                            <select name="productId" value={formData.productId} onChange={handleChange} className={selectClass.replace("font-bold", "font-medium")}>
                                <option value="">Ürün Yok</option>
                                {products.map(product => (
                                    <option key={product.id} value={product.id}>
                                        {product.name} ({product.serialNumber})
                                    </option>
                                ))}
                            </select>
                        </div>
                    </div>

                    {/* Description */}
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

                    {/* Submit */}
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
            )}
        </div>
    );
}

export default UpdateTicket;
