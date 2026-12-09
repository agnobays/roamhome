import { BrowserRouter, Route, Routes } from "react-router-dom";
import { AuthProvider } from "./lib/auth";
import { Navbar } from "./components/Navbar";
import { Footer } from "./components/Footer";
import { HomePage } from "./pages/HomePage";
import { ExplorePage } from "./pages/ExplorePage";
import { PropertyDetailPage } from "./pages/PropertyDetailPage";
import { TrustPassportPage } from "./pages/TrustPassportPage";
import { LandlordDashboardPage } from "./pages/LandlordDashboardPage";
import { SafetyCentrePage } from "./pages/SafetyCentrePage";
import { AuthPage } from "./pages/AuthPage";
import { VerificationCenterPage } from "./pages/VerificationCenterPage";
import { ReviewerPortalPage } from "./pages/ReviewerPortalPage";
import { NotificationsPage } from "./pages/NotificationsPage";
import { AdminDashboardPage } from "./pages/AdminDashboardPage";
import { BookingDetailPage } from "./pages/BookingDetailPage";

export function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <div className="flex min-h-screen flex-col bg-white text-slate-900">
          <Navbar />
          <main className="flex-1">
            <Routes>
              <Route path="/" element={<HomePage />} />
              <Route path="/explore" element={<ExplorePage />} />
              <Route path="/home/:id" element={<PropertyDetailPage />} />
              <Route path="/bookings/:id" element={<BookingDetailPage />} />
              <Route path="/trust-passport" element={<TrustPassportPage />} />
              <Route path="/landlord" element={<LandlordDashboardPage />} />
              <Route path="/verify" element={<VerificationCenterPage />} />
              <Route path="/reviewer" element={<ReviewerPortalPage />} />
              <Route path="/notifications" element={<NotificationsPage />} />
              <Route path="/admin" element={<AdminDashboardPage />} />
              <Route path="/safety" element={<SafetyCentrePage />} />
              <Route path="/auth" element={<AuthPage />} />
            </Routes>
          </main>
          <Footer />
        </div>
      </BrowserRouter>
    </AuthProvider>
  );
}

export default App;
