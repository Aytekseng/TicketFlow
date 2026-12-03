// Mirrors Ticket.Priority in the backend
export type TicketPriority = "LOW" | "MEDIUM" | "HIGH";

export const PRIORITIES: TicketPriority[] = ["LOW", "MEDIUM", "HIGH"];

export const PRIORITY_LABELS: Record<TicketPriority, string> = {
    LOW: "Düşük",
    MEDIUM: "Orta",
    HIGH: "Yüksek",
};

export const PRIORITY_COLORS: Record<TicketPriority, string> = {
    LOW: "bg-green-100 text-green-700 border-green-200",
    MEDIUM: "bg-yellow-100 text-yellow-700 border-yellow-200",
    HIGH: "bg-red-100 text-red-700 border-red-200",
};

export const priorityLabel = (priority: string): string =>
    PRIORITY_LABELS[priority as TicketPriority] ?? priority;

export const priorityColor = (priority: string): string =>
    PRIORITY_COLORS[priority as TicketPriority] ?? "bg-gray-100 text-gray-700 border-gray-200";
