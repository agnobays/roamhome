import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import {
  ArrowRight,
  BedDouble,
  Bath,
  CalendarDays,
  Check,
  MapPin,
  Search,
  ShieldCheck,
  Sparkles,
  Users,
} from "lucide-react";
import { api, MembershipPlan, PropertySummary } from "../lib/api";
import { formatZar } from "../lib/format";
import { VerificationBadges } from "../components/VerificationBadges";

const SA_CITIES = ["All Cities", "Cape Town", "Johannesburg", "Pretoria", "Durban"];

export function HomePage() {
  const navigate = useNavigate();
  const [city, setCity] = useState("");
  const [query, setQuery] = useState("");
  const [properties, setProperties] = useState<PropertySummary[]>([]);
  const [plans, setPlans] = useState<MembershipPlan[]>([]);
  const [billingNotice, setBillingNotice] = useState("");
  const [audience, setAudience] = useState<"TENANT" | "LANDLORD">("TENANT");
  const [howTab, setHowTab] = useState<"TENANT" | "LANDLORD">("TENANT");

  useEffect(() => {
    api.listProperties().then(setProperties).catch(() => setProperties([]));
  }, []);

  useEffect(() => {
    api
      .getMembershipPlans(audience)
      .then((res) => {
        setPlans(res.plans);
        setBillingNotice(res.billingSeparationNotice);
      })
      .catch(() => setPlans([]));
  }, [audience]);

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    const qs = new URLSearchParams();
    if (city && city !== "All Cities") qs.set("city", city);
    if (query.trim()) qs.set("query", query.trim());
    navigate(`/explore${qs.toString() ? `?${qs}` : ""}`);
  };

  return (
    <div className="flex flex-col">
      {/* Responsive Hero Section */}
      <section className="relative overflow-hidden bg-gradient-to-br from-secondary via-secondary to-slate-900 text-white">
        <div className="pointer-events-none absolute -right-24 -top-24 h-72 w-72 rounded-full bg-primary/20 blur-3xl sm:h-96 sm:w-96" />
        <div className="pointer-events-none absolute -bottom-24 -left-24 h-72 w-72 rounded-full bg-accent/15 blur-3xl" />

        <div className="relative mx-auto max-w-7xl px-4 py-14 sm:px-6 sm:py-20 lg:px-8 lg:py-24">
          <div className="max-w-3xl">
            <span className="inline-flex items-center gap-2 rounded-full border border-primary/40 bg-primary/15 px-3.5 py-1 text-xs font-semibold text-primary-light sm:text-sm">
              <Sparkles className="h-3.5 w-3.5" />
              South Africa&apos;s Flexible 14+ Day Housing Network
            </span>

            <h1 className="mt-5 text-3xl font-extrabold tracking-tight sm:text-5xl lg:text-6xl">
              Home wherever life takes you —{" "}
              <span className="text-primary-light">without traditional rental red tape.</span>
            </h1>

            <p className="mt-4 max-w-2xl text-base leading-relaxed text-slate-300 sm:text-lg">
              Book verified, furnished homes across Cape Town, Johannesburg, Pretoria, and
              Durban for <strong className="text-white">14 consecutive days or longer</strong>.
              Build a portable, tenant-controlled Trust Passport with every stay.
            </p>
          </div>

          {/* Mobile-first Responsive Search Bar */}
          <form
            onSubmit={handleSearch}
            className="mt-8 grid grid-cols-1 gap-3 rounded-2xl bg-white p-3 text-slate-900 shadow-xl sm:grid-cols-12 sm:p-4"
          >
            <div className="sm:col-span-4">
              <label className="block px-1 text-[11px] font-semibold uppercase tracking-wider text-slate-500">
                City
              </label>
              <select
                value={city}
                onChange={(e) => setCity(e.target.value)}
                className="mt-1 w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2.5 text-sm font-medium text-slate-800 focus:border-primary focus:bg-white focus:outline-none"
              >
                {SA_CITIES.map((c) => (
                  <option key={c} value={c === "All Cities" ? "" : c}>
                    {c}
                  </option>
                ))}
              </select>
            </div>

            <div className="sm:col-span-5">
              <label className="block px-1 text-[11px] font-semibold uppercase tracking-wider text-slate-500">
                Suburb or keyword
              </label>
              <div className="relative mt-1">
                <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
                <input
                  type="text"
                  value={query}
                  onChange={(e) => setQuery(e.target.value)}
                  placeholder="Sea Point, Rosebank, Hatfield, Umhlanga..."
                  className="w-full rounded-xl border border-slate-200 bg-slate-50 py-2.5 pl-9 pr-3 text-sm text-slate-900 placeholder:text-slate-400 focus:border-primary focus:bg-white focus:outline-none"
                />
              </div>
            </div>

            <div className="flex items-end sm:col-span-3">
              <button
                type="submit"
                className="flex w-full items-center justify-center gap-2 rounded-xl bg-primary px-5 py-2.5 text-sm font-semibold text-white shadow-soft transition hover:bg-primary-dark"
              >
                Explore 14+ Day Homes
                <ArrowRight className="h-4 w-4" />
              </button>
            </div>
          </form>

          {/* Core Trust Pillars */}
          <div className="mt-8 grid grid-cols-1 gap-3 text-xs text-slate-300 sm:grid-cols-3 sm:text-sm">
            <div className="flex items-center gap-2 rounded-xl border border-white/10 bg-white/5 px-3.5 py-2.5">
              <CalendarDays className="h-4 w-4 shrink-0 text-primary-light" />
              <span>Minimum 14 consecutive calendar days</span>
            </div>
            <div className="flex items-center gap-2 rounded-xl border border-white/10 bg-white/5 px-3.5 py-2.5">
              <ShieldCheck className="h-4 w-4 shrink-0 text-primary-light" />
              <span>Two-level digital &amp; physical property checks</span>
            </div>
            <div className="flex items-center gap-2 rounded-xl border border-white/10 bg-white/5 px-3.5 py-2.5">
              <Users className="h-4 w-4 shrink-0 text-accent-light" />
              <span>No blanket 3-month payslip gatekeeping</span>
            </div>
          </div>
        </div>
      </section>

      {/* Featured Verified SA Properties */}
      <section className="mx-auto w-full max-w-7xl px-4 py-14 sm:px-6 lg:px-8">
        <div className="flex flex-col items-start justify-between gap-4 sm:flex-row sm:items-end">
          <div>
            <h2 className="text-2xl font-bold tracking-tight text-slate-900 sm:text-3xl">
              Verified Homes Across South Africa
            </h2>
            <p className="mt-1 text-sm text-slate-600 sm:text-base">
              Clear 14-day pricing, transparent fees, and distinct verification badges.
            </p>
          </div>
          <Link
            to="/explore"
            className="inline-flex items-center gap-1.5 text-sm font-semibold text-primary-dark hover:text-primary"
          >
            View all homes <ArrowRight className="h-4 w-4" />
          </Link>
        </div>

        <div className="mt-8 grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-4">
          {properties.map((home) => (
            <Link
              key={home.id}
              to={`/home/${home.id}`}
              className="group flex flex-col overflow-hidden rounded-2xl border border-slate-200 bg-white transition hover:-translate-y-0.5 hover:border-primary/40 hover:shadow-medium"
            >
              <div className="relative aspect-[4/3] overflow-hidden bg-slate-100">
                <img
                  src={
                    home.photos[0] ||
                    "https://images.unsplash.com/photo-1502672260266-1c1ef2d93688?auto=format&fit=crop&w=900&q=80"
                  }
                  alt={home.title}
                  className="h-full w-full object-cover transition duration-300 group-hover:scale-105"
                />
                <span className="absolute left-3 top-3 rounded-full bg-secondary/90 px-2.5 py-1 text-xs font-semibold text-white">
                  Min {home.minStayDays} days
                </span>
              </div>

              <div className="flex flex-1 flex-col p-4">
                <div className="flex items-center gap-1 text-xs font-medium text-slate-500">
                  <MapPin className="h-3.5 w-3.5 text-primary" />
                  <span>
                    {home.suburb}, {home.city}
                  </span>
                </div>
                <h3 className="mt-1 line-clamp-1 text-base font-bold text-slate-900 group-hover:text-primary-dark">
                  {home.title}
                </h3>

                <div className="mt-2 flex items-center gap-3 text-xs text-slate-600">
                  <span className="inline-flex items-center gap-1">
                    <BedDouble className="h-3.5 w-3.5" /> {home.bedrooms} bed
                  </span>
                  <span className="inline-flex items-center gap-1">
                    <Bath className="h-3.5 w-3.5" /> {home.bathrooms} bath
                  </span>
                  <span>Up to {home.maxOccupancy} guests</span>
                </div>

                <div className="mt-3">
                  <VerificationBadges badges={home.badges} compact />
                </div>

                <div className="mt-auto flex items-baseline justify-between border-t border-slate-100 pt-3">
                  <div>
                    <span className="text-lg font-extrabold text-slate-900">
                      {formatZar(home.rate14DayCents)}
                    </span>
                    <span className="text-xs text-slate-500"> / 14 days</span>
                  </div>
                  <span className="text-xs font-semibold text-primary-dark">Details →</span>
                </div>
              </div>
            </Link>
          ))}
        </div>
      </section>

      {/* How RoamHome Works (Tenant & Landlord Toggle) */}
      <section className="border-y border-slate-200 bg-slate-50 py-14">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="flex flex-col items-start justify-between gap-4 sm:flex-row sm:items-center">
            <div>
              <h2 className="text-2xl font-bold text-slate-900 sm:text-3xl">
                Built for Two-Sided Trust
              </h2>
              <p className="mt-1 text-sm text-slate-600">
                Distinct, clear workflows for both tenants and landlords.
              </p>
            </div>
            <div className="inline-flex rounded-xl border border-slate-200 bg-white p-1">
              {(["TENANT", "LANDLORD"] as const).map((tab) => (
                <button
                  key={tab}
                  type="button"
                  onClick={() => setHowTab(tab)}
                  className={`rounded-lg px-4 py-2 text-xs font-semibold transition sm:text-sm ${
                    howTab === tab
                      ? "bg-primary text-white shadow-sm"
                      : "text-slate-600 hover:text-slate-900"
                  }`}
                >
                  {tab === "TENANT" ? "For Tenants" : "For Landlords"}
                </button>
              ))}
            </div>
          </div>

          <div className="mt-8 grid grid-cols-1 gap-5 md:grid-cols-3">
            {(howTab === "TENANT"
              ? [
                  {
                    step: "01",
                    title: "Verify once — no blanket paperwork",
                    desc: "Complete identity verification without universal 3-month payslip or bank statement barriers. New members are never auto-rejected.",
                  },
                  {
                    step: "02",
                    title: "Book 14+ day stays with full price clarity",
                    desc: "See exact calendar-day pricing, platform fees, and cleaning costs upfront before submitting your booking request.",
                  },
                  {
                    step: "03",
                    title: "Build your portable Trust Passport",
                    desc: "Control who sees your verified stay history and reviews, revoke access anytime, and download rental statements.",
                  },
                ]
              : [
                  {
                    step: "01",
                    title: "Verify ownership & set your rental target",
                    desc: "Complete landlord & Level 1 digital listing verification. Configure 14-day base rates, prorated extra days, or monthly targets.",
                  },
                  {
                    step: "02",
                    title: "Review Trust Passports & approve stays",
                    desc: "Attract fewer, longer 14+ day bookings. For illustration, two 14-day bookings of R6,000 can approach a R12,000 target (not a guarantee).",
                  },
                  {
                    step: "03",
                    title: "Managed agreements, inspections & payouts",
                    desc: "Protect your property with digital agreements, check-in/out condition reports, maintenance tracking, and transparent statements.",
                  },
                ]
            ).map((card) => (
              <div
                key={card.step}
                className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm"
              >
                <span className="inline-flex h-9 w-9 items-center justify-center rounded-xl bg-primary/10 text-sm font-extrabold text-primary-dark">
                  {card.step}
                </span>
                <h3 className="mt-4 text-lg font-bold text-slate-900">{card.title}</h3>
                <p className="mt-2 text-sm leading-relaxed text-slate-600">{card.desc}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Membership Plans (Strictly Separate from Accommodation Rent) */}
      <section className="mx-auto w-full max-w-7xl px-4 py-14 sm:px-6 lg:px-8">
        <div className="mx-auto max-w-2xl text-center">
          <h2 className="text-2xl font-bold text-slate-900 sm:text-3xl">
            Simple, Transparent Membership Tiers
          </h2>
          <p className="mt-2 text-sm text-slate-600 sm:text-base">
            {billingNotice ||
              "Membership subscriptions are always billed separately from accommodation rent and booking totals."}
          </p>
          <div className="mt-5 inline-flex rounded-xl border border-slate-200 bg-slate-100 p-1">
            {(["TENANT", "LANDLORD"] as const).map((aud) => (
              <button
                key={aud}
                type="button"
                onClick={() => setAudience(aud)}
                className={`rounded-lg px-4 py-2 text-xs font-semibold transition sm:text-sm ${
                  audience === aud ? "bg-white text-slate-900 shadow-sm" : "text-slate-600"
                }`}
              >
                {aud === "TENANT" ? "Tenant Plans" : "Landlord Plans"}
              </button>
            ))}
          </div>
        </div>

        <div className="mt-10 grid grid-cols-1 gap-6 md:grid-cols-3">
          {plans.map((plan, idx) => {
            const featured = idx === 1;
            return (
              <div
                key={plan.id}
                className={`flex flex-col rounded-2xl border p-6 ${
                  featured
                    ? "border-primary bg-primary/[0.03] shadow-medium ring-1 ring-primary/30"
                    : "border-slate-200 bg-white"
                }`}
              >
                <div className="flex items-center justify-between">
                  <h3 className="text-lg font-bold text-slate-900">{plan.name}</h3>
                  {featured && (
                    <span className="rounded-full bg-primary px-2.5 py-0.5 text-xs font-semibold text-white">
                      Popular
                    </span>
                  )}
                </div>
                <p className="mt-2 text-sm text-slate-600">{plan.description}</p>
                <div className="mt-5 flex items-baseline gap-1">
                  <span className="text-3xl font-extrabold text-slate-900">
                    {plan.monthlyPriceCents === 0 ? "R0" : formatZar(plan.monthlyPriceCents)}
                  </span>
                  <span className="text-sm text-slate-500">/ month</span>
                </div>
                {plan.indicativePricing && (
                  <p className="mt-1 text-[11px] font-medium text-amber-700">
                    Indicative tier pricing — configurable until final approval
                  </p>
                )}

                <ul className="mt-6 flex-1 space-y-2.5 text-sm text-slate-700">
                  {plan.features.map((feat) => (
                    <li key={feat} className="flex items-start gap-2">
                      <Check className="mt-0.5 h-4 w-4 shrink-0 text-primary" />
                      <span>{feat}</span>
                    </li>
                  ))}
                </ul>

                <Link
                  to="/auth?mode=register"
                  className={`mt-6 block w-full rounded-xl py-2.5 text-center text-sm font-semibold transition ${
                    featured
                      ? "bg-primary text-white hover:bg-primary-dark"
                      : "border border-slate-300 text-slate-800 hover:bg-slate-50"
                  }`}
                >
                  Choose {plan.name}
                </Link>
              </div>
            );
          })}
        </div>
      </section>
    </div>
  );
}
