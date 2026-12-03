import { useEffect, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faEdit, faTrashAlt, faBoxOpen, faHistory } from "@fortawesome/free-solid-svg-icons";
import api, { getErrorMessage } from "../api/axiosInstance";
import { isAdmin } from "../auth/roles";
import { ApiResponse, Product } from "../types";
import { PageHeader } from "../components/ui/PageHeader";
import { Button, LinkButton } from "../components/ui/Button";
import { ProductStatusBadge } from "../components/ui/Badge";
import { ConfirmDialog } from "../components/ui/Modal";
import { Loading, PageError } from "../components/ui/Feedback";
import { useToast } from "../components/toast/toastContext";

const formatDate = (value: string | null) => value ? new Date(value).toLocaleDateString("tr-TR") : "-";
const formatDateTime = (value: string | null) => value ? new Date(value).toLocaleString("tr-TR") : "-";

const ProductDetail = () => {
    const { id } = useParams<{ id: string }>();
    const navigate = useNavigate();
    const toast = useToast();
    const [product, setProduct] = useState<Product | null>(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [isDeleteModalOpen, setIsDeleteModalOpen] = useState(false);
    const [isDeleting, setIsDeleting] = useState(false);

    useEffect(() => {
        api.get<ApiResponse<Product>>(`/products/${id}`)
            .then(response => setProduct(response.data.data))
            .catch(err => setError(getErrorMessage(err, "Ürün bilgileri getirilemedi. Silinmiş veya erişiminiz kısıtlanmış olabilir.")))
            .finally(() => setLoading(false));
    }, [id]);

    const confirmDelete = async () => {
        setIsDeleting(true);
        try {
            await api.delete(`/products/delete/${id}`);
            toast.success("Ürün envanterden çıkarıldı.");
            navigate("/products");
        } catch (err) {
            toast.error(getErrorMessage(err, "Ürün silinirken bir hata oluştu!"));
            setIsDeleting(false);
            setIsDeleteModalOpen(false);
        }
    };

    const canManage = isAdmin();

    if (loading) return <Loading text="Ürün detayları taranıyor..." />;
    if (error || !product) return <PageError message={error || "Ürün bulunamadı!"} />;

    return (
        <div className="max-w-5xl mx-auto">
            <PageHeader
                backTo="/products"
                backLabel="Envantere Dön"
                title={product.name}
                subtitle={<span className="font-mono not-italic">Seri No: {product.serialNumber}</span>}
                actions={canManage && (
                    <>
                        <LinkButton to={`/products/update/${id}`} variant="dark" icon={faEdit}>Düzenle</LinkButton>
                        <Button variant="dangerSoft" icon={faTrashAlt} onClick={() => setIsDeleteModalOpen(true)}>Envanterden Çıkar</Button>
                    </>
                )}
            />

            <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
                <div className="lg:col-span-2 space-y-8">
                    <div className="bg-white rounded-3xl p-8 border border-gray-100 shadow-sm">
                        <h3 className="text-xl font-black text-gray-800 mb-6 flex items-center gap-2">
                            <FontAwesomeIcon icon={faBoxOpen} className="text-blue-600" />
                            Varlık Detayları
                        </h3>
                        <div className="grid grid-cols-1 md:grid-cols-2 gap-8">
                            <div className="space-y-1">
                                <p className="text-sm font-bold text-gray-400 uppercase tracking-widest">Ürün Türü</p>
                                <p className="text-lg font-bold text-gray-800">{product.productType}</p>
                            </div>
                            <div className="space-y-1">
                                <p className="text-sm font-bold text-gray-400 uppercase tracking-widest">Durum</p>
                                <ProductStatusBadge value={product.status} size="md" />
                            </div>
                            <div className="space-y-1">
                                <p className="text-sm font-bold text-gray-400 uppercase tracking-widest">Zimmet Sahibi (Owner ID)</p>
                                <p className="text-lg font-bold text-blue-600 italic">
                                    {product.ownerId ? `#${product.ownerId} Nolu Kullanıcı` : "Stokta / Sahipsiz"}
                                </p>
                            </div>
                        </div>
                    </div>

                    <div className="bg-white rounded-3xl p-8 border border-gray-100 shadow-sm">
                        <h3 className="text-xl font-black text-gray-800 mb-6 flex items-center gap-2">
                            <FontAwesomeIcon icon={faHistory} className="text-purple-600" />
                            Sistem Bilgileri
                        </h3>
                        <div className="grid grid-cols-1 md:grid-cols-2 gap-8 text-sm">
                            <div className="p-4 bg-gray-50 rounded-2xl">
                                <p className="text-gray-500 font-bold mb-1 italic text-xs">Oluşturulma Tarihi</p>
                                <p className="font-mono font-bold text-gray-700">{formatDateTime(product.createdAt)}</p>
                            </div>
                            <div className="p-4 bg-gray-50 rounded-2xl">
                                <p className="text-gray-500 font-bold mb-1 italic text-xs">Son Güncelleme</p>
                                <p className="font-mono font-bold text-gray-700">{formatDateTime(product.updatedAt)}</p>
                            </div>
                        </div>
                    </div>
                </div>

                <div className="bg-gradient-to-br from-blue-600 to-blue-800 rounded-3xl p-8 text-white shadow-xl shadow-blue-200 h-fit">
                    <h3 className="text-xl font-black mb-6">Garanti & Alım</h3>
                    <div className="space-y-6">
                        <div>
                            <p className="text-blue-200 text-xs font-black uppercase tracking-tighter mb-1">Satın Alma Tarihi</p>
                            <p className="text-xl font-bold">{formatDate(product.purchaseDate)}</p>
                        </div>
                        <div className="pt-6 border-t border-blue-400/30">
                            <p className="text-blue-200 text-xs font-black uppercase tracking-tighter mb-1">Garanti Bitiş Tarihi</p>
                            <p className="text-xl font-bold">{formatDate(product.warrantyEndDate)}</p>
                            <p className={`mt-2 inline-block px-3 py-1 rounded-full text-xs font-black uppercase ${product.outOfWarranty ? "bg-amber-300 text-amber-900" : "bg-white/20"}`}>
                                {product.outOfWarranty ? "Garanti Dışı" : "Garanti Kapsamında"}
                            </p>
                        </div>
                        <div className="p-4 bg-white/10 rounded-2xl">
                            <p className="text-xs font-medium italic">
                                * Garantisi dolmuş ürün için bilet açılırsa "Garanti Dışı - Ücretlendirilebilir İşlem" uyarısı gösterilir.
                            </p>
                        </div>
                    </div>
                </div>
            </div>

            <ConfirmDialog
                open={isDeleteModalOpen}
                title="Ürün silinsin mi?"
                message={<><span className="font-bold text-gray-800">"{product.name}"</span> isimli varlık envanterden kalıcı olarak kaldırılacak. Bu işlem geri alınamaz.</>}
                icon={faTrashAlt}
                confirmLabel="Evet, Sil"
                loading={isDeleting}
                onConfirm={confirmDelete}
                onCancel={() => setIsDeleteModalOpen(false)}
            />
        </div>
    );
};

export default ProductDetail;
