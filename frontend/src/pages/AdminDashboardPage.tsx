import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import {
  Activity,
  Building2,
  CheckCircle2,
  Lock,
  Scale,
  ShieldAlert,
  ShieldCheck,
  Users,
} from "lucide-react";
import {
  AdminMetrics,
  AdminUserSummary,
  api,
  AuditChainVerification,
  LedgerReconciliation,
  ReviewRecord,
  SafetyCase,
  TrustPassportCorrectionRecord,
  WaitlistEntryRecord,
} from "../lib/api";
import { useAuth } from "../lib/auth";
import { formatZar } from "../lib/format";

export function AdminDashboardPage() {
  const { user } = useAuth();
  const isAdmin = user?.roles.includes("ADMIN") ?? false;
  const isOps = (user?.roles.includes("SUPPORT_OPS") || isAdmin) ?? false;

  const [tab, setTab] = useState<"OVERVIEW" | "SAFETY" | "MODERATION" | "USERS">("OVERVIEW");
  const [metrics, setMetrics] = useState<AdminMetrics | null>(null);
  const [ledger, setLedger] = useState<LedgerReconciliation | null>(null);
  const [auditCheck, setAuditCheck] = useState<AuditChainVerification | null>(null);
  const [safetyCases, setSafetyCases] = useState<SafetyCase[]>([]);
  const [statusFilter, setStatusFilter] = useState<string>("");
  const [usersList, setUsersList] = useState<AdminUserSummary[]>([]);
  const [reviews, setReviews] = useState<ReviewRecord[]>([]);
  const [corrections, setCorrections] = useState<TrustPassportCorrectionRecord[]>([]);
  const [waitlist, setWaitlist] = useState<WaitlistEntryRecord[]>([]);
  const [feeBpsInput, setFeeBpsInput] = useState("500");
  const [promoCodeInput, setPromoCodeInput] = useState("");
  const [notes, setNotes] = useState<Record<string, string>>({});
  const [feedback, setFeedback] = useState<string | null>(null);

  const loadData = () => {
    if (!isOps) return;
    api.getAdminMetrics().then(setMetrics).catch(() => setMetrics(null));
    api.getAllSafetyCases(statusFilter || undefined).then(setSafetyCases).catch(() => setSafetyCases([]));
    api.getAdminReviews().then(setReviews).catch(() => setReviews([]));
    api.getAdminCorrections().then(setCorrections).catch(() => setCorrections([]));
    api.getAdminWaitlist().then(setWaitlist).catch(() => setWaitlist([]));
    if (isAdmin) {
      api.getLedgerReconciliation().then(setLedger).catch(() => setLedger(null));
      api.verifyAuditChain().then(setAuditCheck).catch(() => setAuditCheck(null));
      api.getAdminUsers().then(setUsersList).catch(() => setUsersList([]));
      api
        .getAdminSettings()
        .then((s) => {
          setFeeBpsInput(String(s.platformFeeBps));
          setPromoCodeInput(s.activePromoCode || "");
        })
        .catch(() => {});
    }
  };

  useEffect(() => {
    loadData();
  }, [isOps, isAdmin, statusFilter]);

  const handleTriage = async (
    caseId: string,
    newStatus: "IN_REVIEW" | "ESCALATED" | "RESOLVED" | "CLOSED"
  ) => {
    setFeedback(null);
    const note = notes[caseId]?.trim() || `Case moved to ${newStatus} by Support Ops.`;
    try {
      const updated = await api.triageSafetyCase(caseId, {
        status: newStatus,
        resolutionNotes: note,
      });
      setFeedback(
        `Safety case ${updated.caseReference} updated to ${updated.status}; reporter notified.`
      );
      loadData();
    } catch (err: unknown) {
      setFeedback(err instanceof Error ? err.message : "Failed to triage safety case.");
    }
  };

  if (!user || !isOps) {
    return (
      <div className="mx-auto max-w-2xl px-4 py-16 text-center">
        <ShieldCheck className="mx-auto h-12 w-12 text-secondary" />
        <h1 className="mt-4 text-2xl font-bold text-slate-900">
          Admin &amp; Support Operations Console
        </h1>
        <p className="mt-2 text-sm text-slate-600">
          Restricted to authorised Administrators and Support Ops personnel.
        </p>
        <Link
          to="/auth"
          className="mt-6 inline-block rounded-xl bg-secondary px-6 py-3 text-sm font-semibold text-white"
        >
          Sign in with Staff Account
        </Link>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 sm:text-3xl">
            Admin &amp; Operations Command Centre
          </h1>
          <p className="mt-1 text-sm text-slate-600">
            Marketplace KPIs, Safety Centre triage, double-entry ledger reconciliation, and launch
            hardening telemetry.
          </p>
        </div>

        <div className="inline-flex rounded-xl border border-slate-200 bg-slate-100 p-1 text-xs font-bold">
          <button
            onClick={() => setTab("OVERVIEW")}
            className={`rounded-lg px-3 py-2 ${
              tab === "OVERVIEW" ? "bg-white text-slate-900 shadow-sm" : "text-slate-600"
            }`}
          >
            Overview &amp; Hardening
          </button>
          <button
            onClick={() => setTab("SAFETY")}
            className={`rounded-lg px-3 py-2 ${
              tab === "SAFETY" ? "bg-white text-slate-900 shadow-sm" : "text-slate-600"
            }`}
          >
            Safety Queue ({metrics?.safety.openCases ?? 0} Open)
          </button>
          <button
            onClick={() => setTab("MODERATION")}
            className={`rounded-lg px-3 py-2 ${
              tab === "MODERATION" ? "bg-white text-slate-900 shadow-sm" : "text-slate-600"
            }`}
          >
            Moderation &amp; Ops
          </button>
          {isAdmin && (
            <button
              onClick={() => setTab("USERS")}
              className={`rounded-lg px-3 py-2 ${
                tab === "USERS" ? "bg-white text-slate-900 shadow-sm" : "text-slate-600"
              }`}
            >
              Users ({metrics?.users.total ?? 0})
            </button>
          )}
        </div>
      </div>

      {feedback && (
        <div className="mt-5 rounded-xl border border-teal-200 bg-teal-50 p-3.5 text-sm text-teal-900">
          {feedback}
        </div>
      )}

      {/* Top KPI Cards */}
      {metrics && (
        <div className="mt-6 grid grid-cols-2 gap-4 lg:grid-cols-4">
          <div className="rounded-2xl border border-slate-200 bg-white p-4 sm:p-5">
            <p className="flex items-center gap-1.5 text-xs font-medium text-slate-500">
              <Users className="h-4 w-4 text-primary" /> Verified Accounts
            </p>
            <p className="mt-2 text-2xl font-extrabold text-slate-900">
              {metrics.users.verifiedIdentityCount} / {metrics.users.total}
            </p>
            <p className="mt-1 text-[11px] text-slate-500">
              Pending KYC cases: {metrics.verification.pendingCasesCount}
            </p>
          </div>

          <div className="rounded-2xl border border-slate-200 bg-white p-4 sm:p-5">
            <p className="flex items-center gap-1.5 text-xs font-medium text-slate-500">
              <Building2 className="h-4 w-4 text-emerald-600" /> Active Homes
            </p>
            <p className="mt-2 text-2xl font-extrabold text-slate-900">
              {metrics.properties.activeCount} / {metrics.properties.total}
            </p>
            <p className="mt-1 text-[11px] text-slate-500">
              L2 Safety Checked: {metrics.properties.level2PhysicalSafetyCheckedCount}
            </p>
          </div>

          <div className="rounded-2xl border border-slate-200 bg-white p-4 sm:p-5">
            <p className="flex items-center gap-1.5 text-xs font-medium text-slate-500">
              <Activity className="h-4 w-4 text-primary" /> Bookings &amp; Avg Stay
            </p>
            <p className="mt-2 text-2xl font-extrabold text-slate-900">
              {metrics.bookings.total} ({metrics.bookings.averageStayDays}d avg)
            </p>
            <p className="mt-1 text-[11px] text-emerald-700">
              14-day invariant: {metrics.bookings.minimumStayInvariantHeld ? "HELD" : "VIOLATION"}
            </p>
          </div>

          <div className="rounded-2xl border border-slate-200 bg-white p-4 sm:p-5">
            <p className="flex items-center gap-1.5 text-xs font-medium text-slate-500">
              <Scale className="h-4 w-4 text-secondary" /> Confirmed Accommodation GMV
            </p>
            <p className="mt-2 text-2xl font-extrabold text-slate-900">
              {formatZar(metrics.financials.grossAccommodationCents)}
            </p>
            <p className="mt-1 text-[11px] text-slate-500">
              Platform fees: {formatZar(metrics.financials.platformFeeRevenueCents)}
            </p>
          </div>
        </div>
      )}

      {tab === "OVERVIEW" && metrics && (
        <div className="mt-6 grid grid-cols-1 gap-6 lg:grid-cols-2">
          {/* Regulatory & Hardening Panel */}
          <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
            <div className="flex items-center gap-2">
              <Lock className="h-5 w-5 text-primary" />
              <h2 className="text-base font-bold text-slate-900">
                Launch Hardening &amp; SA Regulatory Controls
              </h2>
            </div>

            <div className="mt-4 space-y-2.5 text-xs">
              <div className="flex items-center justify-between rounded-xl bg-slate-50 px-3.5 py-2.5">
                <span className="font-medium text-slate-700">Minimum Stay Invariant</span>
                <span className="font-bold text-emerald-700">
                  {metrics.compliance.minimumStayDays} consecutive days
                </span>
              </div>
              <div className="flex items-center justify-between rounded-xl bg-slate-50 px-3.5 py-2.5">
                <span className="font-medium text-slate-700">Customer-Funds Wallet (SARB Caution)</span>
                <span className="font-bold text-emerald-700">
                  {metrics.compliance.customerWalletEnabled ? "ENABLED" : "DISABLED (Compliant)"}
                </span>
              </div>
              <div className="flex items-center justify-between rounded-xl bg-slate-50 px-3.5 py-2.5">
                <span className="font-medium text-slate-700">Direct Deposit Holding</span>
                <span className="font-bold text-emerald-700">
                  {metrics.compliance.depositsEnabled ? "ENABLED" : "DISABLED (Compliant)"}
                </span>
              </div>
              <div className="flex items-center justify-between rounded-xl bg-slate-50 px-3.5 py-2.5">
                <span className="font-medium text-slate-700">SHA-256 Audit Hash Chain</span>
                <span
                  className={`inline-flex items-center gap-1 font-bold ${
                    (auditCheck?.valid ?? metrics.auditChain.valid)
                      ? "text-emerald-700"
                      : "text-red-700"
                  }`}
                >
                  <CheckCircle2 className="h-3.5 w-3.5" />
                  {(auditCheck?.valid ?? metrics.auditChain.valid)
                    ? `VERIFIED (${auditCheck?.totalEvents ?? metrics.auditChain.totalEvents} events)`
                    : "BROKEN"}
                </span>
              </div>
              <div className="flex items-center justify-between rounded-xl bg-slate-50 px-3.5 py-2.5">
                <span className="font-medium text-slate-700">Double-Entry Ledger Balance</span>
                <span
                  className={`font-bold ${
                    metrics.financials.ledgerBalanced ? "text-emerald-700" : "text-red-700"
                  }`}
                >
                  {metrics.financials.ledgerBalanced ? "BALANCED (Debits == Credits)" : "IMBALANCED"}
                </span>
              </div>
              <div className="flex items-center justify-between rounded-xl bg-slate-50 px-3.5 py-2.5">
                <span className="font-medium text-slate-700">Maintenance &amp; Cancellation Telemetry</span>
                <span className="font-bold text-slate-800">
                  {metrics.maintenance?.outstandingCases ?? 0} open maint •{" "}
                  {metrics.bookings.cancellationRatePct ?? 0}% cancel rate
                </span>
              </div>
            </div>

            {isAdmin && (
              <form
                onSubmit={async (e) => {
                  e.preventDefault();
                  setFeedback(null);
                  try {
                    await api.updateAdminSettings({
                      platformFeeBps: Number(feeBpsInput),
                      activePromoCode: promoCodeInput,
                    });
                    setFeedback("Configurable platform fee & promotion settings saved (audit-logged).");
                    loadData();
                  } catch (err: unknown) {
                    setFeedback(err instanceof Error ? err.message : "Failed to save settings.");
                  }
                }}
                className="mt-5 border-t border-slate-100 pt-4"
              >
                <p className="text-xs font-bold text-slate-800">Configurable Platform Fee &amp; Promo</p>
                <div className="mt-2 flex flex-wrap gap-2">
                  <input
                    type="number"
                    min={0}
                    max={3000}
                    value={feeBpsInput}
                    onChange={(e) => setFeeBpsInput(e.target.value)}
                    aria-label="Platform Fee BPS"
                    className="w-28 rounded-xl border border-slate-200 px-3 py-1.5 text-xs"
                  />
                  <input
                    type="text"
                    value={promoCodeInput}
                    onChange={(e) => setPromoCodeInput(e.target.value)}
                    placeholder="Promo code (optional)"
                    className="flex-1 rounded-xl border border-slate-200 px-3 py-1.5 text-xs"
                  />
                  <button
                    type="submit"
                    className="rounded-xl bg-secondary px-4 py-1.5 text-xs font-bold text-white"
                  >
                    Save Settings
                  </button>
                </div>
              </form>
            )}
          </div>

          {/* Double-Entry Ledger Reconciliation */}
          <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
            <div className="flex items-center justify-between">
              <h2 className="text-base font-bold text-slate-900">
                Double-Entry Ledger Reconciliation
              </h2>
              <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-xs font-semibold text-slate-700">
                {metrics.financials.currency}
              </span>
            </div>
            <p className="mt-1 text-xs text-slate-500">
              Accommodation payments and membership subscriptions are posted to strictly separate
              revenue accounts via regulated SA PSP clearing.
            </p>

            {ledger && ledger.accounts.length > 0 ? (
              <div className="mt-4 overflow-x-auto">
                <table className="min-w-full divide-y divide-slate-200 text-left text-xs">
                  <thead className="bg-slate-50 font-semibold text-slate-600">
                    <tr>
                      <th className="px-3 py-2">Account</th>
                      <th className="px-3 py-2">Debits</th>
                      <th className="px-3 py-2">Credits</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {ledger.accounts.map((a) => (
                      <tr key={a.accountCode}>
                        <td className="px-3 py-2 font-mono font-semibold text-slate-800">
                          {a.accountCode}
                        </td>
                        <td className="px-3 py-2 text-slate-600">{formatZar(a.debitsCents)}</td>
                        <td className="px-3 py-2 text-slate-600">{formatZar(a.creditsCents)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ) : (
              <div className="mt-4 rounded-xl border border-dashed border-slate-200 p-4 text-xs text-slate-500">
                No PSP ledger postings captured yet in this session. Complete a hosted PSP checkout
                webhook or subscribe to a membership plan to inspect live balanced entries.
              </div>
            )}
          </div>
        </div>
      )}

      {tab === "SAFETY" && (
        <div className="mt-6">
          <div className="flex flex-wrap items-center gap-2">
            {["", "OPEN", "IN_REVIEW", "ESCALATED", "RESOLVED", "CLOSED"].map((st) => (
              <button
                key={st || "ALL"}
                onClick={() => setStatusFilter(st)}
                className={`rounded-full px-3 py-1 text-xs font-bold ${
                  statusFilter === st
                    ? "bg-secondary text-white"
                    : "border border-slate-200 bg-white text-slate-600 hover:bg-slate-50"
                }`}
              >
                {st || "ALL"}
              </button>
            ))}
          </div>

          <div className="mt-4 grid grid-cols-1 gap-4 lg:grid-cols-2">
            {safetyCases.map((c) => (
              <div
                key={c.id}
                className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
              >
                <div className="flex flex-wrap items-start justify-between gap-2">
                  <div>
                    <div className="flex items-center gap-2">
                      <ShieldAlert className="h-4 w-4 text-red-600" />
                      <h3 className="text-sm font-bold text-slate-900">
                        {c.caseReference} • {c.category.replaceAll("_", " ")}
                      </h3>
                    </div>
                    <p className="mt-0.5 text-xs text-slate-500">
                      Preferred contact: {c.preferredContactMethod} •{" "}
                      {new Date(c.createdAt).toLocaleString("en-ZA")}
                    </p>
                  </div>
                  <span className="rounded-full bg-amber-50 px-2.5 py-0.5 text-xs font-bold text-amber-800">
                    {c.status} ({c.severity})
                  </span>
                </div>

                <p className="mt-3 text-xs leading-relaxed text-slate-700">{c.description}</p>

                {c.resolutionNotes && (
                  <p className="mt-2 rounded-lg bg-slate-50 p-2.5 text-xs text-slate-600">
                    <strong>Current Notes:</strong> {c.resolutionNotes}
                  </p>
                )}

                <input
                  type="text"
                  value={notes[c.id] ?? ""}
                  onChange={(e) => setNotes((prev) => ({ ...prev, [c.id]: e.target.value }))}
                  placeholder="Triage / resolution note (sent to reporter & audit-logged)..."
                  className="mt-3 w-full rounded-xl border border-slate-200 px-3 py-2 text-xs"
                />

                <div className="mt-3 flex flex-wrap gap-2">
                  <button
                    onClick={() => handleTriage(c.id, "IN_REVIEW")}
                    className="rounded-xl border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                  >
                    In Review
                  </button>
                  <button
                    onClick={() => handleTriage(c.id, "ESCALATED")}
                    className="rounded-xl border border-red-200 px-3 py-1.5 text-xs font-semibold text-red-700 hover:bg-red-50"
                  >
                    Escalate
                  </button>
                  <button
                    onClick={() => handleTriage(c.id, "RESOLVED")}
                    className="rounded-xl bg-primary px-3 py-1.5 text-xs font-bold text-white hover:bg-primary-dark"
                  >
                    Mark Resolved
                  </button>
                  <button
                    onClick={() => handleTriage(c.id, "CLOSED")}
                    className="rounded-xl bg-secondary px-3 py-1.5 text-xs font-bold text-white hover:bg-slate-800"
                  >
                    Close
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {tab === "MODERATION" && (
        <div className="mt-6 grid grid-cols-1 gap-6 lg:grid-cols-2">
          {/* Review Moderation */}
          <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
            <h2 className="text-base font-bold text-slate-900">
              Review Moderation ({reviews.length})
            </h2>
            <div className="mt-3 space-y-3">
              {reviews.map((r) => (
                <div key={r.id} className="rounded-xl bg-slate-50 p-3 text-xs">
                  <div className="flex items-center justify-between">
                    <span className="font-bold text-slate-900">
                      {"★".repeat(r.overallRating)} • {r.reviewDirection}
                    </span>
                    <span className="rounded-full bg-white px-2 py-0.5 font-bold text-slate-700">
                      {r.moderationStatus}
                    </span>
                  </div>
                  <p className="mt-1 text-slate-600">{r.comment}</p>
                  <div className="mt-2 flex gap-2">
                    <button
                      onClick={async () => {
                        await api.moderateReview(r.id, "PUBLISHED", "Approved by moderation");
                        setFeedback("Review published.");
                        loadData();
                      }}
                      className="rounded-lg bg-emerald-600 px-2.5 py-1 font-bold text-white"
                    >
                      Publish
                    </button>
                    <button
                      onClick={async () => {
                        await api.moderateReview(r.id, "HIDDEN", "Hidden by moderation");
                        setFeedback("Review hidden.");
                        loadData();
                      }}
                      className="rounded-lg border border-red-200 px-2.5 py-1 font-semibold text-red-700"
                    >
                      Hide
                    </button>
                  </div>
                </div>
              ))}
            </div>
          </div>

          {/* Trust Passport Corrections & Waitlist Oversight */}
          <div className="space-y-6">
            <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <h2 className="text-base font-bold text-slate-900">
                Trust Passport Correction Requests ({corrections.length})
              </h2>
              <div className="mt-3 space-y-2.5">
                {corrections.length === 0 ? (
                  <p className="text-xs text-slate-500">No open correction requests.</p>
                ) : (
                  corrections.map((c) => (
                    <div key={c.id} className="rounded-xl bg-slate-50 p-3 text-xs">
                      <div className="flex items-center justify-between">
                        <span className="font-bold text-slate-900">{c.fieldReference}</span>
                        <span className="rounded-full bg-white px-2 py-0.5 font-bold">{c.status}</span>
                      </div>
                      <p className="mt-1 text-slate-600">{c.reason}</p>
                      {c.status !== "RESOLVED" && (
                        <button
                          onClick={async () => {
                            await api.resolveAdminCorrection(
                              c.id,
                              "RESOLVED",
                              "Reviewed and verified against booking ledger."
                            );
                            setFeedback("Trust Passport correction resolved.");
                            loadData();
                          }}
                          className="mt-2 rounded-lg bg-primary px-3 py-1 font-bold text-white"
                        >
                          Resolve Correction
                        </button>
                      )}
                    </div>
                  ))
                )}
              </div>
            </div>

            <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <h2 className="text-base font-bold text-slate-900">
                Priority Waitlist Oversight ({waitlist.length})
              </h2>
              <div className="mt-3 space-y-2 text-xs">
                {waitlist.length === 0 ? (
                  <p className="text-xs text-slate-500">No waitlist entries recorded.</p>
                ) : (
                  waitlist.map((w) => (
                    <div key={w.id} className="flex items-center justify-between rounded-xl bg-slate-50 p-2.5">
                      <span>
                        Check-in {w.desiredCheckIn} ({w.desiredDurationDays}d) • {w.contactPreference}
                      </span>
                      <span className="font-bold text-secondary">{w.status}</span>
                    </div>
                  ))
                )}
              </div>
            </div>
          </div>
        </div>
      )}

      {tab === "USERS" && isAdmin && (
        <div className="mt-6 overflow-x-auto rounded-2xl border border-slate-200 bg-white">
          <table className="min-w-full divide-y divide-slate-200 text-left text-xs">
            <thead className="bg-slate-50 font-semibold text-slate-600">
              <tr>
                <th className="px-4 py-3">Name</th>
                <th className="px-4 py-3">Email</th>
                <th className="px-4 py-3">Roles</th>
                <th className="px-4 py-3">Identity KYC</th>
                <th className="px-4 py-3">MFA</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {usersList.map((u) => (
                <tr key={u.id}>
                  <td className="px-4 py-2.5 font-semibold text-slate-900">{u.fullName}</td>
                  <td className="px-4 py-2.5 text-slate-600">{u.email}</td>
                  <td className="px-4 py-2.5 font-mono text-[11px] text-secondary">
                    {u.roles.join(", ")}
                  </td>
                  <td className="px-4 py-2.5">
                    {u.identityVerified ? (
                      <span className="rounded-full bg-emerald-100 px-2 py-0.5 font-semibold text-emerald-800">
                        Verified
                      </span>
                    ) : (
                      <span className="rounded-full bg-slate-100 px-2 py-0.5 text-slate-600">
                        Unverified
                      </span>
                    )}
                  </td>
                  <td className="px-4 py-2.5">{u.mfaEnabled ? "Enabled" : "Off"}</td>
                  <td className="px-4 py-2.5 font-medium text-slate-700">{u.accountStatus}</td>
                  <td className="px-4 py-2.5">
                    {!u.roles.includes("ADMIN") && (
                      <button
                        onClick={async () => {
                          const next = u.accountStatus === "ACTIVE" ? "RESTRICTED" : "ACTIVE";
                          await api.updateUserStatus(u.id, next, "Admin governance review");
                          setFeedback(`Account ${u.email} updated to ${next}.`);
                          loadData();
                        }}
                        className="rounded-lg border border-slate-200 px-2.5 py-1 text-[11px] font-semibold text-slate-700 hover:bg-slate-50"
                      >
                        {u.accountStatus === "ACTIVE" ? "Restrict" : "Activate"}
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
