import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import {
  Building2,
  CalendarCheck2,
  CalendarOff,
  Check,
  Clock,
  CreditCard,
  ExternalLink,
  Plus,
  Trash2,
  TrendingUp,
  Wrench,
  X,
} from "lucide-react";
import {
  api,
  AvailabilityBlock,
  BookingRecord,
  LandlordEarningsSummary,
  MaintenanceRequestRecord,
  MembershipPlan,
  PropertySummary,
  SubscriptionRecord,
  TrustPassport,
} from "../lib/api";
import { useAuth } from "../lib/auth";
import { addDaysIso, formatZar } from "../lib/format";
import { VerificationBadges } from "../components/VerificationBadges";

export function LandlordDashboardPage() {
  const { user } = useAuth();
  const [properties, setProperties] = useState<PropertySummary[]>([]);
  const [bookings, setBookings] = useState<BookingRecord[]>([]);
  const [earnings, setEarnings] = useState<LandlordEarningsSummary | null>(null);
  const [maintenance, setMaintenance] = useState<MaintenanceRequestRecord[]>([]);
  const [plans, setPlans] = useState<MembershipPlan[]>([]);
  const [subscriptions, setSubscriptions] = useState<SubscriptionRecord[]>([]);
  const [blocksByProperty, setBlocksByProperty] = useState<Record<string, AvailabilityBlock[]>>({});
  const [inspectedPassport, setInspectedPassport] = useState<TrustPassport | null>(null);
  const [feedback, setFeedback] = useState<string | null>(null);

  // Create Listing Form
  const [showCreateForm, setShowCreateForm] = useState(false);
  const [newTitle, setNewTitle] = useState("");
  const [newCity, setNewCity] = useState("Cape Town");
  const [newSuburb, setNewSuburb] = useState("Green Point");
  const [newAddress, setNewAddress] = useState("");
  const [newDesc, setNewDesc] = useState("");
  const [newRate14Zar, setNewRate14Zar] = useState("6800");
  const [newExtraZar, setNewExtraZar] = useState("450");

  // Availability Block Form
  const [blockPropertyId, setBlockPropertyId] = useState("");
  const [blockStart, setBlockStart] = useState("2027-08-01");
  const [blockEnd, setBlockEnd] = useState("2027-08-10");
  const [blockReason, setBlockReason] = useState("Owner maintenance");

  const isLandlord = user?.roles.includes("LANDLORD") || user?.roles.includes("ADMIN");

  const load = async () => {
    if (!isLandlord) return;
    const props = await api.myProperties().catch(() => []);
    setProperties(props);
    if (props.length > 0 && !blockPropertyId) {
      setBlockPropertyId(props[0].id);
    }
    api.landlordBookings().then(setBookings).catch(() => setBookings([]));
    api.landlordEarnings().then(setEarnings).catch(() => setEarnings(null));
    api.myMaintenance().then(setMaintenance).catch(() => setMaintenance([]));
    api.getMembershipPlans("LANDLORD").then((r) => setPlans(r.plans)).catch(() => setPlans([]));
    api.mySubscriptions().then(setSubscriptions).catch(() => setSubscriptions([]));

    const blockEntries = await Promise.all(
      props.map(async (p) => [p.id, await api.listAvailabilityBlocks(p.id).catch(() => [])] as const)
    );
    setBlocksByProperty(Object.fromEntries(blockEntries));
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

  const handleProposeDates = async (b: BookingRecord) => {
    setFeedback(null);
    const nextIn = addDaysIso(b.checkInDate, 7);
    const nextOut = addDaysIso(nextIn, Math.max(14, b.stayDays));
    try {
      await api.decideBooking(
        b.id,
        "PROPOSE_ALTERNATIVE_DATES",
        "Proposing alternative 14+ day window.",
        nextIn,
        nextOut
      );
      setFeedback(`Proposed alternative dates (${nextIn} → ${nextOut}) sent to tenant.`);
      load();
    } catch (err: unknown) {
      setFeedback(err instanceof Error ? err.message : "Failed to propose alternative dates.");
    }
  };

  const handleViewTenantPassport = async (tenantId: string) => {
    setFeedback(null);
    try {
      const tp = await api.viewTenantPassport(tenantId);
      setInspectedPassport(tp);
    } catch (err: unknown) {
      setFeedback(err instanceof Error ? err.message : "Could not load tenant Trust Passport.");
    }
  };

  const handleListingStatus = async (propertyId: string, status: "ACTIVE" | "PAUSED" | "ARCHIVED") => {
    setFeedback(null);
    try {
      await api.updatePropertyStatus(propertyId, status, `Updated by landlord to ${status}`);
      setFeedback(`Property status updated to ${status}.`);
      load();
    } catch (err: unknown) {
      setFeedback(err instanceof Error ? err.message : "Could not update property status.");
    }
  };

  const handleCreateProperty = async (e: React.FormEvent) => {
    e.preventDefault();
    setFeedback(null);
    try {
      const rate14Cents = Math.max(10000, Math.round(Number(newRate14Zar) * 100));
      const extraCents = Math.max(1000, Math.round(Number(newExtraZar) * 100));
      const created = await api.createProperty({
        title: newTitle.trim(),
        propertyType: "Apartment",
        city: newCity,
        suburb: newSuburb.trim(),
        fullAddress: newAddress.trim(),
        description: newDesc.trim(),
        bedrooms: 1,
        bathrooms: 1,
        maxOccupancy: 2,
        furnished: true,
        amenities: ["Uncapped Fibre Wi-Fi", "Inverter Backup Power", "Dedicated Workspace"],
        houseRules: "No smoking indoors. Minimum stay 14 consecutive calendar days.",
        photos: [
          "https://images.unsplash.com/photo-1502672260266-1c1ef2d93688?auto=format&fit=crop&w=1200&q=80",
        ],
        pricingMode: "HYBRID_14_DAY_BASE",
        rate14DayCents: rate14Cents,
        extraDayRateCents: extraCents,
        monthlyTargetCents: rate14Cents * 2,
        cleaningFeeCents: 40000,
        maxStayDays: 180,
      });
      setFeedback(
        `Listing "${created.title}" submitted (${created.listingStatus}) for Level 1 digital verification.`
      );
      setNewTitle("");
      setNewAddress("");
      setNewDesc("");
      setShowCreateForm(false);
      load();
    } catch (err: unknown) {
      setFeedback(err instanceof Error ? err.message : "Could not create listing.");
    }
  };

  const handleAddBlock = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!blockPropertyId) return;
    setFeedback(null);
    try {
      await api.createAvailabilityBlock(blockPropertyId, {
        startDate: blockStart,
        endDate: blockEnd,
        reason: blockReason,
      });
      setFeedback(`Availability block added (${blockStart} to ${blockEnd}).`);
      load();
    } catch (err: unknown) {
      setFeedback(err instanceof Error ? err.message : "Failed to add availability block.");
    }
  };

  const handleDeleteBlock = async (propertyId: string, blockId: string) => {
    setFeedback(null);
    try {
      await api.deleteAvailabilityBlock(propertyId, blockId);
      setFeedback("Availability block removed.");
      load();
    } catch (err: unknown) {
      setFeedback(err instanceof Error ? err.message : "Failed to delete block.");
    }
  };

  const handleResolveMaintenance = async (id: string) => {
    setFeedback(null);
    try {
      await api.updateMaintenance(id, {
        status: "RESOLVED",
        resolutionNote: "Completed by landlord contractor.",
      });
      setFeedback("Maintenance ticket marked RESOLVED.");
      load();
    } catch (err: unknown) {
      setFeedback(err instanceof Error ? err.message : "Could not update maintenance.");
    }
  };

  const handleSubscribe = async (planCode: string) => {
    setFeedback(null);
    try {
      await api.subscribeToPlan(planCode);
      setFeedback(`Landlord plan ${planCode} activated.`);
      load();
    } catch (err: unknown) {
      setFeedback(err instanceof Error ? err.message : "Failed to switch plan.");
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
  const confirmed = bookings.filter(
    (b) => b.status === "CONFIRMED" || b.status === "CHECKED_IN" || b.status === "COMPLETED"
  );
  const bookingValue =
    earnings?.netPayableCents ?? confirmed.reduce((acc, b) => acc + b.accommodationAmountCents, 0);
  const activeSub = subscriptions.find((s) => s.status === "ACTIVE" && s.audience === "LANDLORD");

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 sm:text-3xl">Landlord Dashboard</h1>
          <p className="mt-1 text-sm text-slate-600">
            Manage verified properties, availability blocks, 14+ day booking applications, and SA
            PSP earnings.
          </p>
        </div>
        <button
          type="button"
          onClick={() => setShowCreateForm((v) => !v)}
          className="inline-flex w-fit items-center gap-1.5 rounded-xl bg-primary px-4 py-2.5 text-xs font-bold text-white shadow-soft hover:bg-primary-dark"
        >
          <Plus className="h-4 w-4" /> {showCreateForm ? "Close Listing Form" : "List New Property"}
        </button>
      </div>

      {/* Responsive KPI Cards */}
      <div className="mt-6 grid grid-cols-2 gap-4 lg:grid-cols-4">
        <div className="rounded-2xl border border-slate-200 bg-white p-4 sm:p-5">
          <p className="flex items-center gap-1.5 text-xs font-medium text-slate-500">
            <Building2 className="h-4 w-4 text-primary" /> Portfolio Listings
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
          <p className="mt-2 text-2xl font-extrabold text-slate-900">
            {earnings?.confirmedBookingsCount ?? confirmed.length}
          </p>
        </div>
        <div className="rounded-2xl border border-slate-200 bg-white p-4 sm:p-5">
          <p className="flex items-center gap-1.5 text-xs font-medium text-slate-500">
            <TrendingUp className="h-4 w-4 text-primary" /> Net Payable (SA PSP)
          </p>
          <p className="mt-2 text-2xl font-extrabold text-slate-900">{formatZar(bookingValue)}</p>
        </div>
      </div>

      {/* Landlord Portfolio Analytics Strip (PRD Section 4) */}
      {earnings && (
        <div className="mt-4 grid grid-cols-2 gap-3 rounded-2xl border border-slate-200 bg-slate-50 p-4 text-xs sm:grid-cols-5">
          <div>
            <p className="text-slate-500">Occupancy Est.</p>
            <p className="mt-0.5 text-base font-extrabold text-slate-900">
              {earnings.occupancyRatePct ?? 0}%
            </p>
          </div>
          <div>
            <p className="text-slate-500">Avg Stay Length</p>
            <p className="mt-0.5 text-base font-extrabold text-slate-900">
              {earnings.averageStayDays ?? 0} days
            </p>
          </div>
          <div>
            <p className="text-slate-500">Booking Conversion</p>
            <p className="mt-0.5 text-base font-extrabold text-slate-900">
              {earnings.bookingConversionPct ?? 0}%
            </p>
          </div>
          <div>
            <p className="text-slate-500">Target Attainment</p>
            <p className="mt-0.5 text-base font-extrabold text-emerald-700">
              {earnings.rentalTargetAttainmentPct ?? 0}%
            </p>
          </div>
          <div>
            <p className="text-slate-500">Maintenance Spend</p>
            <p className="mt-0.5 text-base font-extrabold text-slate-900">
              {formatZar(earnings.maintenanceSpendCents ?? 0)}
            </p>
          </div>
        </div>
      )}

      {/* Inspected Tenant Trust Passport Panel (POPIA-safe — no raw IDs) */}
      {inspectedPassport && (
        <div className="mt-5 rounded-2xl border border-emerald-200 bg-emerald-50/70 p-5 text-xs">
          <div className="flex items-start justify-between gap-2">
            <div>
              <h3 className="text-sm font-bold text-slate-900">
                Permitted Tenant Trust Passport: {inspectedPassport.memberName}
              </h3>
              <p className="mt-1 text-slate-700">{inspectedPassport.rentalBehaviourSummary}</p>
              <p className="mt-1 text-slate-600">
                Identity Verified: <strong>{inspectedPassport.identityVerified ? "Yes" : "Pending"}</strong> •
                Completed Stays: <strong>{inspectedPassport.completedBookingsCount}</strong> •
                Verified Days: <strong>{inspectedPassport.totalVerifiedStayDays}</strong> •
                On-Time Payments: <strong>{inspectedPassport.onTimePaymentsCount}</strong>
              </p>
              <p className="mt-1 text-[11px] text-emerald-900">{inspectedPassport.fairnessNotice}</p>
            </div>
            <button
              onClick={() => setInspectedPassport(null)}
              className="rounded-lg border border-slate-300 bg-white px-2.5 py-1 text-xs font-semibold text-slate-700"
            >
              Close
            </button>
          </div>
        </div>
      )}

      {feedback && (
        <div className="mt-5 rounded-xl border border-teal-200 bg-teal-50 p-3 text-sm text-teal-900">
          {feedback}
        </div>
      )}

      {/* List New Property Form */}
      {showCreateForm && (
        <form
          onSubmit={handleCreateProperty}
          className="mt-6 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm"
        >
          <h2 className="text-lg font-bold text-slate-900">Submit New 14+ Day Property Listing</h2>
          <p className="text-xs text-slate-500">
            New listings start in PENDING_APPROVAL until RoamHome completes Level 1 Digital
            verification.
          </p>
          <div className="mt-4 grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label className="block text-xs font-semibold text-slate-700">Listing Title</label>
              <input
                required
                type="text"
                value={newTitle}
                onChange={(e) => setNewTitle(e.target.value)}
                placeholder="e.g. Green Point Urban Loft"
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
              />
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-semibold text-slate-700">City</label>
                <select
                  value={newCity}
                  onChange={(e) => setNewCity(e.target.value)}
                  className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
                >
                  {["Cape Town", "Johannesburg", "Pretoria", "Durban", "Stellenbosch"].map((c) => (
                    <option key={c} value={c}>
                      {c}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700">Suburb</label>
                <input
                  required
                  type="text"
                  value={newSuburb}
                  onChange={(e) => setNewSuburb(e.target.value)}
                  className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
                />
              </div>
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700">
                Full Street Address (Private until Confirmed)
              </label>
              <input
                required
                type="text"
                value={newAddress}
                onChange={(e) => setNewAddress(e.target.value)}
                placeholder="15 Somerset Road, Green Point, Cape Town, 8005"
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
              />
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-semibold text-slate-700">
                  14-Day Base Rate (ZAR)
                </label>
                <input
                  required
                  type="number"
                  min={500}
                  value={newRate14Zar}
                  onChange={(e) => setNewRate14Zar(e.target.value)}
                  className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700">
                  Extra Day Rate (ZAR)
                </label>
                <input
                  required
                  type="number"
                  min={50}
                  value={newExtraZar}
                  onChange={(e) => setNewExtraZar(e.target.value)}
                  className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
                />
              </div>
            </div>
            <div className="sm:col-span-2">
              <label className="block text-xs font-semibold text-slate-700">Description</label>
              <textarea
                required
                rows={3}
                value={newDesc}
                onChange={(e) => setNewDesc(e.target.value)}
                placeholder="Highlight fibre Wi-Fi, inverter/solar backup, workspace, and neighbourhood..."
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <button
            type="submit"
            className="mt-4 rounded-xl bg-primary px-6 py-2.5 text-xs font-bold text-white hover:bg-primary-dark"
          >
            Submit Listing for Verification
          </button>
        </form>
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

                <div className="mt-4 space-y-2">
                  {b.status === "AWAITING_LANDLORD" && (
                    <div className="flex flex-wrap gap-2">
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
                        onClick={() => handleProposeDates(b)}
                        className="rounded-xl border border-teal-200 bg-teal-50 px-3 py-2 text-xs font-semibold text-teal-800 hover:bg-teal-100"
                      >
                        Propose Alt Dates
                      </button>
                      <button
                        onClick={() => handleDecision(b.id, "DECLINE")}
                        className="inline-flex flex-1 items-center justify-center gap-1 rounded-xl border border-red-200 px-3 py-2 text-xs font-semibold text-red-700 hover:bg-red-50"
                      >
                        <X className="h-4 w-4" /> Decline
                      </button>
                    </div>
                  )}
                  <div className="flex flex-wrap gap-2">
                    <button
                      type="button"
                      onClick={() => handleViewTenantPassport(b.tenantId)}
                      className="flex-1 rounded-xl border border-emerald-200 bg-emerald-50 py-2 text-xs font-bold text-emerald-800 hover:bg-emerald-100"
                    >
                      Inspect Tenant Trust Passport
                    </button>
                    <Link
                      to={`/bookings/${b.id}`}
                      className="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl border border-slate-200 bg-slate-50 py-2 text-xs font-bold text-slate-800 hover:bg-slate-100"
                    >
                      <ExternalLink className="h-3.5 w-3.5 text-primary" /> Stay Workspace
                    </Link>
                  </div>
                </div>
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
              <div className="mt-3 flex flex-wrap gap-1.5 border-t border-slate-100 pt-3">
                {p.listingStatus === "ACTIVE" && (
                  <button
                    type="button"
                    onClick={() => handleListingStatus(p.id, "PAUSED")}
                    className="rounded-lg border border-amber-200 bg-amber-50 px-2.5 py-1 text-[11px] font-semibold text-amber-800"
                  >
                    Pause
                  </button>
                )}
                {p.listingStatus === "PAUSED" && (
                  <button
                    type="button"
                    onClick={() => handleListingStatus(p.id, "ACTIVE")}
                    className="rounded-lg border border-emerald-200 bg-emerald-50 px-2.5 py-1 text-[11px] font-semibold text-emerald-800"
                  >
                    Reactivate
                  </button>
                )}
                {p.listingStatus !== "ARCHIVED" && (
                  <button
                    type="button"
                    onClick={() => handleListingStatus(p.id, "ARCHIVED")}
                    className="rounded-lg border border-slate-200 px-2.5 py-1 text-[11px] font-semibold text-slate-600 hover:bg-slate-50"
                  >
                    Archive
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>
      </section>

      {/* Availability Blocks & Maintenance Queue */}
      <div className="mt-10 grid grid-cols-1 gap-6 lg:grid-cols-2">
        <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <h2 className="flex items-center gap-2 text-base font-bold text-slate-900">
            <CalendarOff className="h-4 w-4 text-primary" /> Availability Calendar Blocks
          </h2>
          {properties.length > 0 && (
            <form onSubmit={handleAddBlock} className="mt-3 space-y-3">
              <select
                value={blockPropertyId}
                onChange={(e) => setBlockPropertyId(e.target.value)}
                className="w-full rounded-xl border border-slate-200 px-3 py-2 text-xs font-medium"
              >
                {properties.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.title}
                  </option>
                ))}
              </select>
              <div className="grid grid-cols-2 gap-2">
                <input
                  type="date"
                  value={blockStart}
                  onChange={(e) => setBlockStart(e.target.value)}
                  className="rounded-xl border border-slate-200 px-3 py-1.5 text-xs"
                />
                <input
                  type="date"
                  value={blockEnd}
                  onChange={(e) => setBlockEnd(e.target.value)}
                  className="rounded-xl border border-slate-200 px-3 py-1.5 text-xs"
                />
              </div>
              <div className="flex gap-2">
                <input
                  type="text"
                  value={blockReason}
                  onChange={(e) => setBlockReason(e.target.value)}
                  placeholder="Block reason"
                  className="flex-1 rounded-xl border border-slate-200 px-3 py-1.5 text-xs"
                />
                <button
                  type="submit"
                  className="rounded-xl bg-secondary px-4 py-1.5 text-xs font-bold text-white"
                >
                  Block Dates
                </button>
              </div>
            </form>
          )}

          <div className="mt-4 space-y-2">
            {(blocksByProperty[blockPropertyId] ?? []).map((bl) => (
              <div
                key={bl.id}
                className="flex items-center justify-between rounded-xl bg-slate-50 px-3 py-2 text-xs"
              >
                <span>
                  <strong>
                    {bl.startDate} → {bl.endDate}
                  </strong>{" "}
                  ({bl.reason || "Blocked"})
                </span>
                <button
                  onClick={() => handleDeleteBlock(bl.propertyId, bl.id)}
                  className="text-red-600 hover:text-red-800"
                  aria-label="Remove block"
                >
                  <Trash2 className="h-3.5 w-3.5" />
                </button>
              </div>
            ))}
          </div>
        </section>

        <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <h2 className="flex items-center gap-2 text-base font-bold text-slate-900">
            <Wrench className="h-4 w-4 text-primary" /> Property Maintenance Queue (
            {maintenance.length})
          </h2>
          {maintenance.length === 0 ? (
            <p className="mt-3 text-xs text-slate-500">
              No maintenance tickets reported across your properties.
            </p>
          ) : (
            <div className="mt-3 space-y-2.5">
              {maintenance.map((m) => (
                <div key={m.id} className="rounded-xl bg-slate-50 p-3 text-xs">
                  <div className="flex items-center justify-between">
                    <span className="font-bold text-slate-900">
                      {m.category.replaceAll("_", " ")} ({m.urgency})
                    </span>
                    <span className="rounded-full bg-amber-100 px-2 py-0.5 font-bold text-amber-800">
                      {m.status}
                    </span>
                  </div>
                  <p className="mt-1 text-slate-600">{m.description}</p>
                  {m.status !== "RESOLVED" && (
                    <button
                      onClick={() => handleResolveMaintenance(m.id)}
                      className="mt-2 rounded-lg bg-emerald-600 px-3 py-1 font-bold text-white"
                    >
                      Mark Resolved
                    </button>
                  )}
                </div>
              ))}
            </div>
          )}
        </section>
      </div>

      {/* Landlord Membership Tier */}
      <section className="mt-8 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <h2 className="flex items-center gap-2 text-base font-bold text-slate-900">
            <CreditCard className="h-4 w-4 text-primary" /> Landlord Membership Plan
          </h2>
          {activeSub && (
            <span className="rounded-full bg-emerald-100 px-3 py-1 text-xs font-bold text-emerald-800">
              Active: {activeSub.planCode}
            </span>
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
                  <p className="mt-1 text-xs text-slate-600">{p.description}</p>
                </div>
                <button
                  disabled={isCurrent}
                  onClick={() => handleSubscribe(p.code)}
                  className="mt-4 w-full rounded-xl bg-secondary py-2 text-xs font-bold text-white hover:bg-slate-800 disabled:bg-emerald-600"
                >
                  {isCurrent ? "Current Plan" : `Select ${p.name}`}
                </button>
              </div>
            );
          })}
        </div>
      </section>
    </div>
  );
}
