export type TicketStatus = 'NEW' | 'IN_PROGRESS' | 'WAITING_FOR_CUSTOMER' | 'RESOLVED' | 'CLOSED' | 'CANCELLED';

export const STATUS_LABELS: Record<TicketStatus, string> = {
    NEW: 'Yeni',
    IN_PROGRESS: 'İşlemde',
    WAITING_FOR_CUSTOMER: 'Müşteri Bekleniyor',
    RESOLVED: 'Çözüldü',
    CLOSED: 'Kapalı',
    CANCELLED: 'İptal Edildi',
};

export const STATUS_COLORS: Record<TicketStatus, string> = {
    NEW: 'text-blue-700 bg-blue-50 border-blue-200',
    IN_PROGRESS: 'text-orange-700 bg-orange-50 border-orange-200',
    WAITING_FOR_CUSTOMER: 'text-purple-700 bg-purple-50 border-purple-200',
    RESOLVED: 'text-green-700 bg-green-50 border-green-200',
    CLOSED: 'text-gray-600 bg-gray-100 border-gray-200',
    CANCELLED: 'text-red-700 bg-red-50 border-red-200',
};

/** Same transitions the backend allows on ticket update (TicketServiceImpl.ALLOWED_TRANSITIONS). */
export const ALLOWED_TRANSITIONS: Record<TicketStatus, TicketStatus[]> = {
    NEW: [],
    IN_PROGRESS: ['WAITING_FOR_CUSTOMER', 'RESOLVED'],
    WAITING_FOR_CUSTOMER: ['IN_PROGRESS', 'RESOLVED'],
    RESOLVED: ['CLOSED'],
    CLOSED: [],
    CANCELLED: [],
};

export const isFinalStatus = (status: string) => status === 'CLOSED' || status === 'CANCELLED';

export const isCancellable = (status: string) =>
    status === 'NEW' || status === 'IN_PROGRESS' || status === 'WAITING_FOR_CUSTOMER';

export const statusLabel = (status: string) => STATUS_LABELS[status as TicketStatus] || status;

export const statusColor = (status: string) =>
    STATUS_COLORS[status as TicketStatus] || 'text-gray-700 bg-gray-100 border-gray-200';

export const formatDateTime = (value?: string) =>
    value ? new Date(value.replace(' ', 'T')).toLocaleString('tr-TR', { dateStyle: 'medium', timeStyle: 'short' }) : '-';
