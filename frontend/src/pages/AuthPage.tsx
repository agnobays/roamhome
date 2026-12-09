import { useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { ShieldCheck } from "lucide-react";
import { useAuth } from "../lib/auth";

export function AuthPage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const { login, register } = useAuth();

  const [mode, setMode] = useState<"login" | "register">(
    searchParams.get("mode") === "register" ? "register" : "login"
  );
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [fullName, setFullName] = useState("");
  const [phoneNumber, setPhoneNumber] = useState("");
  const [accountType, setAccountType] = useState<"TENANT" | "LANDLORD">("TENANT");
  const [termsAccepted, setTermsAccepted] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const redirect = searchParams.get("redirect");

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      const profile =
        mode === "login"
          ? await login(email, password)
          : await register({ email, password, fullName, phoneNumber, accountType, termsAccepted });

      if (redirect) {
        navigate(redirect);
      } else if (
        profile.roles.includes("ADMIN") ||
        profile.roles.includes("SUPPORT_OPS")
      ) {
        navigate("/admin");
      } else if (profile.roles.includes("VERIFICATION_REVIEWER")) {
        navigate("/reviewer");
      } else if (profile.roles.includes("LANDLORD")) {
        navigate("/landlord");
      } else {
        navigate("/trust-passport");
      }
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : "Authentication failed.");
    } finally {
      setSubmitting(false);
    }
  };

  const fillDemo = (demoEmail: string) => {
    setMode("login");
    setEmail(demoEmail);
    setPassword("RoamHome2026!");
  };

  return (
    <div className="mx-auto flex max-w-md flex-col justify-center px-4 py-12 sm:px-6">
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-medium sm:p-8">
        <div className="flex items-center gap-2 text-primary-dark">
          <ShieldCheck className="h-5 w-5" />
          <span className="text-xs font-bold uppercase tracking-wider">RoamHome South Africa</span>
        </div>
        <h1 className="mt-2 text-2xl font-extrabold text-slate-900">
          {mode === "login" ? "Sign in to your account" : "Create your RoamHome account"}
        </h1>
        <p className="mt-1 text-sm text-slate-600">
          {mode === "login"
            ? "Access verified 14+ day homes, Trust Passport, or your Landlord Portal."
            : "Simple onboarding — no universal 3-month payslip requirement."}
        </p>

        <div className="mt-5 grid grid-cols-2 rounded-xl bg-slate-100 p-1 text-sm font-semibold">
          <button
            type="button"
            onClick={() => setMode("login")}
            className={`rounded-lg py-2 ${mode === "login" ? "bg-white text-slate-900 shadow-sm" : "text-slate-600"}`}
          >
            Sign in
          </button>
          <button
            type="button"
            onClick={() => setMode("register")}
            className={`rounded-lg py-2 ${mode === "register" ? "bg-white text-slate-900 shadow-sm" : "text-slate-600"}`}
          >
            Register
          </button>
        </div>

        <form onSubmit={handleSubmit} className="mt-5 space-y-4">
          {mode === "register" && (
            <>
              <div>
                <label className="block text-xs font-semibold text-slate-700">Account type</label>
                <div className="mt-1 grid grid-cols-2 gap-2">
                  {(["TENANT", "LANDLORD"] as const).map((t) => (
                    <button
                      key={t}
                      type="button"
                      onClick={() => setAccountType(t)}
                      className={`rounded-xl border py-2 text-xs font-bold ${
                        accountType === t
                          ? "border-primary bg-primary/10 text-primary-dark"
                          : "border-slate-200 text-slate-600"
                      }`}
                    >
                      {t === "TENANT" ? "Tenant / Member" : "Landlord"}
                    </button>
                  ))}
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700">Full Name</label>
                <input
                  required
                  type="text"
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                  placeholder="Lerato Khumalo"
                  className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2.5 text-sm focus:border-primary focus:outline-none"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700">
                  Mobile Number (South Africa)
                </label>
                <input
                  type="tel"
                  value={phoneNumber}
                  onChange={(e) => setPhoneNumber(e.target.value)}
                  placeholder="+27 82 555 0199"
                  className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2.5 text-sm focus:border-primary focus:outline-none"
                />
              </div>
            </>
          )}

          <div>
            <label className="block text-xs font-semibold text-slate-700">Email Address</label>
            <input
              required
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="you@example.co.za"
              className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2.5 text-sm focus:border-primary focus:outline-none"
            />
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-700">Password</label>
            <input
              required
              minLength={8}
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Minimum 8 characters"
              className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2.5 text-sm focus:border-primary focus:outline-none"
            />
          </div>

          {mode === "register" && (
            <label className="flex cursor-pointer items-start gap-2 rounded-xl bg-slate-50 p-3 text-xs text-slate-600">
              <input
                required
                type="checkbox"
                checked={termsAccepted}
                onChange={(e) => setTermsAccepted(e.target.checked)}
                className="mt-0.5 h-4 w-4 rounded border-slate-300 text-primary"
              />
              <span>
                I accept the RoamHome Terms of Service, POPIA Privacy Notice, and Membership Terms
                (all stays minimum 14 consecutive calendar days).
              </span>
            </label>
          )}

          {error && (
            <p className="rounded-xl border border-red-200 bg-red-50 p-3 text-xs font-medium text-red-700">
              {error}
            </p>
          )}

          <button
            type="submit"
            disabled={submitting}
            className="w-full rounded-xl bg-primary py-3 text-sm font-bold text-white shadow-soft hover:bg-primary-dark disabled:opacity-50"
          >
            {submitting ? "Please wait..." : mode === "login" ? "Sign in" : "Create Account"}
          </button>
        </form>

        {/* Quick Local Demo Accounts */}
        <div className="mt-6 border-t border-slate-100 pt-4">
          <p className="text-[11px] font-semibold uppercase tracking-wider text-slate-500">
            Local Dev Quick-Fill Accounts
          </p>
          <div className="mt-2 grid grid-cols-2 gap-2">
            <button
              type="button"
              onClick={() => fillDemo("thabo.tenant@roamhome.app")}
              className="rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
            >
              Demo Tenant
            </button>
            <button
              type="button"
              onClick={() => fillDemo("naledi.landlord@roamhome.app")}
              className="rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
            >
              Demo Landlord
            </button>
            <button
              type="button"
              onClick={() => fillDemo("reviewer@roamhome.app")}
              className="rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
            >
              Demo Reviewer
            </button>
            <button
              type="button"
              onClick={() => fillDemo("ops@roamhome.app")}
              className="rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
            >
              Demo Support Ops
            </button>
            <button
              type="button"
              onClick={() => fillDemo("admin@roamhome.app")}
              className="col-span-2 rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
            >
              Demo Admin
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
