// Mirrors Product.Status in the backend
export type ProductStatus = "ACTIVE" | "FAULTY" | "IN_STORAGE";

export const PRODUCT_STATUSES: ProductStatus[] = ["ACTIVE", "FAULTY", "IN_STORAGE"];

export const PRODUCT_STATUS_LABELS: Record<ProductStatus, string> = {
    ACTIVE: "Aktif",
    FAULTY: "Arızalı",
    IN_STORAGE: "Depoda",
};

export const PRODUCT_STATUS_COLORS: Record<ProductStatus, string> = {
    ACTIVE: "bg-green-100 text-green-700 border-green-200",
    FAULTY: "bg-red-100 text-red-700 border-red-200",
    IN_STORAGE: "bg-gray-100 text-gray-700 border-gray-200",
};

export const productStatusLabel = (status: string): string =>
    PRODUCT_STATUS_LABELS[status as ProductStatus] ?? status;

export const productStatusColor = (status: string): string =>
    PRODUCT_STATUS_COLORS[status as ProductStatus] ?? "bg-gray-100 text-gray-700 border-gray-200";
