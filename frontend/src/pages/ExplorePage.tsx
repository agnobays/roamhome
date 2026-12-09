import { useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { Bath, BedDouble, MapPin, Search, ShieldCheck, SlidersHorizontal } from "lucide-react";
import { api, PropertySummary } from "../lib/api";
import { formatZar } from "../lib/format";
import { VerificationBadges } from "../components/VerificationBadges";

const CITIES = ["", "Cape Town", "Johannesburg", "Pretoria", "Durban"];

export function ExplorePage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const [city, setCity] = useState(searchParams.get("city") ?? "");
  const [query, setQuery] = useState(searchParams.get("query") ?? "");
  const [safetyOnly, setSafetyOnly] = useState(false);
  const [properties, setProperties] = useState<PropertySummary[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    setLoading(true);
    api
      .listProperties({ city: city || undefined, query: query || undefined, safetyCheckedOnly: safetyOnly })
      .then(setProperties)
      .catch(() => setProperties([]))
      .finally(() => setLoading(false));
  }, [city, query, safetyOnly]);

  const updateCity = (nextCity: string) => {
    setCity(nextCity);
    const next = new URLSearchParams(searchParams);
    if (nextCity) next.set("city", nextCity);
    else next.delete("city");
    setSearchParams(next);
  };

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
      <div className="flex flex-col gap-2 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 sm:text-3xl">
            Explore Verified 14+ Day Homes
          </h1>
          <p className="mt-1 text-sm text-slate-600">
            Every stay requires a minimum of 14 consecutive calendar days. Tap any badge to see
            what was checked.
          </p>
        </div>
        <span className="text-sm font-medium text-slate-500">
          {loading ? "Loading..." : `${properties.length} home(s) found`}
        </span>
      </div>

      {/* Responsive Filter Bar */}
      <div className="mt-6 grid grid-cols-1 gap-3 rounded-2xl border border-slate-200 bg-slate-50 p-4 sm:grid-cols-12">
        <div className="sm:col-span-5">
          <div className="relative">
            <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
            <input
              type="text"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Search suburb, title, or city..."
              className="w-full rounded-xl border border-slate-200 bg-white py-2.5 pl-9 pr-3 text-sm focus:border-primary focus:outline-none"
            />
          </div>
        </div>

        <div className="sm:col-span-3">
          <div className="relative flex items-center">
            <SlidersHorizontal className="pointer-events-none absolute left-3 h-4 w-4 text-slate-400" />
            <select
              value={city}
              onChange={(e) => updateCity(e.target.value)}
              className="w-full rounded-xl border border-slate-200 bg-white py-2.5 pl-9 pr-3 text-sm font-medium focus:border-primary focus:outline-none"
            >
              {CITIES.map((c) => (
                <option key={c || "all"} value={c}>
                  {c || "All SA Cities"}
                </option>
              ))}
            </select>
          </div>
        </div>

        <label className="flex cursor-pointer items-center gap-2 rounded-xl border border-slate-200 bg-white px-3.5 py-2.5 text-sm font-medium text-slate-700 sm:col-span-4">
          <input
            type="checkbox"
            checked={safetyOnly}
            onChange={(e) => setSafetyOnly(e.target.checked)}
            className="h-4 w-4 rounded border-slate-300 text-primary focus:ring-primary"
          />
          <ShieldCheck className="h-4 w-4 text-emerald-600" />
          <span className="truncate">Level 2 Physical Safety Checked only</span>
        </label>
      </div>

      {/* Results Grid */}
      {loading ? (
        <div className="mt-8 grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-3">
          {[1, 2, 3].map((n) => (
            <div key={n} className="h-80 animate-pulse rounded-2xl bg-slate-100" />
          ))}
        </div>
      ) : properties.length === 0 ? (
        <div className="mt-12 rounded-2xl border border-dashed border-slate-300 p-10 text-center">
          <p className="text-base font-semibold text-slate-800">No matching verified homes found.</p>
          <p className="mt-1 text-sm text-slate-500">
            Try clearing your filters or searching Cape Town, Johannesburg, Pretoria, or Durban.
          </p>
        </div>
      ) : (
        <div className="mt-8 grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-3">
          {properties.map((home) => (
            <Link
              key={home.id}
              to={`/home/${home.id}`}
              className="group flex flex-col overflow-hidden rounded-2xl border border-slate-200 bg-white transition hover:-translate-y-0.5 hover:border-primary/40 hover:shadow-medium"
            >
              <div className="relative aspect-[16/10] overflow-hidden bg-slate-100">
                <img
                  src={home.photos[0]}
                  alt={home.title}
                  className="h-full w-full object-cover transition duration-300 group-hover:scale-105"
                />
                <span className="absolute left-3 top-3 rounded-full bg-secondary/90 px-3 py-1 text-xs font-semibold text-white">
                  Min {home.minStayDays} consecutive days
                </span>
              </div>
              <div className="flex flex-1 flex-col p-5">
                <div className="flex items-center gap-1 text-xs font-medium text-slate-500">
                  <MapPin className="h-3.5 w-3.5 text-primary" />
                  <span>
                    {home.suburb}, {home.city} • {home.propertyType}
                  </span>
                </div>
                <h2 className="mt-1 text-lg font-bold text-slate-900 group-hover:text-primary-dark">
                  {home.title}
                </h2>
                <p className="mt-1.5 line-clamp-2 text-sm text-slate-600">{home.description}</p>

                <div className="mt-3 flex flex-wrap gap-3 text-xs text-slate-600">
                  <span className="inline-flex items-center gap-1">
                    <BedDouble className="h-4 w-4" /> {home.bedrooms} bed
                  </span>
                  <span className="inline-flex items-center gap-1">
                    <Bath className="h-4 w-4" /> {home.bathrooms} bath
                  </span>
                  <span>Max {home.maxOccupancy} guests</span>
                </div>

                <div className="mt-4">
                  <VerificationBadges badges={home.badges} />
                </div>

                <div className="mt-auto flex items-baseline justify-between border-t border-slate-100 pt-4">
                  <div>
                    <span className="text-xl font-extrabold text-slate-900">
                      {formatZar(home.rate14DayCents)}
                    </span>
                    <span className="text-xs text-slate-500"> / 14 days</span>
                  </div>
                  <span className="rounded-lg bg-primary/10 px-3 py-1.5 text-xs font-semibold text-primary-dark">
                    Calculate Stay →
                  </span>
                </div>
              </div>
            </Link>
          ))}
        </div>
      )}
    </div>
  );
}
