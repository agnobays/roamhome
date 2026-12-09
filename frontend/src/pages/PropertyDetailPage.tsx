import { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import {
  AlertCircle,
  ArrowLeft,
  Bath,
  BedDouble,
  CalendarDays,
  CheckCircle2,
  MapPin,
  Users,
} from "lucide-react";
import { api, PriceBreakdown, PropertySummary } from "../lib/api";
import { useAuth } from "../lib/auth";
import { addDaysIso, diffDays, formatZar, todayPlusDays } from "../lib/format";
import { VerificationBadges } from "../components/VerificationBadges";

export function PropertyDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { user } = useAuth();

  const [property, setProperty] = useState<PropertySummary | null>(null);
  const [checkIn, setCheckIn] = useState(todayPlusDays(7));
  const [checkOut, setCheckOut] = useState(todayPlusDays(21)); // Default exact 14 days
  const [guests, setGuests] = useState(1);
  const [note, setNote] = useState("");
  const [quote, setQuote] = useState<PriceBreakdown | null>(null);
  const [quoteError, setQuoteError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [bookingSuccess, setBookingSuccess] = useState<string | null>(null);

  useEffect(() => {
    if (!id) return;
    api.getProperty(id).then(setProperty).catch(() => setProperty(null));
  }, [id]);

  useEffect(() => {
    if (!id || !checkIn || !checkOut) return;
    setQuoteError(null);
    api
      .quotePrice(id, checkIn, checkOut)
      .then(setQuote)
      .catch((err) => {
        setQuote(null);
        setQuoteError(err.message);
      });
  }, [id, checkIn, checkOut]);

  const handleCheckInChange = (nextCheckIn: string) => {
    setCheckIn(nextCheckIn);
    if (diffDays(nextCheckIn, checkOut) < 14) {
      setCheckOut(addDaysIso(nextCheckIn, 14));
    }
  };

  const handleBookingSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!user) {
      navigate(`/auth?redirect=/home/${id}`);
      return;
    }
    if (!id) return;
    setSubmitting(true);
    setQuoteError(null);
    setBookingSuccess(null);
    try {
      const created = await api.createBooking({
        propertyId: id,
        checkInDate: checkIn,
        checkOutDate: checkOut,
        guestsCount: guests,
        tenantNote: note || undefined,
      });
      setBookingSuccess(
        `Booking request submitted (${created.stayDays} days, status: ${created.status}). View status in your Trust Passport & Stays view.`
      );
    } catch (err: unknown) {
      setQuoteError(err instanceof Error ? err.message : "Unable to submit booking request.");
    } finally {
      setSubmitting(false);
    }
  };

  if (!property) {
    return (
      <div className="mx-auto max-w-5xl px-4 py-12 text-center text-sm text-slate-600">
        Loading property details...
      </div>
    );
  }

  const stayDays = diffDays(checkIn, checkOut);

  return (
    <div className="mx-auto max-w-7xl px-4 pb-28 pt-6 sm:px-6 lg:px-8 lg:pb-16">
      <Link
        to="/explore"
        className="inline-flex items-center gap-1.5 text-sm font-medium text-slate-600 hover:text-primary-dark"
      >
        <ArrowLeft className="h-4 w-4" /> Back to Explore
      </Link>

      {/* Title & Location */}
      <div className="mt-4">
        <div className="flex flex-wrap items-center gap-2 text-xs font-medium text-slate-500">
          <span className="inline-flex items-center gap-1">
            <MapPin className="h-4 w-4 text-primary" />
            {property.suburb}, {property.city}
          </span>
          <span>•</span>
          <span>{property.propertyType}</span>
          <span>•</span>
          <span className="font-semibold text-secondary">Min {property.minStayDays} days</span>
        </div>
        <h1 className="mt-1 text-2xl font-extrabold text-slate-900 sm:text-3xl">
          {property.title}
        </h1>
        <div className="mt-3">
          <VerificationBadges badges={property.badges} />
        </div>
      </div>

      {/* Responsive Photo Grid */}
      <div className="mt-6 grid grid-cols-1 gap-3 overflow-hidden rounded-2xl sm:grid-cols-2">
        <img
          src={property.photos[0]}
          alt={property.title}
          className="aspect-[16/10] w-full rounded-2xl object-cover"
        />
        <img
          src={property.photos[1] || property.photos[0]}
          alt={`${property.title} interior`}
          className="hidden aspect-[16/10] w-full rounded-2xl object-cover sm:block"
        />
      </div>

      {/* Main 2-Column Layout (Stacks cleanly on mobile) */}
      <div className="mt-8 grid grid-cols-1 gap-8 lg:grid-cols-12">
        {/* Left Details */}
        <div className="space-y-6 lg:col-span-7">
          <div className="flex flex-wrap gap-4 rounded-2xl border border-slate-200 bg-slate-50 p-4 text-sm font-medium text-slate-700">
            <span className="inline-flex items-center gap-1.5">
              <BedDouble className="h-4 w-4 text-primary" /> {property.bedrooms} Bedroom(s)
            </span>
            <span className="inline-flex items-center gap-1.5">
              <Bath className="h-4 w-4 text-primary" /> {property.bathrooms} Bathroom(s)
            </span>
            <span className="inline-flex items-center gap-1.5">
              <Users className="h-4 w-4 text-primary" /> Max {property.maxOccupancy} Guest(s)
            </span>
            <span className="inline-flex items-center gap-1.5">
              <CalendarDays className="h-4 w-4 text-primary" /> Min {property.minStayDays} days
            </span>
          </div>

          <div>
            <h2 className="text-lg font-bold text-slate-900">About this home</h2>
            <p className="mt-2 leading-relaxed text-slate-600">{property.description}</p>
          </div>

          <div>
            <h2 className="text-lg font-bold text-slate-900">Amenities</h2>
            <div className="mt-3 flex flex-wrap gap-2">
              {property.amenities.map((amenity) => (
                <span
                  key={amenity}
                  className="rounded-xl border border-slate-200 bg-white px-3 py-1.5 text-xs font-medium text-slate-700"
                >
                  {amenity}
                </span>
              ))}
            </div>
          </div>

          {property.houseRules && (
            <div className="rounded-2xl border border-slate-200 bg-slate-50 p-5">
              <h2 className="text-base font-bold text-slate-900">House Rules &amp; Stay Terms</h2>
              <p className="mt-1.5 text-sm text-slate-600">{property.houseRules}</p>
            </div>
          )}
        </div>

        {/* Right Booking & Live Hybrid Pricing Card */}
        <div id="booking-card" className="lg:col-span-5">
          <form
            onSubmit={handleBookingSubmit}
            className="sticky top-20 rounded-2xl border border-slate-200 bg-white p-5 shadow-medium sm:p-6"
          >
            <div className="flex items-baseline justify-between">
              <div>
                <span className="text-2xl font-extrabold text-slate-900">
                  {formatZar(property.rate14DayCents)}
                </span>
                <span className="text-sm text-slate-500"> / 14 days</span>
              </div>
              <span className="rounded-full bg-teal-50 px-2.5 py-1 text-xs font-semibold text-teal-800">
                {property.pricingMode.replaceAll("_", " ")}
              </span>
            </div>

            <div className="mt-5 grid grid-cols-1 gap-3 sm:grid-cols-2">
              <div>
                <label className="block text-xs font-semibold text-slate-700">Check-in</label>
                <input
                  type="date"
                  value={checkIn}
                  min={todayPlusDays(1)}
                  onChange={(e) => handleCheckInChange(e.target.value)}
                  className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm focus:border-primary focus:outline-none"
                />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700">
                  Check-out (min 14 days)
                </label>
                <input
                  type="date"
                  value={checkOut}
                  min={addDaysIso(checkIn, 14)}
                  onChange={(e) => setCheckOut(e.target.value)}
                  className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm focus:border-primary focus:outline-none"
                />
              </div>
            </div>

            <div className="mt-3">
              <label className="block text-xs font-semibold text-slate-700">Guests</label>
              <select
                value={guests}
                onChange={(e) => setGuests(Number(e.target.value))}
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm focus:border-primary focus:outline-none"
              >
                {Array.from({ length: property.maxOccupancy }, (_, i) => i + 1).map((n) => (
                  <option key={n} value={n}>
                    {n} {n === 1 ? "Guest" : "Guests"}
                  </option>
                ))}
              </select>
            </div>

            <div className="mt-3">
              <label className="block text-xs font-semibold text-slate-700">
                Note to landlord (optional)
              </label>
              <textarea
                rows={2}
                value={note}
                onChange={(e) => setNote(e.target.value)}
                placeholder="Share your stay purpose or arrival timing..."
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm focus:border-primary focus:outline-none"
              />
            </div>

            {quoteError && (
              <div className="mt-4 flex items-start gap-2 rounded-xl border border-red-200 bg-red-50 p-3 text-xs text-red-700">
                <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
                <span>{quoteError}</span>
              </div>
            )}

            {bookingSuccess && (
              <div className="mt-4 flex items-start gap-2 rounded-xl border border-emerald-200 bg-emerald-50 p-3 text-xs text-emerald-800">
                <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0" />
                <span>{bookingSuccess}</span>
              </div>
            )}

            {quote && (
              <div className="mt-5 space-y-2.5 rounded-xl bg-slate-50 p-4 text-sm">
                <div className="flex items-center justify-between text-slate-700">
                  <span>
                    Accommodation ({quote.stayDays} days)
                    <span className="block text-[11px] text-slate-500">
                      {quote.calculationSummary}
                    </span>
                  </span>
                  <span className="font-semibold">{formatZar(quote.accommodationAmountCents, true)}</span>
                </div>
                <div className="flex items-center justify-between text-slate-700">
                  <span>Platform fee ({(quote.platformFeeBps / 100).toFixed(1)}%)</span>
                  <span>{formatZar(quote.platformFeeCents, true)}</span>
                </div>
                <div className="flex items-center justify-between text-slate-700">
                  <span>Cleaning fee</span>
                  <span>{formatZar(quote.cleaningFeeCents, true)}</span>
                </div>
                <div className="flex items-center justify-between border-t border-slate-200 pt-2.5 text-base font-extrabold text-slate-900">
                  <span>Total accommodation due</span>
                  <span>{formatZar(quote.totalDueCents, true)}</span>
                </div>
                <p className="text-[11px] leading-relaxed text-slate-500">
                  {quote.membershipSeparationNotice}
                </p>
              </div>
            )}

            <button
              type="submit"
              disabled={submitting || stayDays < 14 || !quote}
              className="mt-5 w-full rounded-xl bg-primary py-3 text-sm font-bold text-white shadow-soft transition hover:bg-primary-dark disabled:cursor-not-allowed disabled:opacity-50"
            >
              {submitting
                ? "Submitting request..."
                : user
                ? `Request ${stayDays}-Day Stay`
                : "Sign in to Request Booking"}
            </button>
          </form>
        </div>
      </div>

      {/* Sticky Mobile Bottom CTA Bar */}
      <div className="fixed inset-x-0 bottom-0 z-30 flex items-center justify-between border-t border-slate-200 bg-white/95 px-4 py-3 shadow-lg backdrop-blur lg:hidden">
        <div>
          <p className="text-base font-extrabold text-slate-900">
            {quote ? formatZar(quote.totalDueCents) : formatZar(property.rate14DayCents)}
          </p>
          <p className="text-xs text-slate-500">
            {stayDays >= 14 ? `${stayDays} consecutive days total` : "Min 14 days"}
          </p>
        </div>
        <a
          href="#booking-card"
          className="rounded-xl bg-primary px-5 py-2.5 text-sm font-bold text-white shadow-soft"
        >
          Book Stay
        </a>
      </div>
    </div>
  );
}
