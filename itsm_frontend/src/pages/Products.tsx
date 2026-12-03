import { useCallback, useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faArrowRight, faBoxes, faBoxOpen, faEdit, faFileAlt, faPlus } from "@fortawesome/free-solid-svg-icons";
import api, { getErrorMessage } from "../api/axiosInstance";
import { isAdmin } from "../auth/roles";
import { ApiResponse, Product } from "../types";
import { PageHeader } from "../components/ui/PageHeader";
import { IconButton, LinkButton } from "../components/ui/Button";
import { OutOfWarrantyBadge, ProductStatusBadge } from "../components/ui/Badge";
import { EmptyState, Loading, PageError } from "../components/ui/Feedback";

const Products = () => {
    const navigate = useNavigate();
    const [products, setProducts] = useState<Product[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);

    const loadProducts = useCallback(() =>
        api.get<ApiResponse<Product[]>>("/products")
            .then(response => setProducts(response.data.data))
            .catch(err => setError(getErrorMessage(err, "Ürünler yüklenemedi!")))
            .finally(() => setLoading(false)),
    []);

    useEffect(() => {
        loadProducts();
    }, [loadProducts]);

    const retry = () => {
        setError(null);
        setLoading(true);
        loadProducts();
    };

    const canManage = isAdmin();

    if (loading) return <Loading text="Ürünler yükleniyor..." />;
    if (error) return <PageError message={error} onRetry={retry} />;

    return (
        <div className="max-w-7xl mx-auto">
            <PageHeader
                icon={faBoxes}
                title="Envanter Yönetimi"
                subtitle="Sistemdeki tüm donanım ve yazılım varlıkları."
                actions={canManage && <LinkButton to="/products/create" icon={faPlus}>Yeni Ürün</LinkButton>}
            />

            {products.length === 0 ? (
                <EmptyState
                    icon={faBoxOpen}
                    title="Henüz Ürün Yok"
                    description="Sisteme henüz bir donanım veya yazılım kaydedilmemiş."
                />
            ) : (
                <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-6">
                    {products.map(product => (
                        <Link
                            to={`/products/${product.id}`}
                            key={product.id}
                            className="bg-white rounded-2xl p-6 border border-gray-100 shadow-sm hover:shadow-xl hover:border-blue-100 transition-all duration-300 group flex flex-col min-w-0"
                        >
                            <div className="flex justify-between items-start gap-2 mb-4">
                                <div className="p-3 bg-blue-50 text-blue-600 rounded-xl group-hover:bg-blue-600 group-hover:text-white transition-colors">
                                    <FontAwesomeIcon icon={faFileAlt} />
                                </div>
                                <div className="flex flex-wrap justify-end gap-2">
                                    {product.outOfWarranty && <OutOfWarrantyBadge size="sm" />}
                                    <ProductStatusBadge value={product.status} />
                                </div>
                            </div>

                            <div className="flex-1 min-w-0">
                                <div className="flex items-center gap-1 mb-1">
                                    <h2 className="text-lg font-bold text-gray-900 group-hover:text-blue-600 transition-colors line-clamp-1">
                                        {product.name}
                                    </h2>
                                    {canManage && (
                                        <IconButton
                                            icon={faEdit}
                                            label="Düzenle"
                                            onClick={(e) => {
                                                e.preventDefault();
                                                e.stopPropagation();
                                                navigate(`/products/update/${product.id}`);
                                            }}
                                        />
                                    )}
                                </div>
                                <p className="text-sm font-medium text-gray-500 mb-4 font-mono truncate">SN: {product.serialNumber}</p>

                                <div className="space-y-2 border-t border-gray-50 pt-4">
                                    <div className="flex justify-between items-center gap-2 text-sm">
                                        <span className="text-gray-500">Tür:</span>
                                        <span className="font-semibold text-gray-700 truncate">{product.productType}</span>
                                    </div>
                                    {product.purchaseDate && (
                                        <div className="flex justify-between items-center text-sm">
                                            <span className="text-gray-500">Alım:</span>
                                            <span className="font-semibold text-gray-700">
                                                {new Date(product.purchaseDate).toLocaleDateString("tr-TR")}
                                            </span>
                                        </div>
                                    )}
                                </div>
                            </div>

                            <div className="mt-6 pt-4 border-t border-gray-50 hidden sm:flex items-center justify-between text-sm font-bold text-blue-600 opacity-0 group-hover:opacity-100 transition-opacity">
                                <span>Detayları Görüntüle</span>
                                <FontAwesomeIcon icon={faArrowRight} />
                            </div>
                        </Link>
                    ))}
                </div>
            )}
        </div>
    );
};

export default Products;
