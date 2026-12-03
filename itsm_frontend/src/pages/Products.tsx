import { useEffect, useState } from "react";
import api, { getErrorMessage } from "../api/axiosInstance";
import { Link, useNavigate } from "react-router-dom";
import { faEdit, faPlus } from "@fortawesome/free-solid-svg-icons";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { isAdmin } from "../auth/roles";
import { productStatusColor, productStatusLabel } from "../utils/productStatus";

const Products = () => {
    const navigate = useNavigate();
    const [products, setProducts] = useState<any[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);

    const fetchProducts = async () =>{
        try{
            const response = await api.get(`/products`);
            setProducts(response.data.data);
        }
        catch(err){
            setError(getErrorMessage(err, "Ürünler yüklenemedi!"));
        }
        finally{
            setLoading(false);
        }
    };

    useEffect(() => {
        fetchProducts();
    }, []);

    const canManage = isAdmin();

    if (loading) return <div className="p-10 text-center font-bold text-blue-600 animate-pulse">Ürünler yükleniyor...</div>;
    if (error){
        return (
            <div className="max-w-2xl mx-auto mt-8 p-6 bg-red-50 rounded-2xl border border-red-100 flex flex-col items-center">
                <svg className="w-12 h-12 text-red-500 mb-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M12 8v4m0 4h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
                </svg>
                <p className="text-red-600 font-bold text-center">{error}</p>
                <button 
                    onClick={fetchProducts}
                    className="mt-4 px-6 py-2 bg-red-100 text-red-700 font-semibold rounded-lg hover:bg-red-200 transition-colors"
                >
                    Tekrar Dene
                </button>
            </div>
        )
    }

    return(
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
            {/* Sayfa Başlığı ve Aksiyonlar */}
            <div className="flex flex-col sm:flex-row justify-between items-start sm:items-center mb-8 gap-4">
                <div>
                    <h1 className="text-3xl font-black text-gray-900">Envanter Yönetimi</h1>
                    <p className="text-gray-500 font-medium mt-1">Sistemdeki tüm donanım ve yazılım varlıkları.</p>
                </div>
                {/* Yeni Ürün Ekle (sadece yetkililer) */}
                {canManage && (
                    <Link to="/products/create" className="flex items-center gap-2 bg-blue-600 text-white px-5 py-2.5 rounded-xl font-bold hover:bg-blue-700 transition-all shadow-lg shadow-blue-200">
                        <FontAwesomeIcon icon={faPlus}></FontAwesomeIcon>
                        Yeni Ürün
                    </Link>
                )}
            </div>

            {/* Ürün Listesi */}
            {products.length === 0 ? (
                <div className="bg-white rounded-3xl shadow-sm border border-gray-100 p-12 flex flex-col items-center justify-center text-center">
                    <div className="w-20 h-20 bg-gray-50 rounded-full flex items-center justify-center mb-4">
                        <svg className="w-10 h-10 text-gray-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M20 7l-8-4-8 4m16 0l-8 4m8-4v10l-8 4m0-10L4 7m8 4v10M4 7v10l8 4" />
                        </svg>
                    </div>
                    <h3 className="text-xl font-bold text-gray-800 mb-2">Henüz Ürün Yok</h3>
                    <p className="text-gray-500 font-medium max-w-md">Sisteme henüz bir donanım veya yazılım kaydedilmemiş. Hemen yeni bir ürün ekleyerek envanteri oluşturmaya başlayabilirsiniz.</p>
                </div>
            ) : (
                <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
                    {products.map((product) => (
                        <Link 
                            to={`/products/${product.id}`} 
                            key={product.id}
                            className="bg-white rounded-2xl p-6 border border-gray-100 shadow-sm hover:shadow-xl hover:border-blue-100 transition-all duration-300 group flex flex-col"
                        >
                            {/* Kart Üst Kısım: Status Badge */}
                            <div className="flex justify-between items-start mb-4">
                                <div className="p-3 bg-blue-50 text-blue-600 rounded-xl group-hover:bg-blue-600 group-hover:text-white transition-colors">
                                    <svg className="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                                        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M9 17v-2m3 2v-4m3 4v-6m2 10H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z" />
                                    </svg>
                                </div>
                                <span className={`px-3 py-1 rounded-full text-xs font-black border ${productStatusColor(product.status)}`}>
                                    {productStatusLabel(product.status)}
                                </span>
                            </div>

                            {/* Ürün Detayları */}
                            <div className="flex-1">
                                <h2 className="text-lg font-bold text-gray-900 mb-1 group-hover:text-blue-600 transition-colors line-clamp-1">
                                    {product.name}
                                    {canManage && (
                                        <button 
                                        onClick={(e) => {
                                        e.preventDefault(); 
                                        e.stopPropagation();
                                        navigate(`/products/update/${product.id}`);
                                        }}
                                        className="p-2 text-gray-400 hover:text-blue-600 transition-colors"
                                        title="Düzenle"
                                        >
                                        <FontAwesomeIcon icon={faEdit} size="sm" />
                                        </button>
                                    )}
                                </h2>
                                <p className="text-sm font-medium text-gray-500 mb-4 font-mono">
                                    SN: {product.serialNumber}
                                </p>

                                <div className="space-y-2 border-t border-gray-50 pt-4">
                                    <div className="flex justify-between items-center text-sm">
                                        <span className="text-gray-500">Tür:</span>
                                        <span className="font-semibold text-gray-700">{product.productType}</span>
                                    </div>
                                    {/* Eğer tarih verisi backend'den geliyorsa göster */}
                                    {product.purchaseDate && (
                                        <div className="flex justify-between items-center text-sm">
                                            <span className="text-gray-500">Alım:</span>
                                            <span className="font-semibold text-gray-700">
                                                {new Date(product.purchaseDate).toLocaleDateString('tr-TR')}
                                            </span>
                                        </div>
                                    )}
                                </div>
                            </div>

                            {/* Kart Alt Kısım: Detaya Git (Görsel İşaret) */}
                            <div className="mt-6 pt-4 border-t border-gray-50 flex items-center justify-between text-sm font-bold text-blue-600 opacity-0 group-hover:opacity-100 transform translate-y-2 group-hover:translate-y-0 transition-all">
                                <span>Detayları Görüntüle</span>
                                <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M9 5l7 7-7 7" />
                                </svg>
                            </div>
                        </Link>
                    ))}
                </div>
            )}
        </div>
    )
}

export default Products;