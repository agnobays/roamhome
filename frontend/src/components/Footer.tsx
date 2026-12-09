import { Link } from "react-router-dom";
import { Home, ShieldCheck } from "lucide-react";

export function Footer() {
  return (
    <footer className="border-t border-slate-200 bg-secondary text-slate-200">
      <div className="mx-auto max-w-7xl px-4 py-12 sm:px-6 lg:px-8">
        <div className="grid grid-cols-1 gap-8 sm:grid-cols-2 lg:grid-cols-4">
          <div className="space-y-3">
            <div className="flex items-center gap-2 text-white">
              <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-primary text-white">
                <Home className="h-4 w-4" />
              </span>
              <span className="text-lg font-bold">RoamHome</span>
            </div>
            <p className="text-sm leading-relaxed text-slate-300">
              South Africa&apos;s membership-based flexible accommodation marketplace. Every
              stay is at least 14 consecutive calendar days, backed by two-sided verification.
            </p>
          </div>

          <div>
            <h3 className="text-sm font-semibold uppercase tracking-wider text-white">Platform</h3>
            <ul className="mt-3 space-y-2 text-sm text-slate-300">
              <li><Link to="/explore" className="hover:text-primary-light">Explore Homes</Link></li>
              <li><Link to="/trust-passport" className="hover:text-primary-light">Trust Passport</Link></li>
              <li><Link to="/landlord" className="hover:text-primary-light">Landlord Portal</Link></li>
              <li><Link to="/safety" className="hover:text-primary-light">Safety Centre</Link></li>
            </ul>
          </div>

          <div>
            <h3 className="text-sm font-semibold uppercase tracking-wider text-white">South Africa</h3>
            <ul className="mt-3 space-y-2 text-sm text-slate-300">
              <li><Link to="/explore?city=Cape+Town" className="hover:text-primary-light">Cape Town</Link></li>
              <li><Link to="/explore?city=Johannesburg" className="hover:text-primary-light">Johannesburg</Link></li>
              <li><Link to="/explore?city=Pretoria" className="hover:text-primary-light">Pretoria</Link></li>
              <li><Link to="/explore?city=Durban" className="hover:text-primary-light">Durban</Link></li>
            </ul>
          </div>

          <div className="space-y-3">
            <h3 className="text-sm font-semibold uppercase tracking-wider text-white">Trust &amp; Transparency</h3>
            <p className="flex items-start gap-2 text-xs leading-relaxed text-slate-300">
              <ShieldCheck className="mt-0.5 h-4 w-4 shrink-0 text-primary-light" />
              RoamHome is a digital marketplace, not a bank, insurer, or deposit-holding trust
              account. Membership fees are always billed separately from accommodation totals.
            </p>
          </div>
        </div>

        <div className="mt-10 flex flex-col items-start justify-between gap-2 border-t border-white/10 pt-6 text-xs text-slate-400 sm:flex-row sm:items-center">
          <p>© {new Date().getFullYear()} RoamHome South Africa. All rights reserved.</p>
          <p>Core Booking Rule: Minimum 14 consecutive calendar days.</p>
        </div>
      </div>
    </footer>
  );
}
