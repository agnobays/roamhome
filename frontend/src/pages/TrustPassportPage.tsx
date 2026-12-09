import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { CheckCircle2, Lock, ShieldCheck, CalendarDays, FileText } from "lucide-react";
import { api, BookingRecord, TrustPassport } from "../lib/api";
import { useAuth } from "../lib/auth";
import { formatZar } from "../lib/format";

export function TrustPassportPage() {
  const { user } = useAuth();
  const [passport, setPassport] = useState<TrustPassport | null>(null);
  const [bookings, setBookings] = useState<BookingRecord[]>([]);
  const [message, setMessage] = useState<string | null>(null);

  const loadData = () => {
    if (!user) return;
    api.getMyTrustPassport().then(setPassport).catch(() => setPassport(null));
    api.myBookings().then(setBookings).catch(() => setBookings([]));
  };

  useEffect(() => {
    loadData();
  }, [user]);

  const handleConfirmPayment = async (bookingId: string) => {
    setMessage(null);
    try {
      await api.confirmBookingPayment(bookingId);
      setMessage("Payment confirmed (sandbox) and booking status updated to CONFIRMED.");
      loadData();
    } catch (err: unknown) {
      setMessage(err instanceof Error ? err.message : "Could not confirm payment.");
    }
  };

  if (!user) {
    return (
      <div className="mx-auto max-w-3xl px-4 py-16 text-center">
        <ShieldCheck className="mx-auto h-12 w-12 text-primary" />
        <h1 className="mt-4 text-2xl font-bold text-slate-900 sm:text-3xl">
          RoamHome Trust Passport
        </h1>
        <p className="mt-2 text-sm leading-relaxed text-slate-600 sm:text-base">
          Your tenant-controlled rental credibility record. Sign in as a member to view your
          verified stay record, manage landlord sharing consents, and track your bookings.
        </p>
        <Link
          to="/auth"
          className="mt-6 inline-block rounded-xl bg-primary px-6 py-3 text-sm font-semibold text-white shadow-soft hover:bg-primary-dark"
        >
          Sign in to View Your Passport
        </Link>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-6xl px-4 py-8 sm:px-6 lg:px-8">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 sm:text-3xl">
            RoamHome Trust Passport
          </h1>
          <p className="mt-1 text-sm text-slate-600">
            Tenant-controlled credibility record — raw ID documents and bank details are never
            shared with landlords.
          </p>
        </div>
        <span className="inline-flex w-fit items-center gap-1.5 rounded-full bg-emerald-50 px-3 py-1.5 text-xs font-semibold text-emerald-800">
          <Lock className="h-3.5 w-3.5" /> Consent-Controlled &amp; POPIA-Aligned
        </span>
      </div>

      {passport && (
        <div className="mt-6 grid grid-cols-1 gap-6 lg:grid-cols-3">
          <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm lg:col-span-2">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div>
                <h2 className="text-xl font-bold text-slate-900">{passport.memberName}</h2>
                <p className="text-xs text-slate-500">
                  Member since {new Date(passport.memberSince).toLocaleDateString("en-ZA")} •
                  Account: {passport.accountStatus}
                </p>
              </div>
              {passport.identityVerified && (
                <span className="inline-flex items-center gap-1.5 rounded-full bg-emerald-100 px-3 py-1 text-xs font-semibold text-emerald-800">
                  <CheckCircle2 className="h-4 w-4" /> Identity Verified
                </span>
              )}
            </div>

            <div className="mt-5 grid grid-cols-2 gap-4 sm:grid-cols-3">
              <div className="rounded-xl bg-slate-50 p-4">
                <p className="text-xs text-slate-500">Completed Stays</p>
                <p className="mt-1 text-2xl font-extrabold text-slate-900">
                  {passport.completedBookingsCount}
                </p>
              </div>
              <div className="rounded-xl bg-slate-50 p-4">
                <p className="text-xs text-slate-500">Verified Stay Days</p>
                <p className="mt-1 text-2xl font-extrabold text-slate-900">
                  {passport.totalVerifiedStayDays}
                </p>
              </div>
              <div className="col-span-2 rounded-xl bg-slate-50 p-4 sm:col-span-1">
                <p className="text-xs text-slate-500">Open Disputes</p>
                <p className="mt-1 text-2xl font-extrabold text-slate-900">
                  {passport.disputes.openCount}
                </p>
              </div>
            </div>

            <p className="mt-5 text-sm font-medium text-slate-800">
              {passport.rentalBehaviourSummary}
            </p>
            <p className="mt-2 rounded-xl border border-teal-100 bg-teal-50/70 p-3 text-xs leading-relaxed text-teal-900">
              {passport.fairnessNotice}
            </p>
          </div>

          <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
            <h3 className="flex items-center gap-2 text-base font-bold text-slate-900">
              <FileText className="h-4 w-4 text-primary" /> Dispute Record Clarity
            </h3>
            <dl className="mt-4 space-y-2 text-sm">
              <div className="flex justify-between">
                <dt className="text-slate-600">Open</dt>
                <dd className="font-semibold">{passport.disputes.openCount}</dd>
              </div>
              <div className="flex justify-between">
                <dt className="text-slate-600">Resolved</dt>
                <dd className="font-semibold">{passport.disputes.resolvedCount}</dd>
              </div>
              <div className="flex justify-between">
                <dt className="text-slate-600">Withdrawn</dt>
                <dd className="font-semibold">{passport.disputes.withdrawnCount}</dd>
              </div>
              <div className="flex justify-between">
                <dt className="text-slate-600">Appealed</dt>
                <dd className="font-semibold">{passport.disputes.appealedCount}</dd>
              </div>
            </dl>
          </div>
        </div>
      )}

      {/* Tenant Bookings List */}
      <div className="mt-10">
        <h2 className="flex items-center gap-2 text-xl font-bold text-slate-900">
          <CalendarDays className="h-5 w-5 text-primary" /> My Booking Requests &amp; Stays
        </h2>

        {message && (
          <div className="mt-3 rounded-xl border border-teal-200 bg-teal-50 p-3 text-sm text-teal-900">
            {message}
          </div>
        )}

        {bookings.length === 0 ? (
          <div className="mt-4 rounded-2xl border border-dashed border-slate-300 p-8 text-center">
            <p className="text-sm text-slate-600">You have not requested any stays yet.</p>
            <Link
              to="/explore"
              className="mt-3 inline-block rounded-lg bg-primary px-4 py-2 text-xs font-semibold text-white"
            >
              Explore Verified Homes
            </Link>
          </div>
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
                    <span className="text-xs font-medium text-slate-500">
                      {b.checkInDate} → {b.checkOutDate} ({b.stayDays} days)
                    </span>
                  </div>
                  <p className="mt-3 text-lg font-extrabold text-slate-900">
                    Total due: {formatZar(b.totalDueCents, true)}
                  </p>
                  <p className="text-xs text-slate-500">
                    Accommodation {formatZar(b.accommodationAmountCents, true)} + Fee{" "}
                    {formatZar(b.platformFeeCents, true)} + Cleaning{" "}
                    {formatZar(b.cleaningFeeCents, true)}
                  </p>
                  {b.landlordDecisionNote && (
                    <p className="mt-2 rounded-lg bg-slate-50 p-2 text-xs text-slate-700">
                      Landlord note: {b.landlordDecisionNote}
                    </p>
                  )}
                </div>

                {b.status === "PAYMENT_PENDING_HOLD" && (
                  <button
                    onClick={() => handleConfirmPayment(b.id)}
                    className="mt-4 w-full rounded-xl bg-primary py-2.5 text-sm font-semibold text-white hover:bg-primary-dark"
                  >
                    Complete Payment &amp; Confirm Stay
                  </button>
                )}
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
