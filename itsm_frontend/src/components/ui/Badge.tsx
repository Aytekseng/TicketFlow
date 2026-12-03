import { ReactNode } from "react";
import { statusColor, statusLabel } from "../../utils/ticketStatus";
import { priorityColor, priorityLabel } from "../../utils/ticketPriority";
import { productStatusColor, productStatusLabel } from "../../utils/productStatus";
import { roleColor, roleLabel } from "../../utils/roleLabels";

interface BadgeProps {
    /** Tailwind background, text and border colour classes */
    color?: string;
    size?: "xs" | "sm" | "md";
    children: ReactNode;
}

const SIZES = {
    xs: "px-2 py-0.5 text-[10px]",
    sm: "px-3 py-1 text-xs",
    md: "px-4 py-1.5 text-sm",
};

export const Badge = ({ color = "bg-gray-100 text-gray-700 border-gray-200", size = "sm", children }: BadgeProps) => (
    <span className={`inline-flex items-center rounded-full border font-black uppercase tracking-wider whitespace-nowrap ${SIZES[size]} ${color}`}>
        {children}
    </span>
);

type ValueBadgeProps = { value: string; size?: BadgeProps["size"]; prefix?: string };

export const TicketStatusBadge = ({ value, size, prefix }: ValueBadgeProps) => (
    <Badge color={statusColor(value)} size={size}>{prefix}{statusLabel(value)}</Badge>
);

export const PriorityBadge = ({ value, size, prefix }: ValueBadgeProps) => (
    <Badge color={priorityColor(value)} size={size}>{prefix}{priorityLabel(value)}</Badge>
);

export const ProductStatusBadge = ({ value, size, prefix }: ValueBadgeProps) => (
    <Badge color={productStatusColor(value)} size={size}>{prefix}{productStatusLabel(value)}</Badge>
);

export const RoleBadge = ({ value, size, prefix }: ValueBadgeProps) => (
    <Badge color={roleColor(value)} size={size}>{prefix}{roleLabel(value)}</Badge>
);
