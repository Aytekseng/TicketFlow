import { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import api from "../api/axiosInstance";
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';
import { 
  faArrowLeft, 
  faEdit, 
  faTrashAlt, 
  faBoxOpen, 
  faShieldAlt, 
  faCalendarAlt,
  faHistory,
  faUserTag 
} from '@fortawesome/free-solid-svg-icons';
import keycloak from "../auth/keycloak";

interface Product {
  id: number;
  name: string;
  serialNumber: string;
  productType: string;
  purchaseDate: string;
  warrantyEndDate: string;
  status: "ACTIVE" | "IN_REPAIR" | "RETIRED";
  createdAt: string;
  updatedAt: string;
  ownerId: number | null;
}

const ProductDetail = () => {
    const { id } = useParams<{ id: string}>();
    const navigate = useNavigate();
    const [product, setProduct] = useState<Product | null>(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [isDeleteModalOpen, setIsDeleteModalOpen] = useState(false);

    const fetchProductDetails = async () => {
        try{
            const response = await api.get(`/products/${id}`);
            setProduct(response.data.data);
        }
        catch(err){
            console.error("Ürün detayı çekilemedi:", err);
            setError("Ürün bilgileri getirilemedi. Silinmiş veya erişiminiz kısıtlanmış olabilir.");
        }
        finally{
            setLoading(false);
        }
    };

    useEffect(() => {
        fetchProductDetails();
    }, [id]);

    const confirmDelete = async () => {
        try{
            await api.delete(`/products/delete/${id}`);
            setIsDeleteModalOpen(false);
            navigate("/products");
        }
        catch(err){
            alert("Ürün silinirken bir hata oluştu!");
        }
    };

    const getStatusBadge = (status: string) => {
    const configs = {
      ACTIVE: { text: "Aktif", class: "bg-green-100 text-green-700 border-green-200" },
      IN_REPAIR: { text: "Tamirde", class: "bg-yellow-100 text-yellow-700 border-yellow-200" },
      RETIRED: { text: "Emekli/Kullanım Dışı", class: "bg-red-100 text-red-700 border-red-200" },
    };
    const config = configs[status as keyof typeof configs] || { text: status, class: "bg-gray-100 text-gray-700 border-gray-200" };
    return <span className={`px-4 py-1.5 rounded-full text-sm font-black border ${config.class}`}>{config.text}</span>;
  };

    const user_role = keycloak.tokenParsed?.realm_access?.roles.includes("ITSM_USER");

    if (loading) return <div className="flex justify-center items-center min-h-[60vh] animate-pulse font-bold text-blue-600 italic">Ürün detayları taranıyor...</div>;
    if (error || !product) return <div className="max-w-4xl mx-auto m-10 p-8 bg-red-50 text-red-700 rounded-3xl border border-red-100 font-bold text-center">{error}</div>;

    return (
    <div className="max-w-5xl mx-auto px-4 py-8">
      {/* Üst Navigasyon & Aksiyonlar */}
      <div className="flex flex-col md:flex-row justify-between items-start md:items-center mb-8 gap-6">
        <div className="flex flex-col gap-2">
          <Link to="/products" className="text-blue-600 font-bold flex items-center gap-2 hover:underline transition-all">
            <FontAwesomeIcon icon={faArrowLeft} />
            Envantere Dön
          </Link>
          <h1 className="text-4xl font-black text-gray-900 tracking-tight">{product.name}</h1>
          <p className="text-gray-500 font-mono font-medium">Seri No: {product.serialNumber}</p>
        </div>

        {!user_role && (
          <div className="flex gap-3 mb-8">
            <button onClick={() => navigate(`/products/update/${id}`)} className="bg-gray-900 text-white px-6 py-3 rounded-2xl font-bold hover:bg-black transition-all flex items-center gap-2">
              <FontAwesomeIcon icon={faEdit} />
              Düzenle
            </button>
            <button onClick={() => {setIsDeleteModalOpen(true)}} className="bg-red-50 text-red-600 px-6 py-3 rounded-2xl font-bold border border-red-100 hover:bg-red-100">
              <FontAwesomeIcon icon={faTrashAlt} />
              Envanterden Çıkar
            </button>
          </div>
        )}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
        {/* Sol Kolon: Temel Bilgiler */}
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
                <div>{getStatusBadge(product.status)}</div>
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
                    <p className="font-mono font-bold text-gray-700">{new Date(product.createdAt).toLocaleString('tr-TR')}</p>
                </div>
                <div className="p-4 bg-gray-50 rounded-2xl">
                    <p className="text-gray-500 font-bold mb-1 italic text-xs">Son Güncelleme</p>
                    <p className="font-mono font-bold text-gray-700">{new Date(product.updatedAt).toLocaleString('tr-TR')}</p>
                </div>
            </div>
          </div>
        </div>

        {/* Sağ Kolon: Garanti Durumu */}
        <div className="space-y-8">
          <div className="bg-gradient-to-br from-blue-600 to-blue-800 rounded-3xl p-8 text-white shadow-xl shadow-blue-200">
            <h3 className="text-xl font-black mb-6">Garanti & Alım</h3>
            <div className="space-y-6">
              <div>
                <p className="text-blue-200 text-xs font-black uppercase tracking-tighter mb-1">Satın Alma Tarihi</p>
                <p className="text-xl font-bold">{new Date(product.purchaseDate).toLocaleDateString('tr-TR')}</p>
              </div>
              <div className="pt-6 border-t border-blue-400/30">
                <p className="text-blue-200 text-xs font-black uppercase tracking-tighter mb-1">Garanti Bitiş Tarihi</p>
                <p className="text-xl font-bold">{new Date(product.warrantyEndDate).toLocaleDateString('tr-TR')}</p>
              </div>
              <div className="mt-4 p-4 bg-white/10 rounded-2xl backdrop-blur-sm">
                 <p className="text-xs font-medium italic">
                    * Garanti süresi dolduğunda bilet oluştururken "Out of Warranty" uyarısı verilir.
                 </p>
              </div>
            </div>
          </div>
        </div>
      </div>
      {/* Silme Onay Modalı */}
      {isDeleteModalOpen && (
        <div className="fixed inset-0 z-[100] flex items-center justify-center p-4 bg-black/40 backdrop-blur-md transition-all">
          <div className="bg-white rounded-[2rem] p-8 max-w-sm w-full shadow-2xl border border-gray-100 transform scale-100 animate-in fade-in zoom-in duration-300">
            <div className="w-16 h-16 bg-red-50 rounded-2xl flex items-center justify-center mb-6">
              <FontAwesomeIcon icon={faTrashAlt} className="text-red-600" />
            </div>
            
            <h3 className="text-2xl font-black text-gray-900 mb-2">Ürünü Silelim mi?</h3>
            <p className="text-gray-500 font-medium mb-8 leading-relaxed">
              <span className="font-bold text-gray-800">"{product.name}"</span> isimli varlık envanterden kalıcı olarak kaldırılacak. Bu işlem geri alınamaz.
            </p>

            <div className="flex gap-3">
              <button 
                onClick={() => setIsDeleteModalOpen(false)}
                className="flex-1 py-4 bg-gray-100 text-gray-700 rounded-2xl font-bold hover:bg-gray-200 transition-colors"
              >
                Vazgeç
              </button>
              <button 
                onClick={confirmDelete}
                className="flex-1 py-4 bg-red-600 text-white rounded-2xl font-bold hover:bg-red-700 shadow-lg shadow-red-200 transition-all"
              >
                Evet, Sil
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export default ProductDetail;