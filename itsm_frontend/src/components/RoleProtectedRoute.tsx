import { Navigate } from "react-router-dom";
import { JSX } from "react";
import { hasAnyRole } from "../auth/roles";

interface Props {
    children: JSX.Element;
    allowedRoles: string[];
}

const RoleProtectedRoute = ({ children, allowedRoles }: Props) => {
    if (!hasAnyRole(...allowedRoles))
        return <Navigate to="/forbidden" replace />;
    return children;
}

export default RoleProtectedRoute;
