import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { Building2, CalendarCheck2, Check, Clock, TrendingUp, X } from "lucide-react";
import { api, BookingRecord, PropertySummary } from "../lib/api";
import { useAuth } from "../lib/auth";
import { formatZar } from "../lib/format";
import { VerificationBadges } from "../components/VerificationBadges";

export function LandlordDashboardPage() {
  const { user } = useAuth();
  const [properties, setProperties] = useState<PropertySummary[]>([]);
  const [bookings, setBookings] = useState<BookingRecord[]>([]);
  const [feedback, setFeedback] = useState<string | null>(null);

  const isLandlord = user?.roles.includes("LANDLORD") || user?.roles.includes("ADMIN");

  const load = () => {
    if (!isLandlord) return;
    api.myProperties().then(setProperties).catch(() => setProperties([]));
    api.landlordBookings().then(setBookings).catch(() => setBookings([]));
  };

  useEffect(() => {
    load();
  }, [isLandlord]);

  const handleDecision = async (bookingId: string, decision: "ACCEPT" | "DECLINE" | "REQUEST_INFO") => {
    setFeedback(null);
    try {
      await api.decideBooking(bookingId, decision, `Updated by landlord (${decision}).`);
      setFeedback(`Booking updated: ${decision}.`);
      load();
    } catch (err: unknown) {
      setFeedback(err instanceof Error ? err.message : "Could not update booking.");
    }
  };

  if (!user || !isLandlord) {
    return (
      <div className="mx-auto max-w-3xl px-4 py-16 text-center">
        <Building2 className="mx-auto h-12 w-12 text-primary" />
        <h1 className="mt-4 text-2xl font-bold text-slate-900 sm:text-3xl">
          RoamHome Landlord Portal
        </h1>
        <p className="mt-2 text-sm leading-relaxed text-slate-600 sm:text-base">
          Attract fewer, longer 14+ day stays, configure hybrid pricing, inspect tenant Trust
          Passports, and manage check-in/check-out records in one place. Sign in with a Landlord
          account to access your dashboard.
        </p>
        <Link
          to="/auth"
          className="mt-6 inline-block rounded-xl bg-primary px-6 py-3 text-sm font-semibold text-white shadow-soft hover:bg-primary-dark"
        >
          Sign in as Landlord
        </Link>
      </div>
    );
  }

  const pendingApps = bookings.filter((b) => b.status === "AWAITING_LANDLORD");
  const confirmed = bookings.filter((b) => b.status === "CONFIRMED" || b.status === "CHECKED_IN");
  const bookingValue = confirmed.reduce((acc, b) => acc + b.accommodationAmountCents, 0);

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
      <div>
        <h1 className="text-2xl font-bold text-slate-900 sm:text-3xl">Landlord Dashboard</h1>
        <p className="mt-1 text-sm text-slate-600">
          Manage your verified properties, 14+ day booking applications, and rental target
          attainment.
        </p>
      </div>

      {/* Responsive KPI Cards */}
      <div className="mt-6 grid grid-cols-2 gap-4 lg:grid-cols-4">
        <div className="rounded-2xl border border-slate-200 bg-white p-4 sm:p-5">
          <p className="flex items-center gap-1.5 text-xs font-medium text-slate-500">
            <Building2 className="h-4 w-4 text-primary" /> Active Listings
          </p>
          <p className="mt-2 text-2xl font-extrabold text-slate-900">{properties.length}</p>
        </div>
        <div className="rounded-2xl border border-slate-200 bg-white p-4 sm:p-5">
          <p className="flex items-center gap-1.5 text-xs font-medium text-slate-500">
            <Clock className="h-4 w-4 text-amber-500" /> Pending Applications
          </p>
          <p className="mt-2 text-2xl font-extrabold text-slate-900">{pendingApps.length}</p>
        </div>
        <div className="rounded-2xl border border-slate-200 bg-white p-4 sm:p-5">
          <p className="flex items-center gap-1.5 text-xs font-medium text-slate-500">
            <CalendarCheck2 className="h-4 w-4 text-emerald-600" /> Confirmed Stays
          </p>
          <p className="mt-2 text-2xl font-extrabold text-slate-900">{confirmed.length}</p>
        </div>
        <div className="rounded-2xl border border-slate-200 bg-white p-4 sm:p-5">
          <p className="flex items-center gap-1.5 text-xs font-medium text-slate-500">
            <TrendingUp className="h-4 w-4 text-primary" /> Confirmed Value
          </p>
          <p className="mt-2 text-2xl font-extrabold text-slate-900">{formatZar(bookingValue)}</p>
        </div>
      </div>

      {feedback && (
        <div className="mt-5 rounded-xl border border-teal-200 bg-teal-50 p-3 text-sm text-teal-900">
          {feedback}
        </div>
      )}

      {/* Booking Applications */}
      <section className="mt-10">
        <h2 className="text-xl font-bold text-slate-900">Booking Applications</h2>
        {bookings.length === 0 ? (
          <p className="mt-3 rounded-2xl border border-dashed border-slate-300 p-6 text-sm text-slate-500">
            No booking applications yet.
          </p>
        ) : (
          <div className="mt-4 grid grid-cols-1 gap-4 md:grid-cols-2">
            {bookings.map((b) => (
              <div
                key={b.id}
                className="flex flex-col justify-between rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
              >
                <div>
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="rounded-full bg-slate-100 px-3 py-1 text-xs font-bold text-slate-800">
                      {b.status.replaceAll("_", " ")}
                    </span>
                    <span className="text-xs font-semibold text-slate-600">
                      {b.checkInDate} → {b.checkOutDate} ({b.stayDays} days)
                    </span>
                  </div>
                  <p className="mt-3 text-lg font-extrabold text-slate-900">
                    Accommodation: {formatZar(b.accommodationAmountCents, true)}
                  </p>
                  {b.tenantNote && (
                    <p className="mt-2 rounded-lg bg-slate-50 p-2.5 text-xs text-slate-700">
                      Tenant note: {b.tenantNote}
                    </p>
                  )}
                </div>

                {b.status === "AWAITING_LANDLORD" && (
                  <div className="mt-4 flex flex-wrap gap-2">
                    <button
                      onClick={() => handleDecision(b.id, "ACCEPT")}
                      className="inline-flex flex-1 items-center justify-center gap-1 rounded-xl bg-primary px-3 py-2 text-xs font-bold text-white hover:bg-primary-dark"
                    >
                      <Check className="h-4 w-4" /> Accept
                    </button>
                    <button
                      onClick={() => handleDecision(b.id, "REQUEST_INFO")}
                      className="flex-1 rounded-xl border border-slate-300 px-3 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                    >
                      Request Info
                    </button>
                    <button
                      onClick={() => handleDecision(b.id, "DECLINE")}
                      className="inline-flex flex-1 items-center justify-center gap-1 rounded-xl border border-red-200 px-3 py-2 text-xs font-semibold text-red-700 hover:bg-red-50"
                    >
                      <X className="h-4 w-4" /> Decline
                    </button>
                  </div>
                )}
              </div>
            ))}
          </div>
        )}
      </section>

      {/* My Properties */}
      <section className="mt-10">
        <h2 className="text-xl font-bold text-slate-900">My Properties</h2>
        <div className="mt-4 grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-3">
          {properties.map((p) => (
            <div key={p.id} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <div className="flex items-start justify-between gap-2">
                <div>
                  <h3 className="font-bold text-slate-900">{p.title}</h3>
                  <p className="text-xs text-slate-500">
                    {p.suburb}, {p.city}
                  </p>
                </div>
                <span className="rounded-full bg-emerald-50 px-2.5 py-0.5 text-[11px] font-semibold text-emerald-700">
                  {p.listingStatus}
                </span>
              </div>
              <div className="mt-3">
                <VerificationBadges badges={p.badges} compact />
              </div>
              <div className="mt-4 flex items-baseline justify-between border-t border-slate-100 pt-3 text-sm">
                <span className="font-bold text-slate-900">
                  {formatZar(p.rate14DayCents)} / 14d
                </span>
                {p.monthlyTargetCents && (
                  <span className="text-xs text-slate-500">
                    Target: {formatZar(p.monthlyTargetCents)}/mo
                  </span>
                )}
              </div>
            </div>
          ))}
        </div>
      </section>
    </div>
  );
}
