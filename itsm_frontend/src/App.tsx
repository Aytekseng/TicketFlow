import Navbar from "./components/Navbar";
import Dashboard from "./pages/Dashboard";
import { BrowserRouter, Routes, Route } from "react-router-dom";
import Profile from "./pages/Profile";
import Settings from "./pages/Settings";
import TicketDetail from "./pages/TicketDetail";
import Products from "./pages/Products";
import Pool from "./pages/Pool";
import Agents from "./pages/Agents";
import Reports from "./pages/Reports";
import ProductDetail from "./pages/ProductDetail";
import CreateProduct from "./pages/CreateProduct";
import CreateTicket from "./pages/CreateTicket";
import UpdateTicket from "./pages/UpdateTicket";
import UpdateProduct from "./pages/UpdateProduct";
import RoleProtectedRoute from "./pages/RoleProtectedRoute";
import Forbidden from "./pages/Forbidden";
import Users from "./pages/Users";
import UserDetail from "./pages/UserDetail";

function App() {
  return(
    <div className="flex min-h-screen bg-gray-50">
      <BrowserRouter>
        <Navbar />
        <main className="flex-1 ml-64 p-8 bg-gray-50 min-h-screen">
          <Routes>
            <Route path="/" element={<Dashboard />} />
            <Route path="/profile" element={<Profile />} />
            <Route path="/tickets/:uuid" element={<TicketDetail />}></Route>
            <Route path="/tickets/create" element={<CreateTicket />}></Route>
            <Route path="/tickets/update/:uuid" element={
              <RoleProtectedRoute allowedRoles={['ITSM_MANAGER','ITSM_ADMIN']}>
                <UpdateTicket />
              </RoleProtectedRoute>
            }></Route>
            <Route path="/products" element={
              <RoleProtectedRoute allowedRoles={['ITSM_USER','ITSM_ADMIN']}>
                <Products></Products>
              </RoleProtectedRoute>
            }></Route>
            <Route path="/products/:id" element={
              <RoleProtectedRoute allowedRoles={['ITSM_USER','ITSM_ADMIN']}>
                <ProductDetail></ProductDetail>
              </RoleProtectedRoute>
            }></Route>
            <Route path="/products/create" element={
              <RoleProtectedRoute allowedRoles={['ITSM_ADMIN']}>
                <CreateProduct></CreateProduct>
              </RoleProtectedRoute>
            }></Route>
            <Route path="/products/update/:id" element={
              <RoleProtectedRoute allowedRoles={['ITSM_ADMIN']}>
                <UpdateProduct></UpdateProduct>
              </RoleProtectedRoute>
            }></Route>
            <Route path="/pool" element={
              <RoleProtectedRoute allowedRoles={['ITSM_AGENT','ITSM_MANAGER','ITSM_ADMIN']}>
                <Pool></Pool>
              </RoleProtectedRoute>
            }></Route>
            <Route path="/forbidden" element={<Forbidden></Forbidden>}></Route>
            <Route path="/agents" element={
              <RoleProtectedRoute allowedRoles={['ITSM_MANAGER','ITSM_ADMIN']}>
                <Agents></Agents>
              </RoleProtectedRoute>
            }></Route>
            <Route path="/reports" element={
              <RoleProtectedRoute allowedRoles={['ITSM_MANAGER']}>
                <Reports></Reports>
              </RoleProtectedRoute>}
              ></Route>
            <Route path="/users" element={
              <RoleProtectedRoute allowedRoles={['ITSM_MANAGER','ITSM_ADMIN']}>
                <Users></Users>
              </RoleProtectedRoute>
            }></Route>
            <Route path="/users/:keycloakId" element={
              <RoleProtectedRoute allowedRoles={['ITSM_MANAGER','ITSM_ADMIN']}>
                <UserDetail></UserDetail>
              </RoleProtectedRoute>
            }></Route>
          </Routes>
        </main>
      </BrowserRouter>
    </div>
  );
}

export default App;