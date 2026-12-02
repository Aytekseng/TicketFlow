import { Navigate } from "react-router-dom";
import { JSX } from "react";
import keycloak from "../auth/keycloak";

interface Props {
    children: JSX.Element;
    allowedRoles: string[];
}

const RoleProtectedRoute = ({ children, allowedRoles }: Props) => {
    const userRoles = keycloak.tokenParsed?.realm_access?.roles || [];
    const hasAccess = allowedRoles.some(role => userRoles.includes(role));
    if (!hasAccess)
        return <Navigate to="/forbidden" replace />;
    return children;
}

export default RoleProtectedRoute;