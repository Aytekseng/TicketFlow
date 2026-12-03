// Shapes of the backend response DTOs (dto/response/*.java)
import type { TicketStatus } from "../utils/ticketStatus";
import type { TicketPriority } from "../utils/ticketPriority";
import type { ProductStatus } from "../utils/productStatus";

export type Role = "ITSM_USER" | "ITSM_AGENT" | "ITSM_MANAGER" | "ITSM_ADMIN";

/** Wrapper the backend puts around every successful response. */
export interface ApiResponse<T> {
    timestamp: string;
    success: boolean;
    message: string | null;
    data: T;
}

export interface UserSummary {
    id: number;
    fullName: string;
}

export interface User {
    id: number;
    keycloakId: string;
    username: string;
    fullName: string;
    email: string;
    role: Role;
    available: boolean;
}

export interface ProductSummary {
    id: number;
    name: string;
    serialNumber: string;
    outOfWarranty: boolean;
}

export interface Ticket {
    uuid: string;
    title: string;
    priority: TicketPriority;
    status: TicketStatus;
    description: string;
    assignedTo: UserSummary | null;
    productId: number | null;
    product: ProductSummary | null;
    slaTargetDate: string | null;
    slaBreached: boolean;
    resolvedAt: string | null;
    createdAt: string;
    createdBy: UserSummary | null;
}

export interface AgentStats {
    id: number;
    fullName: string;
    available: boolean;
    openTickets: number;
    resolvedTickets: number;
    worklogMinutes: number;
}

export interface ReportSummary {
    totalTickets: number;
    openTickets: number;
    openSlaBreached: number;
    byStatus: Record<TicketStatus, number>;
    byPriority: Record<TicketPriority, number>;
    resolvedWithTimestamp: number;
    slaCompliancePercent: number | null;
    averageResolutionMinutes: number | null;
    agents: AgentStats[];
}

export interface Product {
    id: number;
    name: string;
    serialNumber: string;
    productType: string;
    purchaseDate: string;
    warrantyEndDate: string;
    outOfWarranty: boolean;
    status: ProductStatus;
    createdAt: string;
    updatedAt: string;
    ownerId: number | null;
}

export interface Comment {
    id: number;
    content: string;
    type: "INTERNAL" | "EXTERNAL";
    fullName: string | null;
    role: string | null;
    createdAt: string;
    userId: number | null;
}

export interface Worklog {
    id: number;
    timeSpent: number;
    description: string;
    createdAt: string;
    agentName: string;
    agentId: number;
}

export interface Attachment {
    id: number;
    ticketUuid: string;
    fileName: string;
    fileType: string;
    fileSize: number | null;
    createdAt: string;
}

/** Claims of the Keycloak access token that the UI reads. */
export interface TokenProfile {
    sub?: string;
    name?: string;
    email?: string;
    preferred_username?: string;
    realm_access?: { roles: string[] };
}
