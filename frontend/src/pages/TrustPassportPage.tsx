import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import {
  CalendarDays,
  CheckCircle2,
  ClipboardList,
  CreditCard,
  Download,
  ExternalLink,
  FileText,
  Lock,
  ShieldCheck,
} from "lucide-react";
import {
  api,
  BookingRecord,
  MembershipPlan,
  PaymentTransactionRecord,
  SubscriptionRecord,
  TrustPassport,
  TrustPassportCorrectionRecord,
  WaitlistEntryRecord,
} from "../lib/api";
import { useAuth } from "../lib/auth";
import { formatZar } from "../lib/format";

export function TrustPassportPage() {
  const { user } = useAuth();
  const [passport, setPassport] = useState<TrustPassport | null>(null);
  const [bookings, setBookings] = useState<BookingRecord[]>([]);
  const [plans, setPlans] = useState<MembershipPlan[]>([]);
  const [subscriptions, setSubscriptions] = useState<SubscriptionRecord[]>([]);
  const [waitlist, setWaitlist] = useState<WaitlistEntryRecord[]>([]);
  const [statements, setStatements] = useState<PaymentTransactionRecord[]>([]);
  const [corrections, setCorrections] = useState<TrustPassportCorrectionRecord[]>([]);
  const [correctionField, setCorrectionField] = useState("stay_history");
  const [correctionReason, setCorrectionReason] = useState("");
  const [message, setMessage] = useState<string | null>(null);

  const loadData = () => {
    if (!user) return;
    api.getMyTrustPassport().then(setPassport).catch(() => setPassport(null));
    api.myBookings().then(setBookings).catch(() => setBookings([]));
    api.getMembershipPlans("TENANT").then((r) => setPlans(r.plans)).catch(() => setPlans([]));
    api.mySubscriptions().then(setSubscriptions).catch(() => setSubscriptions([]));
    api.myWaitlist().then(setWaitlist).catch(() => setWaitlist([]));
    api.myPaymentStatements().then(setStatements).catch(() => setStatements([]));
    api.myPassportCorrections().then(setCorrections).catch(() => setCorrections([]));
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

  const handleDownloadPdf = async () => {
    setMessage(null);
    try {
      const blob = await api.downloadTrustPassportPdf();
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = "roamhome-trust-passport.pdf";
      a.click();
      URL.revokeObjectURL(url);
      setMessage("Trust Passport PDF statement downloaded (audit-logged).");
    } catch (err: unknown) {
      setMessage(err instanceof Error ? err.message : "Could not export Trust Passport PDF.");
    }
  };

  const handleSubscribe = async (planCode: string) => {
    setMessage(null);
    try {
      await api.subscribeToPlan(planCode);
      setMessage(`Membership plan ${planCode} activated (billed separately from accommodation).`);
      loadData();
    } catch (err: unknown) {
      setMessage(err instanceof Error ? err.message : "Subscription failed.");
    }
  };

  const handleCancelSub = async (subId: string) => {
    setMessage(null);
    try {
      await api.cancelSubscription(subId);
      setMessage("Membership subscription cancelled.");
      loadData();
    } catch (err: unknown) {
      setMessage(err instanceof Error ? err.message : "Could not cancel subscription.");
    }
  };

  const handleRevokeShare = async (shareId: string) => {
    setMessage(null);
    try {
      await api.revokePassportShare(shareId);
      setMessage("Trust Passport landlord share revoked.");
      loadData();
    } catch (err: unknown) {
      setMessage(err instanceof Error ? err.message : "Could not revoke share.");
    }
  };

  const handleRequestCorrection = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!correctionReason.trim()) return;
    setMessage(null);
    try {
      await api.requestPassportCorrection(correctionField, correctionReason.trim());
      setCorrectionReason("");
      setMessage("Trust Passport correction request submitted for human review.");
      loadData();
    } catch (err: unknown) {
      setMessage(err instanceof Error ? err.message : "Failed to submit correction.");
    }
  };

  const handleLeaveWaitlist = async (entryId: string) => {
    setMessage(null);
    try {
      await api.leaveWaitlist(entryId);
      setMessage("Removed from priority waitlist.");
      loadData();
    } catch (err: unknown) {
      setMessage(err instanceof Error ? err.message : "Could not leave waitlist.");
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

  const activeSub = subscriptions.find((s) => s.status === "ACTIVE" && s.audience === "TENANT");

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
        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            onClick={handleDownloadPdf}
            className="inline-flex items-center gap-1.5 rounded-xl bg-secondary px-3.5 py-2 text-xs font-bold text-white hover:bg-slate-800"
          >
            <Download className="h-3.5 w-3.5" /> Download PDF Statement
          </button>
          <span className="inline-flex w-fit items-center gap-1.5 rounded-full bg-emerald-50 px-3 py-1.5 text-xs font-semibold text-emerald-800">
            <Lock className="h-3.5 w-3.5" /> Consent-Controlled &amp; POPIA-Aligned
          </span>
        </div>
      </div>

      {message && (
        <div className="mt-4 rounded-xl border border-teal-200 bg-teal-50 p-3 text-sm text-teal-900">
          {message}
        </div>
      )}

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

            <div className="mt-5 grid grid-cols-2 gap-4 sm:grid-cols-4">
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
              <div className="rounded-xl bg-slate-50 p-4">
                <p className="text-xs text-slate-500">On-Time Payments</p>
                <p className="mt-1 text-2xl font-extrabold text-emerald-700">
                  {passport.onTimePaymentsCount ?? 0}
                </p>
              </div>
              <div className="rounded-xl bg-slate-50 p-4">
                <p className="text-xs text-slate-500">Active Shares</p>
                <p className="mt-1 text-2xl font-extrabold text-slate-900">
                  {passport.activeAndHistoricalShares.filter((s) => !s.revokedAt).length}
                </p>
              </div>
            </div>

            <p className="mt-4 text-sm text-slate-700">{passport.rentalBehaviourSummary}</p>
            {passport.verifiedLandlordReviews && passport.verifiedLandlordReviews.length > 0 && (
              <div className="mt-4 space-y-2 border-t border-slate-100 pt-3">
                <p className="text-xs font-bold uppercase tracking-wider text-slate-500">
                  Verified Landlord Reviews ({passport.verifiedLandlordReviews.length})
                </p>
                {passport.verifiedLandlordReviews.map((rev) => (
                  <div key={rev.id} className="rounded-xl bg-slate-50 p-3 text-xs">
                    <span className="font-bold text-amber-600">
                      {"★".repeat(rev.overallRating)} ({rev.overallRating}/5)
                    </span>
                    <p className="mt-1 text-slate-700">{rev.comment}</p>
                  </div>
                ))}
              </div>
            )}
            <p className="mt-2 rounded-xl bg-teal-50/70 p-3 text-xs leading-relaxed text-teal-900">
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

                <div className="mt-4 flex flex-wrap gap-2">
                  {b.status === "PAYMENT_PENDING_HOLD" && (
                    <button
                      onClick={() => handleConfirmPayment(b.id)}
                      className="flex-1 rounded-xl bg-primary py-2.5 text-sm font-semibold text-white hover:bg-primary-dark"
                    >
                      Complete Payment &amp; Confirm Stay
                    </button>
                  )}
                  <Link
                    to={`/bookings/${b.id}`}
                    className="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs font-bold text-slate-800 hover:bg-slate-100"
                  >
                    <ExternalLink className="h-3.5 w-3.5 text-primary" /> Open Stay Workspace
                  </Link>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      {/* Membership Subscription Manager (Strictly Separate from Accommodation Rent) */}
      <div className="mt-10 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h2 className="flex items-center gap-2 text-lg font-bold text-slate-900">
              <CreditCard className="h-5 w-5 text-primary" /> RoamHome Membership Plan
            </h2>
            <p className="text-xs text-slate-500">
              Billed separately from accommodation rent via SA PSP (no customer-funds wallet held).
            </p>
          </div>
          {activeSub && (
            <div className="flex items-center gap-2">
              <span className="rounded-full bg-emerald-100 px-3 py-1 text-xs font-bold text-emerald-800">
                Active: {activeSub.planCode} ({formatZar(activeSub.monthlyPriceCents)}/mo)
              </span>
              <button
                onClick={() => handleCancelSub(activeSub.id)}
                className="rounded-lg border border-red-200 px-2.5 py-1 text-xs font-semibold text-red-700 hover:bg-red-50"
              >
                Cancel
              </button>
            </div>
          )}
        </div>

        <div className="mt-4 grid grid-cols-1 gap-4 md:grid-cols-3">
          {plans.map((p) => {
            const isCurrent = activeSub?.planCode === p.code;
            return (
              <div key={p.id} className="flex flex-col justify-between rounded-xl border border-slate-200 p-4">
                <div>
                  <p className="text-sm font-bold text-slate-900">{p.name}</p>
                  <p className="mt-1 text-xl font-extrabold text-primary-dark">
                    {formatZar(p.monthlyPriceCents)}
                    <span className="text-xs font-normal text-slate-500"> / mo</span>
                  </p>
                  <p className="mt-1.5 text-xs text-slate-600">{p.description}</p>
                </div>
                <button
                  disabled={isCurrent}
                  onClick={() => handleSubscribe(p.code)}
                  className="mt-4 w-full rounded-xl bg-secondary py-2 text-xs font-bold text-white hover:bg-slate-800 disabled:bg-emerald-600"
                >
                  {isCurrent ? "Current Active Plan" : `Subscribe to ${p.name}`}
                </button>
              </div>
            );
          })}
        </div>
      </div>

      {/* Payment & Billing Statements */}
      <div className="mt-8 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h2 className="text-base font-bold text-slate-900">
              Billing History &amp; Transaction Statements ({statements.length})
            </h2>
            <p className="text-xs text-slate-500">
              Accommodation payments and membership subscription receipts are always itemized
              separately.
            </p>
          </div>
          {statements.length > 0 && (
            <button
              type="button"
              onClick={() => {
                const header = "Date,Reference,Type,AmountCents,Currency,Status\n";
                const rows = statements
                  .map(
                    (s) =>
                      `${s.createdAt},${s.providerReference || s.id},${s.paymentType},${s.amountCents},${s.currency},${s.status}`
                  )
                  .join("\n");
                const blob = new Blob([header + rows], { type: "text/csv" });
                const url = URL.createObjectURL(blob);
                const a = document.createElement("a");
                a.href = url;
                a.download = "roamhome-billing-statements.csv";
                a.click();
                URL.revokeObjectURL(url);
              }}
              className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50"
            >
              <Download className="h-3.5 w-3.5" /> Export CSV
            </button>
          )}
        </div>
        {statements.length === 0 ? (
          <p className="mt-3 text-xs text-slate-500">
            No PSP billing transactions recorded yet. Subscribe to a membership plan or complete a
            hosted checkout to see itemized statements here.
          </p>
        ) : (
          <div className="mt-3 overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-200 text-left text-xs">
              <thead className="bg-slate-50 font-semibold text-slate-600">
                <tr>
                  <th className="px-3 py-2">Date</th>
                  <th className="px-3 py-2">Reference</th>
                  <th className="px-3 py-2">Type</th>
                  <th className="px-3 py-2">Amount</th>
                  <th className="px-3 py-2">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {statements.map((st) => (
                  <tr key={st.id}>
                    <td className="px-3 py-2 text-slate-500">
                      {new Date(st.createdAt).toLocaleDateString("en-ZA")}
                    </td>
                    <td className="px-3 py-2 font-mono text-slate-700">
                      {st.providerReference || st.id.slice(0, 8)}
                    </td>
                    <td className="px-3 py-2 font-semibold text-secondary">{st.paymentType}</td>
                    <td className="px-3 py-2 font-bold text-slate-900">
                      {formatZar(st.amountCents, true)}
                    </td>
                    <td className="px-3 py-2">
                      <span className="rounded-full bg-emerald-50 px-2 py-0.5 font-semibold text-emerald-700">
                        {st.status}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Priority Waitlist & Passport Consent / Corrections */}
      <div className="mt-8 grid grid-cols-1 gap-6 lg:grid-cols-2">
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <h2 className="flex items-center gap-2 text-base font-bold text-slate-900">
            <ClipboardList className="h-4 w-4 text-primary" /> My Priority Waitlist (
            {waitlist.filter((w) => w.status === "ACTIVE").length} active)
          </h2>
          {waitlist.length === 0 ? (
            <p className="mt-3 text-xs text-slate-500">
              No waitlist entries yet. You can join a property's priority waitlist from any listing
              page.
            </p>
          ) : (
            <div className="mt-3 space-y-2.5">
              {waitlist.map((w) => (
                <div
                  key={w.id}
                  className="flex items-center justify-between rounded-xl bg-slate-50 p-3 text-xs"
                >
                  <div>
                    <p className="font-bold text-slate-900">
                      Desired {w.desiredCheckIn} ({w.desiredDurationDays} days)
                    </p>
                    <p className="text-slate-500">
                      Status: {w.status} • Contact: {w.contactPreference}
                    </p>
                  </div>
                  {w.status === "ACTIVE" && (
                    <button
                      onClick={() => handleLeaveWaitlist(w.id)}
                      className="rounded-lg border border-slate-300 bg-white px-2.5 py-1 font-semibold text-slate-700 hover:bg-slate-100"
                    >
                      Leave
                    </button>
                  )}
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <h2 className="text-base font-bold text-slate-900">
            Sharing Consents &amp; Data Corrections
          </h2>
          {passport && passport.activeAndHistoricalShares.length > 0 && (
            <div className="mt-3 space-y-2">
              {passport.activeAndHistoricalShares.map((s) => (
                <div
                  key={s.id}
                  className="flex items-center justify-between rounded-xl bg-slate-50 p-2.5 text-xs"
                >
                  <span>
                    {s.purpose} • {s.revokedAt ? "Revoked" : "Active"}
                  </span>
                  {!s.revokedAt && (
                    <button
                      onClick={() => handleRevokeShare(s.id)}
                      className="rounded-lg border border-red-200 px-2 py-0.5 font-semibold text-red-700"
                    >
                      Revoke
                    </button>
                  )}
                </div>
              ))}
            </div>
          )}

          <form onSubmit={handleRequestCorrection} className="mt-4 space-y-2.5 border-t border-slate-100 pt-4">
            <p className="text-xs font-semibold text-slate-700">
              Challenge or Request a Trust Passport Correction
            </p>
            <div className="flex gap-2">
              <select
                value={correctionField}
                onChange={(e) => setCorrectionField(e.target.value)}
                className="rounded-xl border border-slate-200 px-2.5 py-1.5 text-xs"
              >
                <option value="stay_history">Stay History</option>
                <option value="dispute_summary">Dispute Summary</option>
                <option value="identity_status">Identity Status</option>
              </select>
              <input
                type="text"
                required
                value={correctionReason}
                onChange={(e) => setCorrectionReason(e.target.value)}
                placeholder="Explain what should be reviewed..."
                className="flex-1 rounded-xl border border-slate-200 px-3 py-1.5 text-xs"
              />
            </div>
            <button
              type="submit"
              className="rounded-xl bg-secondary px-4 py-1.5 text-xs font-bold text-white"
            >
              Submit Correction Request
            </button>
          </form>

          {corrections.length > 0 && (
            <div className="mt-3 space-y-1.5 text-xs text-slate-600">
              {corrections.map((c) => (
                <p key={c.id} className="rounded-lg bg-slate-50 px-2.5 py-1.5">
                  <strong>{c.fieldReference}</strong> ({c.status}): {c.reason}
                </p>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
