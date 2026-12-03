import { BrowserRouter, Routes, Route } from "react-router-dom";
import Navbar from "./components/Navbar";
import RoleProtectedRoute from "./components/RoleProtectedRoute";
import { ToastProvider } from "./components/toast/ToastProvider";
import Dashboard from "./pages/Dashboard";
import Profile from "./pages/Profile";
import TicketDetail from "./pages/TicketDetail";
import Products from "./pages/Products";
import Pool from "./pages/Pool";
import Agents from "./pages/Agents";
import ProductDetail from "./pages/ProductDetail";
import CreateProduct from "./pages/CreateProduct";
import CreateTicket from "./pages/CreateTicket";
import UpdateTicket from "./pages/UpdateTicket";
import UpdateProduct from "./pages/UpdateProduct";
import Forbidden from "./pages/Forbidden";
import Users from "./pages/Users";
import UserDetail from "./pages/UserDetail";
import Reports from "./pages/Reports";
import { ALL_ROLES, ROLES, STAFF_ROLES } from "./auth/roles";

const MANAGEMENT = [ROLES.MANAGER, ROLES.ADMIN];
const ADMIN_ONLY = [ROLES.ADMIN];

function App() {
  return (
    <ToastProvider>
      <BrowserRouter>
        <div className="min-h-screen bg-gray-50">
          <Navbar />
          <main className="lg:ml-64 pt-20 lg:pt-8 px-4 pb-8 sm:px-8 min-h-screen">
            <Routes>
              <Route path="/" element={<Dashboard />} />
              <Route path="/profile" element={<Profile />} />
              <Route path="/tickets/create" element={<CreateTicket />} />
              <Route path="/tickets/:uuid" element={<TicketDetail />} />
              <Route path="/tickets/update/:uuid" element={
                <RoleProtectedRoute allowedRoles={ALL_ROLES}><UpdateTicket /></RoleProtectedRoute>
              } />
              <Route path="/products" element={
                <RoleProtectedRoute allowedRoles={ALL_ROLES}><Products /></RoleProtectedRoute>
              } />
              <Route path="/products/create" element={
                <RoleProtectedRoute allowedRoles={ADMIN_ONLY}><CreateProduct /></RoleProtectedRoute>
              } />
              <Route path="/products/:id" element={
                <RoleProtectedRoute allowedRoles={ALL_ROLES}><ProductDetail /></RoleProtectedRoute>
              } />
              <Route path="/products/update/:id" element={
                <RoleProtectedRoute allowedRoles={ADMIN_ONLY}><UpdateProduct /></RoleProtectedRoute>
              } />
              <Route path="/pool" element={
                <RoleProtectedRoute allowedRoles={STAFF_ROLES}><Pool /></RoleProtectedRoute>
              } />
              <Route path="/agents" element={
                <RoleProtectedRoute allowedRoles={MANAGEMENT}><Agents /></RoleProtectedRoute>
              } />
              <Route path="/users" element={
                <RoleProtectedRoute allowedRoles={MANAGEMENT}><Users /></RoleProtectedRoute>
              } />
              <Route path="/users/:keycloakId" element={
                <RoleProtectedRoute allowedRoles={MANAGEMENT}><UserDetail /></RoleProtectedRoute>
              } />
              <Route path="/reports" element={
                <RoleProtectedRoute allowedRoles={MANAGEMENT}><Reports /></RoleProtectedRoute>
              } />
              <Route path="/forbidden" element={<Forbidden />} />
            </Routes>
          </main>
        </div>
      </BrowserRouter>
    </ToastProvider>
  );
}

export default App;
