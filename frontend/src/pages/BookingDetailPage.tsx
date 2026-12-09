import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import {
  ArrowLeft,
  CalendarPlus,
  CheckCircle2,
  ClipboardCheck,
  FileSignature,
  MessageSquare,
  Send,
  Star,
  Wrench,
} from "lucide-react";
import {
  api,
  BookingAgreementRecord,
  BookingExtensionRecord,
  BookingMessageRecord,
  BookingRecord,
  ConditionReportRecord,
  MaintenanceRequestRecord,
  PropertySummary,
  ReviewRecord,
} from "../lib/api";
import { useAuth } from "../lib/auth";
import { addDaysIso, formatZar } from "../lib/format";

type Tab = "AGREEMENTS" | "MESSAGES" | "EXTENSIONS" | "OPS" | "REVIEWS";

export function BookingDetailPage() {
  const { id } = useParams();
  const { user } = useAuth();
  const [tab, setTab] = useState<Tab>("AGREEMENTS");
  const [booking, setBooking] = useState<BookingRecord | null>(null);
  const [property, setProperty] = useState<PropertySummary | null>(null);
  const [agreements, setAgreements] = useState<BookingAgreementRecord[]>([]);
  const [messages, setMessages] = useState<BookingMessageRecord[]>([]);
  const [extensions, setExtensions] = useState<BookingExtensionRecord[]>([]);
  const [reports, setReports] = useState<ConditionReportRecord[]>([]);
  const [maintenance, setMaintenance] = useState<MaintenanceRequestRecord[]>([]);
  const [reviews, setReviews] = useState<ReviewRecord[]>([]);

  const [feedback, setFeedback] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  // Forms
  const [msgBody, setMsgBody] = useState("");
  const [extDate, setExtDate] = useState("");
  const [reportType, setReportType] = useState<"CHECK_IN" | "CHECK_OUT">("CHECK_IN");
  const [roomCondition, setRoomCondition] = useState("EXCELLENT");
  const [roomNotes, setRoomNotes] = useState("All fixtures, locks, and inverter checked.");
  const [maintCategory, setMaintCategory] = useState("ELECTRICAL_INVERTER");
  const [maintUrgency, setMaintUrgency] = useState("MEDIUM");
  const [maintDesc, setMaintDesc] = useState("");
  const [rating, setRating] = useState(5);
  const [reviewComment, setReviewComment] = useState("");
  const [replyText, setReplyText] = useState<Record<string, string>>({});

  const isTenant = booking && user ? booking.tenantId === user.id : false;
  const isLandlord = property && user ? property.landlordId === user.id : false;

  const loadAll = async () => {
    if (!id || !user) return;
    try {
      const b = await api.getBooking(id);
      setBooking(b);
      setExtDate((prev) => prev || addDaysIso(b.checkOutDate, 7));

      const [prop, ags, msgs, exts, reps, maints] = await Promise.all([
        api.getProperty(b.propertyId).catch(() => null),
        api.listAgreements(id).catch(() => []),
        api.listBookingMessages(id).catch(() => []),
        api.listBookingExtensions(id).catch(() => []),
        api.listConditionReports(id).catch(() => []),
        api.myMaintenance().catch(() => []),
      ]);
      setProperty(prop);
      setAgreements(ags);
      setMessages(msgs);
      setExtensions(exts);
      setReports(reps);
      setMaintenance(maints.filter((m) => m.bookingId === id || m.propertyId === b.propertyId));

      if (prop) {
        const revs = await api.propertyReviews(prop.id).catch(() => []);
        setReviews(revs.filter((r) => r.bookingId === id));
      }
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : "Could not load booking workspace.");
    }
  };

  useEffect(() => {
    loadAll();
  }, [id, user]);

  const runAction = async (fn: () => Promise<unknown>, successMsg: string) => {
    setError(null);
    setFeedback(null);
    try {
      await fn();
      setFeedback(successMsg);
      await loadAll();
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : "Action failed.");
    }
  };

  if (!user) {
    return (
      <div className="mx-auto max-w-2xl px-4 py-16 text-center">
        <p className="text-sm text-slate-600">Sign in to access your stay workspace.</p>
        <Link to="/auth" className="mt-4 inline-block rounded-xl bg-primary px-6 py-2.5 text-sm font-semibold text-white">
          Sign in
        </Link>
      </div>
    );
  }

  if (!booking) {
    return (
      <div className="mx-auto max-w-5xl px-4 py-12 text-center text-sm text-slate-600">
        {error ? <span className="text-red-600">{error}</span> : "Loading stay workspace..."}
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-6xl px-4 py-8 sm:px-6 lg:px-8">
      <Link
        to={isLandlord ? "/landlord" : "/trust-passport"}
        className="inline-flex items-center gap-1.5 text-sm font-medium text-slate-600 hover:text-primary-dark"
      >
        <ArrowLeft className="h-4 w-4" /> Back to {isLandlord ? "Landlord Portal" : "Trust Passport"}
      </Link>

      {/* Header & Lifecycle Actions */}
      <div className="mt-4 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
        <div className="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
          <div>
            <span className="rounded-full bg-primary/10 px-3 py-1 text-xs font-bold text-primary-dark">
              {booking.status.replaceAll("_", " ")}
            </span>
            <h1 className="mt-2 text-2xl font-extrabold text-slate-900">
              {property?.title ?? "RoamHome Stay Workspace"}
            </h1>
            <p className="mt-1 text-sm text-slate-600">
              {booking.checkInDate} → {booking.checkOutDate} ({booking.stayDays} consecutive days) •{" "}
              {booking.guestsCount} guest(s)
            </p>
            <p className="mt-1 text-xs text-slate-500">
              Total: <strong>{formatZar(booking.totalDueCents, true)}</strong> (Accommodation{" "}
              {formatZar(booking.accommodationAmountCents, true)} + Fee{" "}
              {formatZar(booking.platformFeeCents, true)} + Cleaning{" "}
              {formatZar(booking.cleaningFeeCents, true)})
            </p>
          </div>

          <div className="flex flex-wrap gap-2">
            {isTenant && booking.status === "PAYMENT_PENDING_HOLD" && (
              <button
                onClick={() =>
                  runAction(
                    () => api.confirmBookingPayment(booking.id),
                    "Payment confirmed and Digital Agreement issued!"
                  )
                }
                className="rounded-xl bg-primary px-4 py-2 text-xs font-bold text-white hover:bg-primary-dark"
              >
                Complete Payment &amp; Confirm
              </button>
            )}
            {booking.status === "CONFIRMED" && (
              <button
                onClick={() =>
                  runAction(
                    () => api.checkInBooking(booking.id),
                    "Stay checked in! Status is now CHECKED_IN."
                  )
                }
                className="rounded-xl bg-emerald-600 px-4 py-2 text-xs font-bold text-white hover:bg-emerald-700"
              >
                Confirm Check-In
              </button>
            )}
            {booking.status === "CHECKED_IN" && (
              <button
                onClick={() =>
                  runAction(
                    () => api.checkOutBooking(booking.id),
                    "Stay completed! Two-way reviews are now unlocked."
                  )
                }
                className="rounded-xl bg-secondary px-4 py-2 text-xs font-bold text-white hover:bg-slate-800"
              >
                Confirm Check-Out (Complete Stay)
              </button>
            )}
            {isTenant &&
              booking.status !== "COMPLETED" &&
              booking.status !== "CANCELLED" && (
                <button
                  onClick={() =>
                    runAction(
                      () => api.cancelBooking(booking.id, "Cancelled by tenant via workspace"),
                      "Booking cancelled."
                    )
                  }
                  className="rounded-xl border border-red-200 px-3 py-2 text-xs font-semibold text-red-700 hover:bg-red-50"
                >
                  Cancel Stay
                </button>
              )}
          </div>
        </div>
      </div>

      {feedback && (
        <div className="mt-4 flex items-center gap-2 rounded-xl border border-emerald-200 bg-emerald-50 p-3 text-sm text-emerald-900">
          <CheckCircle2 className="h-4 w-4 shrink-0" />
          <span>{feedback}</span>
        </div>
      )}
      {error && (
        <div className="mt-4 rounded-xl border border-red-200 bg-red-50 p-3 text-sm text-red-800">
          {error}
        </div>
      )}

      {/* Workspace Tabs */}
      <div className="mt-6 flex flex-wrap gap-2 border-b border-slate-200 pb-3">
        {[
          { id: "AGREEMENTS" as const, label: `Agreements (${agreements.length})`, icon: FileSignature },
          { id: "MESSAGES" as const, label: `Messages (${messages.length})`, icon: MessageSquare },
          { id: "EXTENSIONS" as const, label: `Extensions (${extensions.length})`, icon: CalendarPlus },
          {
            id: "OPS" as const,
            label: `Condition & Maintenance (${reports.length + maintenance.length})`,
            icon: Wrench,
          },
          { id: "REVIEWS" as const, label: `Two-Way Reviews (${reviews.length})`, icon: Star },
        ].map((t) => {
          const Icon = t.icon;
          return (
            <button
              key={t.id}
              onClick={() => setTab(t.id)}
              className={`inline-flex items-center gap-1.5 rounded-xl px-3.5 py-2 text-xs font-bold transition ${
                tab === t.id
                  ? "bg-secondary text-white shadow-sm"
                  : "border border-slate-200 bg-white text-slate-700 hover:bg-slate-50"
              }`}
            >
              <Icon className="h-3.5 w-3.5" /> {t.label}
            </button>
          );
        })}
      </div>

      {/* TAB 1: DIGITAL AGREEMENTS */}
      {tab === "AGREEMENTS" && (
        <div className="mt-5 space-y-4">
          {agreements.length === 0 ? (
            <p className="rounded-2xl border border-dashed border-slate-300 p-6 text-sm text-slate-500">
              A versioned Digital Booking Agreement is automatically issued as soon as payment is
              confirmed.
            </p>
          ) : (
            agreements.map((ag) => (
              <div key={ag.id} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <h2 className="text-base font-bold text-slate-900">
                      {ag.agreementType.replaceAll("_", " ")} • Version {ag.versionNumber}
                    </h2>
                    <p className="text-xs text-slate-500">
                      Issued {new Date(ag.createdAt).toLocaleString("en-ZA")}
                    </p>
                  </div>
                  <div className="flex flex-wrap gap-2 text-xs">
                    <span
                      className={`rounded-full px-2.5 py-0.5 font-semibold ${
                        ag.tenantAcceptedAt
                          ? "bg-emerald-100 text-emerald-800"
                          : "bg-amber-50 text-amber-800"
                      }`}
                    >
                      Tenant: {ag.tenantAcceptedAt ? "Accepted" : "Pending"}
                    </span>
                    <span
                      className={`rounded-full px-2.5 py-0.5 font-semibold ${
                        ag.landlordAcceptedAt
                          ? "bg-emerald-100 text-emerald-800"
                          : "bg-amber-50 text-amber-800"
                      }`}
                    >
                      Landlord: {ag.landlordAcceptedAt ? "Accepted" : "Pending"}
                    </span>
                  </div>
                </div>
                <pre className="mt-4 max-h-64 overflow-y-auto whitespace-pre-wrap rounded-xl bg-slate-50 p-4 font-sans text-xs leading-relaxed text-slate-700">
                  {ag.termsBody}
                </pre>
                {((isTenant && !ag.tenantAcceptedAt) || (isLandlord && !ag.landlordAcceptedAt)) && (
                  <button
                    onClick={() =>
                      runAction(
                        () => api.acceptAgreement(ag.id),
                        `Agreement v${ag.versionNumber} accepted and recorded in audit log.`
                      )
                    }
                    className="mt-4 rounded-xl bg-primary px-4 py-2 text-xs font-bold text-white hover:bg-primary-dark"
                  >
                    Accept Digital Agreement (v{ag.versionNumber})
                  </button>
                )}
              </div>
            ))
          )}
        </div>
      )}

      {/* TAB 2: BOOKING-SCOPED MESSAGING */}
      {tab === "MESSAGES" && (
        <div className="mt-5 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <h2 className="text-base font-bold text-slate-900">Booking-Scoped Private Thread</h2>
          <p className="text-xs text-slate-500">
            Only the booking tenant, property landlord, and authorised Support Ops can view these
            messages.
          </p>

          <div className="mt-4 max-h-80 space-y-3 overflow-y-auto rounded-xl bg-slate-50 p-4">
            {messages.length === 0 ? (
              <p className="text-xs text-slate-500">No messages yet. Start the conversation below.</p>
            ) : (
              messages.map((m) => {
                const mine = m.senderId === user.id;
                return (
                  <div
                    key={m.id}
                    className={`max-w-lg rounded-xl p-3 text-xs ${
                      mine
                        ? "ml-auto bg-primary text-white"
                        : "mr-auto border border-slate-200 bg-white text-slate-800"
                    }`}
                  >
                    <p className={`font-bold ${mine ? "text-teal-50" : "text-slate-900"}`}>
                      {m.senderName}
                    </p>
                    <p className="mt-1 leading-relaxed">{m.body}</p>
                    <p className={`mt-1 text-[10px] ${mine ? "text-teal-100" : "text-slate-400"}`}>
                      {new Date(m.createdAt).toLocaleString("en-ZA")}
                    </p>
                  </div>
                );
              })
            )}
          </div>

          <form
            onSubmit={(e) => {
              e.preventDefault();
              if (!msgBody.trim()) return;
              const text = msgBody.trim();
              setMsgBody("");
              runAction(() => api.sendBookingMessage(booking.id, text), "Message sent.");
            }}
            className="mt-4 flex gap-2"
          >
            <input
              type="text"
              value={msgBody}
              onChange={(e) => setMsgBody(e.target.value)}
              placeholder="Write a message about check-in, keys, or stay logistics..."
              className="flex-1 rounded-xl border border-slate-200 px-3 py-2 text-sm focus:border-primary focus:outline-none"
            />
            <button
              type="submit"
              className="inline-flex items-center gap-1.5 rounded-xl bg-primary px-4 py-2 text-xs font-bold text-white hover:bg-primary-dark"
            >
              <Send className="h-3.5 w-3.5" /> Send
            </button>
          </form>
        </div>
      )}

      {/* TAB 3: STAY EXTENSIONS */}
      {tab === "EXTENSIONS" && (
        <div className="mt-5 space-y-5">
          {isTenant &&
            (booking.status === "CONFIRMED" || booking.status === "CHECKED_IN") && (
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  runAction(
                    () => api.requestExtension(booking.id, extDate),
                    "Stay extension requested! Landlord has been notified."
                  );
                }}
                className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
              >
                <h2 className="text-base font-bold text-slate-900">Request Stay Extension</h2>
                <p className="mt-1 text-xs text-slate-500">
                  Extend your current check-out ({booking.checkOutDate}). Approved extensions
                  automatically issue an addendum agreement.
                </p>
                <div className="mt-4 flex flex-col gap-3 sm:flex-row sm:items-end">
                  <div>
                    <label className="block text-xs font-semibold text-slate-700">
                      New Check-Out Date
                    </label>
                    <input
                      type="date"
                      required
                      min={addDaysIso(booking.checkOutDate, 1)}
                      value={extDate}
                      onChange={(e) => setExtDate(e.target.value)}
                      className="mt-1 rounded-xl border border-slate-200 px-3 py-2 text-sm"
                    />
                  </div>
                  <button
                    type="submit"
                    className="rounded-xl bg-primary px-5 py-2.5 text-xs font-bold text-white hover:bg-primary-dark"
                  >
                    Submit Extension Request
                  </button>
                </div>
              </form>
            )}

          <div className="space-y-3">
            {extensions.length === 0 ? (
              <p className="rounded-2xl border border-dashed border-slate-300 p-6 text-sm text-slate-500">
                No stay extension requests for this booking yet.
              </p>
            ) : (
              extensions.map((ext) => (
                <div
                  key={ext.id}
                  className="flex flex-col justify-between gap-3 rounded-2xl border border-slate-200 bg-white p-5 sm:flex-row sm:items-center"
                >
                  <div>
                    <p className="text-sm font-bold text-slate-900">
                      Extend to {ext.requestedNewCheckout} (+{ext.extraDays} days)
                    </p>
                    <p className="mt-1 text-xs text-slate-600">
                      Added Accommodation: {formatZar(ext.addedAccommodationCents, true)} + Platform
                      Fee: {formatZar(ext.addedPlatformFeeCents, true)}
                    </p>
                    <span className="mt-1 inline-block rounded-full bg-slate-100 px-2.5 py-0.5 text-[11px] font-bold text-slate-700">
                      {ext.status}
                    </span>
                  </div>
                  {isLandlord && ext.status === "PENDING" && (
                    <div className="flex gap-2">
                      <button
                        onClick={() =>
                          runAction(
                            () => api.decideExtension(ext.id, "APPROVE", "Approved by landlord."),
                            "Extension approved and addendum agreement issued!"
                          )
                        }
                        className="rounded-xl bg-primary px-3.5 py-2 text-xs font-bold text-white hover:bg-primary-dark"
                      >
                        Approve Extension
                      </button>
                      <button
                        onClick={() =>
                          runAction(
                            () => api.decideExtension(ext.id, "DECLINE", "Dates unavailable."),
                            "Extension declined."
                          )
                        }
                        className="rounded-xl border border-red-200 px-3.5 py-2 text-xs font-semibold text-red-700 hover:bg-red-50"
                      >
                        Decline
                      </button>
                    </div>
                  )}
                </div>
              ))
            )}
          </div>
        </div>
      )}

      {/* TAB 4: CONDITION REPORTS & MAINTENANCE */}
      {tab === "OPS" && (
        <div className="mt-5 grid grid-cols-1 gap-6 lg:grid-cols-2">
          {/* Condition Reports */}
          <div className="space-y-4">
            <form
              onSubmit={(e) => {
                e.preventDefault();
                runAction(
                  () =>
                    api.createConditionReport({
                      bookingId: booking.id,
                      reportType,
                      rooms: [{ room: "Main Living & Bedroom", condition: roomCondition, notes: roomNotes }],
                    }),
                  `${reportType} condition report recorded.`
                );
              }}
              className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
            >
              <div className="flex items-center gap-2">
                <ClipboardCheck className="h-4 w-4 text-primary" />
                <h2 className="text-base font-bold text-slate-900">
                  Check-In / Check-Out Condition Report
                </h2>
              </div>
              <div className="mt-3 grid grid-cols-2 gap-3">
                <select
                  value={reportType}
                  onChange={(e) => setReportType(e.target.value as "CHECK_IN" | "CHECK_OUT")}
                  className="rounded-xl border border-slate-200 px-3 py-2 text-xs"
                >
                  <option value="CHECK_IN">Check-In Report</option>
                  <option value="CHECK_OUT">Check-Out Report</option>
                </select>
                <select
                  value={roomCondition}
                  onChange={(e) => setRoomCondition(e.target.value)}
                  className="rounded-xl border border-slate-200 px-3 py-2 text-xs"
                >
                  <option value="EXCELLENT">Condition: Excellent</option>
                  <option value="GOOD">Condition: Good</option>
                  <option value="FAIR">Condition: Fair (Minor Wear)</option>
                </select>
              </div>
              <textarea
                rows={2}
                value={roomNotes}
                onChange={(e) => setRoomNotes(e.target.value)}
                className="mt-3 w-full rounded-xl border border-slate-200 px-3 py-2 text-xs"
              />
              <button
                type="submit"
                className="mt-3 rounded-xl bg-secondary px-4 py-2 text-xs font-bold text-white"
              >
                Log Condition Report
              </button>
            </form>

            {reports.map((r) => (
              <div key={r.id} className="rounded-2xl border border-slate-200 bg-white p-4 text-xs">
                <div className="flex items-center justify-between">
                  <span className="font-bold text-slate-900">{r.reportType.replaceAll("_", " ")}</span>
                  <span className="text-slate-400">{new Date(r.createdAt).toLocaleString("en-ZA")}</span>
                </div>
                <p className="mt-2 font-mono text-[11px] text-slate-600">{r.roomsJson}</p>
                <div className="mt-2 flex flex-wrap items-center justify-between gap-2">
                  <span className="text-slate-500">
                    Tenant Ack: {r.tenantAcknowledgedAt ? "Yes" : "Pending"} • Landlord Ack:{" "}
                    {r.landlordAcknowledgedAt ? "Yes" : "Pending"}
                  </span>
                  {((isTenant && !r.tenantAcknowledgedAt) ||
                    (isLandlord && !r.landlordAcknowledgedAt)) && (
                    <button
                      onClick={() =>
                        runAction(
                          () => api.acknowledgeConditionReport(r.id),
                          "Condition report acknowledged."
                        )
                      }
                      className="rounded-lg bg-primary px-3 py-1 font-bold text-white"
                    >
                      Acknowledge
                    </button>
                  )}
                </div>
              </div>
            ))}
          </div>

          {/* Maintenance Requests */}
          <div className="space-y-4">
            <form
              onSubmit={(e) => {
                e.preventDefault();
                if (!maintDesc.trim()) return;
                const desc = maintDesc.trim();
                setMaintDesc("");
                runAction(
                  () =>
                    api.createMaintenance({
                      propertyId: booking.propertyId,
                      bookingId: booking.id,
                      category: maintCategory,
                      urgency: maintUrgency,
                      description: desc,
                    }),
                  "Maintenance ticket logged."
                );
              }}
              className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
            >
              <div className="flex items-center gap-2">
                <Wrench className="h-4 w-4 text-primary" />
                <h2 className="text-base font-bold text-slate-900">Report Maintenance Issue</h2>
              </div>
              <div className="mt-3 grid grid-cols-2 gap-3">
                <select
                  value={maintCategory}
                  onChange={(e) => setMaintCategory(e.target.value)}
                  className="rounded-xl border border-slate-200 px-3 py-2 text-xs"
                >
                  <option value="ELECTRICAL_INVERTER">Electrical / Inverter</option>
                  <option value="INTERNET_FIBRE">Fibre / Wi-Fi</option>
                  <option value="PLUMBING">Plumbing</option>
                  <option value="SECURITY_ACCESS">Locks / Access</option>
                  <option value="APPLIANCE">Appliance</option>
                </select>
                <select
                  value={maintUrgency}
                  onChange={(e) => setMaintUrgency(e.target.value)}
                  className="rounded-xl border border-slate-200 px-3 py-2 text-xs"
                >
                  <option value="LOW">Low</option>
                  <option value="MEDIUM">Medium</option>
                  <option value="HIGH">High</option>
                </select>
              </div>
              <textarea
                required
                rows={2}
                value={maintDesc}
                onChange={(e) => setMaintDesc(e.target.value)}
                placeholder="Describe the maintenance issue and convenient access times..."
                className="mt-3 w-full rounded-xl border border-slate-200 px-3 py-2 text-xs"
              />
              <button
                type="submit"
                className="mt-3 rounded-xl bg-primary px-4 py-2 text-xs font-bold text-white"
              >
                Submit Maintenance Ticket
              </button>
            </form>

            {maintenance.map((m) => (
              <div key={m.id} className="rounded-2xl border border-slate-200 bg-white p-4 text-xs">
                <div className="flex items-center justify-between">
                  <span className="font-bold text-slate-900">
                    {m.category.replaceAll("_", " ")} ({m.urgency})
                  </span>
                  <span className="rounded-full bg-amber-50 px-2.5 py-0.5 font-bold text-amber-800">
                    {m.status}
                  </span>
                </div>
                <p className="mt-1.5 text-slate-600">{m.description}</p>
                {m.resolutionNote && (
                  <p className="mt-1.5 rounded bg-slate-50 p-2 text-slate-700">
                    Resolution: {m.resolutionNote}
                  </p>
                )}
                {isLandlord && m.status !== "RESOLVED" && m.status !== "CLOSED" && (
                  <button
                    onClick={() =>
                      runAction(
                        () =>
                          api.updateMaintenance(m.id, {
                            status: "RESOLVED",
                            resolutionNote: "Resolved and verified by landlord.",
                          }),
                        "Maintenance ticket marked resolved."
                      )
                    }
                    className="mt-2 rounded-lg bg-emerald-600 px-3 py-1 font-bold text-white"
                  >
                    Mark Resolved
                  </button>
                )}
                {m.requesterId === user.id && m.status === "RESOLVED" && (
                  <div className="mt-2 flex gap-2">
                    <button
                      onClick={() =>
                        runAction(
                          () =>
                            api.updateMaintenance(m.id, {
                              status: "CLOSED",
                              resolutionNote: "Requester confirmed resolution.",
                            }),
                          "Resolution confirmed and ticket closed."
                        )
                      }
                      className="rounded-lg bg-emerald-600 px-3 py-1 font-bold text-white"
                    >
                      Confirm Resolution
                    </button>
                    <button
                      onClick={() =>
                        runAction(
                          () =>
                            api.updateMaintenance(m.id, {
                              status: "REOPENED",
                              resolutionNote: "Issue recurred — reopened by requester.",
                            }),
                          "Maintenance ticket reopened."
                        )
                      }
                      className="rounded-lg border border-amber-300 bg-amber-50 px-3 py-1 font-bold text-amber-800"
                    >
                      Reopen
                    </button>
                  </div>
                )}
              </div>
            ))}
          </div>
        </div>
      )}

      {/* TAB 5: TWO-WAY VERIFIED REVIEWS */}
      {tab === "REVIEWS" && (
        <div className="mt-5 space-y-5">
          {booking.status !== "COMPLETED" ? (
            <div className="rounded-2xl border border-amber-200 bg-amber-50 p-5 text-sm text-amber-900">
              Two-way reviews unlock strictly after a booking reaches <strong>COMPLETED</strong>{" "}
              status (genuine completed stays only).
            </div>
          ) : (
            <form
              onSubmit={(e) => {
                e.preventDefault();
                if (!reviewComment.trim()) return;
                const comment = reviewComment.trim();
                setReviewComment("");
                runAction(
                  () =>
                    api.submitReview({
                      bookingId: booking.id,
                      overallRating: rating,
                      ratingsBreakdown: { cleanliness: rating, safety: rating, communication: rating },
                      comment,
                    }),
                  "Verified stay review published!"
                );
              }}
              className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
            >
              <h2 className="text-base font-bold text-slate-900">
                Leave a Verified {isTenant ? "Property" : "Tenant"} Review
              </h2>
              <div className="mt-3 flex items-center gap-2">
                <label className="text-xs font-semibold text-slate-700">Overall Rating:</label>
                <select
                  value={rating}
                  onChange={(e) => setRating(Number(e.target.value))}
                  className="rounded-xl border border-slate-200 px-3 py-1.5 text-xs font-bold"
                >
                  {[5, 4, 3, 2, 1].map((n) => (
                    <option key={n} value={n}>
                      {n} Star{n > 1 ? "s" : ""}
                    </option>
                  ))}
                </select>
              </div>
              <textarea
                required
                rows={3}
                value={reviewComment}
                onChange={(e) => setReviewComment(e.target.value)}
                placeholder="Share an honest summary of your verified 14+ day stay..."
                className="mt-3 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
              />
              <button
                type="submit"
                className="mt-3 rounded-xl bg-primary px-5 py-2 text-xs font-bold text-white hover:bg-primary-dark"
              >
                Publish Verified Review
              </button>
            </form>
          )}

          <div className="space-y-3">
            {reviews.map((r) => (
              <div key={r.id} className="rounded-2xl border border-slate-200 bg-white p-5">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-bold text-secondary">
                    {r.reviewDirection.replaceAll("_", " ")} • {"★".repeat(r.overallRating)} (
                    {r.overallRating}/5)
                  </span>
                  <div className="flex items-center gap-2">
                    <span className="text-[11px] text-slate-400">
                      {new Date(r.createdAt).toLocaleDateString("en-ZA")}
                    </span>
                    <button
                      onClick={() =>
                        runAction(
                          () => api.flagReview(r.id, "Reported for moderation review"),
                          "Review flagged for RoamHome moderation."
                        )
                      }
                      className="text-[11px] font-semibold text-red-600 hover:underline"
                    >
                      Flag
                    </button>
                  </div>
                </div>
                <p className="mt-2 text-sm text-slate-700">{r.comment}</p>
                {r.publicResponse ? (
                  <p className="mt-3 rounded-xl bg-slate-50 p-3 text-xs text-slate-600">
                    <strong>Public response:</strong> {r.publicResponse}
                  </p>
                ) : (
                  r.revieweeId === user.id && (
                    <div className="mt-3 flex gap-2">
                      <input
                        type="text"
                        value={replyText[r.id] ?? ""}
                        onChange={(e) =>
                          setReplyText((prev) => ({ ...prev, [r.id]: e.target.value }))
                        }
                        placeholder="Write a public response..."
                        className="flex-1 rounded-xl border border-slate-200 px-3 py-1.5 text-xs"
                      />
                      <button
                        onClick={() => {
                          const text = replyText[r.id]?.trim();
                          if (!text) return;
                          runAction(
                            () => api.respondToReview(r.id, text),
                            "Public response posted."
                          );
                        }}
                        className="rounded-xl bg-secondary px-3 py-1.5 text-xs font-bold text-white"
                      >
                        Post Response
                      </button>
                    </div>
                  )
                )}
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}
