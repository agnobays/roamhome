import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import {
  Building2,
  CheckCircle2,
  KeyRound,
  Lock,
  Mail,
  Phone,
  ShieldCheck,
  Upload,
} from "lucide-react";
import { api, VerificationOverview } from "../lib/api";
import { useAuth } from "../lib/auth";

export function VerificationCenterPage() {
  const { user } = useAuth();
  const [overview, setOverview] = useState<VerificationOverview | null>(null);
  const [statusMsg, setStatusMsg] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  // Contact OTP state
  const [otpChannel, setOtpChannel] = useState<"EMAIL" | "MOBILE">("MOBILE");
  const [otpDestination, setOtpDestination] = useState("");
  const [otpCode, setOtpCode] = useState("");
  const [devOtpHint, setDevOtpHint] = useState<string | null>(null);

  // Identity KYC state
  const [docType, setDocType] = useState("SA_SMART_ID");
  const [liveness, setLiveness] = useState(true);
  const [kycFile, setKycFile] = useState<File | null>(null);
  const [kycNote, setKycNote] = useState("");

  // Landlord Authority state
  const [entityType, setEntityType] = useState("INDIVIDUAL");
  const [legalName, setLegalName] = useState("");
  const [regNumber, setRegNumber] = useState("");
  const [authorityDocType, setAuthorityDocType] = useState("TITLE_DEED");
  const [authorityFile, setAuthorityFile] = useState<File | null>(null);
  const [authorityNote, setAuthorityNote] = useState("");

  // MFA state
  const [mfaSetup, setMfaSetup] = useState<{ secret: string; otpAuthUri: string } | null>(null);
  const [mfaCode, setMfaCode] = useState("");

  const isLandlord = user?.roles.includes("LANDLORD") || user?.roles.includes("ADMIN");

  const load = () => {
    if (!user) return;
    api.getMyVerification().then(setOverview).catch(() => setOverview(null));
  };

  useEffect(() => {
    load();
    if (user?.phoneNumber) setOtpDestination(user.phoneNumber);
  }, [user]);

  const handleSendOtp = async () => {
    setErrorMsg(null);
    setStatusMsg(null);
    try {
      const res = await api.sendContactOtp(otpChannel, otpDestination || undefined);
      setDevOtpHint(res.devOtpPreview ?? null);
      setStatusMsg(`Verification code sent via ${res.channel} to ${res.destination}.`);
    } catch (err: unknown) {
      setErrorMsg(err instanceof Error ? err.message : "Failed to send OTP.");
    }
  };

  const handleVerifyOtp = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    setStatusMsg(null);
    try {
      await api.verifyContactOtp(otpChannel, otpCode);
      setStatusMsg(`${otpChannel} verified successfully!`);
      setOtpCode("");
      setDevOtpHint(null);
      load();
    } catch (err: unknown) {
      setErrorMsg(err instanceof Error ? err.message : "Invalid code.");
    }
  };

  const handleSubmitKyc = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    setStatusMsg(null);
    try {
      const docIds: string[] = [];
      if (kycFile) {
        const uploaded = await api.uploadEvidence("IDENTITY_KYC", kycFile);
        docIds.push(uploaded.id);
      }
      const created = await api.submitKyc({
        documentType: docType,
        selfieLivenessCompleted: liveness,
        evidenceDocumentIds: docIds,
        note: kycNote || undefined,
      });
      setStatusMsg(
        `Identity verification submitted (${created.providerReference}). Status: ${created.status}.`
      );
      setKycFile(null);
      setKycNote("");
      load();
    } catch (err: unknown) {
      setErrorMsg(err instanceof Error ? err.message : "KYC submission failed.");
    }
  };

  const handleSubmitLandlordAuthority = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    setStatusMsg(null);
    try {
      const docIds: string[] = [];
      if (authorityFile) {
        const uploaded = await api.uploadEvidence("LANDLORD_AUTHORITY", authorityFile);
        docIds.push(uploaded.id);
      }
      const created = await api.submitLandlordAuthority({
        entityType,
        legalEntityName: legalName || undefined,
        registrationNumber: regNumber || undefined,
        authorityDocumentType: authorityDocType,
        evidenceDocumentIds: docIds,
        note: authorityNote || undefined,
      });
      setStatusMsg(`Landlord authority submitted (${created.providerReference}). Queued for review.`);
      setAuthorityFile(null);
      setAuthorityNote("");
      load();
    } catch (err: unknown) {
      setErrorMsg(err instanceof Error ? err.message : "Landlord authority submission failed.");
    }
  };

  const handleEnrollMfa = async () => {
    setErrorMsg(null);
    try {
      const res = await api.enrollMfa();
      setMfaSetup({ secret: res.secret, otpAuthUri: res.otpAuthUri });
    } catch (err: unknown) {
      setErrorMsg(err instanceof Error ? err.message : "Failed to initialize MFA.");
    }
  };

  const handleConfirmMfa = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    try {
      await api.confirmMfa(mfaCode);
      setStatusMsg("Two-factor authentication (TOTP) enabled on your account.");
      setMfaSetup(null);
      setMfaCode("");
      load();
    } catch (err: unknown) {
      setErrorMsg(err instanceof Error ? err.message : "Invalid 6-digit TOTP code.");
    }
  };

  if (!user) {
    return (
      <div className="mx-auto max-w-3xl px-4 py-16 text-center">
        <ShieldCheck className="mx-auto h-12 w-12 text-primary" />
        <h1 className="mt-4 text-2xl font-bold text-slate-900">Member Verification Centre</h1>
        <p className="mt-2 text-sm text-slate-600">
          Sign in to verify your contact details, identity, landlord authority, and MFA security.
        </p>
        <Link
          to="/auth"
          className="mt-6 inline-block rounded-xl bg-primary px-6 py-3 text-sm font-semibold text-white"
        >
          Sign in
        </Link>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-6xl px-4 py-8 sm:px-6 lg:px-8">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 sm:text-3xl">Verification &amp; Security</h1>
          <p className="mt-1 text-sm text-slate-600">
            Simple, fair onboarding — no universal 3-month payslip or bank statement requirements.
          </p>
        </div>
        <span className="inline-flex w-fit items-center gap-1.5 rounded-full bg-teal-50 px-3 py-1.5 text-xs font-semibold text-teal-800">
          <Lock className="h-3.5 w-3.5" /> Raw IDs Never Shared With Landlords
        </span>
      </div>

      {/* Status Checklist */}
      {overview && (
        <div className="mt-6 grid grid-cols-2 gap-3 sm:grid-cols-4">
          {[
            { label: "Email", done: overview.emailVerified },
            { label: "Mobile", done: overview.phoneVerified },
            { label: "Identity KYC", done: overview.identityVerified },
            { label: "2FA / MFA", done: overview.mfaEnabled },
          ].map((item) => (
            <div
              key={item.label}
              className={`rounded-2xl border p-4 ${
                item.done
                  ? "border-emerald-200 bg-emerald-50/70"
                  : "border-slate-200 bg-white"
              }`}
            >
              <p className="text-xs font-medium text-slate-500">{item.label}</p>
              <p
                className={`mt-1 flex items-center gap-1.5 text-sm font-bold ${
                  item.done ? "text-emerald-800" : "text-slate-700"
                }`}
              >
                <CheckCircle2 className={`h-4 w-4 ${item.done ? "text-emerald-600" : "text-slate-300"}`} />
                {item.done ? "Verified" : "Pending"}
              </p>
            </div>
          ))}
        </div>
      )}

      {statusMsg && (
        <div className="mt-5 rounded-xl border border-emerald-200 bg-emerald-50 p-3.5 text-sm text-emerald-900">
          {statusMsg}
        </div>
      )}
      {errorMsg && (
        <div className="mt-5 rounded-xl border border-red-200 bg-red-50 p-3.5 text-sm text-red-800">
          {errorMsg}
        </div>
      )}

      <div className="mt-8 grid grid-cols-1 gap-6 lg:grid-cols-2">
        {/* Step 1: Contact OTP Verification */}
        <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
          <h2 className="flex items-center gap-2 text-lg font-bold text-slate-900">
            {otpChannel === "EMAIL" ? (
              <Mail className="h-5 w-5 text-primary" />
            ) : (
              <Phone className="h-5 w-5 text-primary" />
            )}
            1. Contact Verification (OTP)
          </h2>

          <div className="mt-4 flex gap-2">
            {(["MOBILE", "EMAIL"] as const).map((ch) => (
              <button
                key={ch}
                type="button"
                onClick={() => {
                  setOtpChannel(ch);
                  setOtpDestination(ch === "EMAIL" ? user.email : user.phoneNumber ?? "");
                }}
                className={`flex-1 rounded-xl border py-2 text-xs font-bold ${
                  otpChannel === ch
                    ? "border-primary bg-primary/10 text-primary-dark"
                    : "border-slate-200 text-slate-600"
                }`}
              >
                {ch === "MOBILE" ? "SA Mobile OTP" : "Email OTP"}
              </button>
            ))}
          </div>

          <div className="mt-3 flex flex-col gap-2 sm:flex-row">
            <input
              type="text"
              value={otpDestination}
              onChange={(e) => setOtpDestination(e.target.value)}
              placeholder={otpChannel === "EMAIL" ? "you@example.co.za" : "+27 82 555 0101"}
              className="flex-1 rounded-xl border border-slate-200 px-3 py-2 text-sm"
            />
            <button
              type="button"
              onClick={handleSendOtp}
              className="rounded-xl bg-secondary px-4 py-2 text-xs font-bold text-white hover:bg-slate-800"
            >
              Send 6-Digit Code
            </button>
          </div>

          {devOtpHint && (
            <p className="mt-2 rounded-lg bg-amber-50 px-3 py-2 text-xs font-medium text-amber-900">
              Local Dev OTP Preview: <strong className="font-mono">{devOtpHint}</strong>
            </p>
          )}

          <form onSubmit={handleVerifyOtp} className="mt-3 flex flex-col gap-2 sm:flex-row">
            <input
              type="text"
              maxLength={6}
              value={otpCode}
              onChange={(e) => setOtpCode(e.target.value)}
              placeholder="Enter 6-digit OTP"
              className="flex-1 rounded-xl border border-slate-200 px-3 py-2 text-sm font-mono"
            />
            <button
              type="submit"
              className="rounded-xl bg-primary px-4 py-2 text-xs font-bold text-white hover:bg-primary-dark"
            >
              Verify Code
            </button>
          </form>
        </section>

        {/* Step 2: Identity KYC Submission */}
        <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
          <h2 className="flex items-center gap-2 text-lg font-bold text-slate-900">
            <ShieldCheck className="h-5 w-5 text-primary" /> 2. Identity Verification (KYC)
          </h2>
          <p className="mt-1 text-xs text-slate-500">
            Stored in our encrypted private vault for authorised Verification Reviewers only.
          </p>

          <form onSubmit={handleSubmitKyc} className="mt-4 space-y-3">
            <div>
              <label className="block text-xs font-semibold text-slate-700">Document Type</label>
              <select
                value={docType}
                onChange={(e) => setDocType(e.target.value)}
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
              >
                <option value="SA_SMART_ID">South African Smart ID Card</option>
                <option value="SA_ID_BOOK">South African Green ID Book</option>
                <option value="PASSPORT">Passport</option>
              </select>
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700">
                Upload Document (PDF / JPG / PNG, max 10MB)
              </label>
              <label className="mt-1 flex cursor-pointer items-center justify-center gap-2 rounded-xl border border-dashed border-slate-300 bg-slate-50 px-3 py-3 text-xs font-medium text-slate-700 hover:bg-slate-100">
                <Upload className="h-4 w-4 text-primary" />
                <span className="truncate">
                  {kycFile ? kycFile.name : "Choose private ID scan to upload"}
                </span>
                <input
                  type="file"
                  accept=".pdf,image/jpeg,image/png,image/webp"
                  onChange={(e) => setKycFile(e.target.files?.[0] ?? null)}
                  className="hidden"
                />
              </label>
            </div>

            <label className="flex items-center gap-2 text-xs text-slate-700">
              <input
                type="checkbox"
                checked={liveness}
                onChange={(e) => setLiveness(e.target.checked)}
                className="h-4 w-4 rounded border-slate-300"
              />
              Selfie / liveness check completed (via KYC provider)
            </label>

            <input
              type="text"
              value={kycNote}
              onChange={(e) => setKycNote(e.target.value)}
              placeholder="Optional note for reviewer (e.g. student / first-time renter)"
              className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
            />

            <button
              type="submit"
              className="w-full rounded-xl bg-primary py-2.5 text-sm font-bold text-white hover:bg-primary-dark"
            >
              Submit Identity Verification
            </button>
          </form>
        </section>

        {/* Step 3: Landlord Authority-to-Let (Landlords & Admins) */}
        {isLandlord && (
          <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
            <h2 className="flex items-center gap-2 text-lg font-bold text-slate-900">
              <Building2 className="h-5 w-5 text-primary" /> 3. Landlord Authority-to-Let
            </h2>
            <p className="mt-1 text-xs text-slate-500">
              Prove ownership or legitimate authority to list/manage properties before publishing.
            </p>

            <form onSubmit={handleSubmitLandlordAuthority} className="mt-4 space-y-3">
              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                <div>
                  <label className="block text-xs font-semibold text-slate-700">Entity Type</label>
                  <select
                    value={entityType}
                    onChange={(e) => setEntityType(e.target.value)}
                    className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
                  >
                    <option value="INDIVIDUAL">Individual Landlord</option>
                    <option value="COMPANY">Company / Trust</option>
                    <option value="PROPERTY_MANAGER">Authorised Property Manager</option>
                  </select>
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700">
                    Authority Proof Type
                  </label>
                  <select
                    value={authorityDocType}
                    onChange={(e) => setAuthorityDocType(e.target.value)}
                    className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
                  >
                    <option value="TITLE_DEED">Title Deed / Municipal Rates</option>
                    <option value="MANAGEMENT_MANDATE">Signed Management Mandate</option>
                    <option value="OWNER_CONFIRMATION">Owner Confirmation Letter</option>
                  </select>
                </div>
              </div>

              {entityType !== "INDIVIDUAL" && (
                <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                  <input
                    type="text"
                    value={legalName}
                    onChange={(e) => setLegalName(e.target.value)}
                    placeholder="Company / Agency Legal Name"
                    className="rounded-xl border border-slate-200 px-3 py-2 text-sm"
                  />
                  <input
                    type="text"
                    value={regNumber}
                    onChange={(e) => setRegNumber(e.target.value)}
                    placeholder="CIPC Registration Number"
                    className="rounded-xl border border-slate-200 px-3 py-2 text-sm"
                  />
                </div>
              )}

              <label className="flex cursor-pointer items-center justify-center gap-2 rounded-xl border border-dashed border-slate-300 bg-slate-50 px-3 py-3 text-xs font-medium text-slate-700 hover:bg-slate-100">
                <Upload className="h-4 w-4 text-primary" />
                <span className="truncate">
                  {authorityFile ? authorityFile.name : "Upload ownership deed / signed mandate"}
                </span>
                <input
                  type="file"
                  accept=".pdf,image/jpeg,image/png,image/webp"
                  onChange={(e) => setAuthorityFile(e.target.files?.[0] ?? null)}
                  className="hidden"
                />
              </label>

              <input
                type="text"
                value={authorityNote}
                onChange={(e) => setAuthorityNote(e.target.value)}
                placeholder="Notes on property ownership / mandate scope"
                className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
              />

              <button
                type="submit"
                className="w-full rounded-xl bg-secondary py-2.5 text-sm font-bold text-white hover:bg-slate-800"
              >
                Submit Landlord Authority Proof
              </button>
            </form>
          </section>
        )}

        {/* Step 4: Two-Factor Authentication (TOTP MFA) */}
        <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
          <h2 className="flex items-center gap-2 text-lg font-bold text-slate-900">
            <KeyRound className="h-5 w-5 text-primary" /> Authenticator MFA (TOTP)
          </h2>
          <p className="mt-1 text-xs text-slate-500">
            Required for privileged staff roles and recommended for landlords protecting payout settings.
          </p>

          {!mfaSetup ? (
            <button
              type="button"
              onClick={handleEnrollMfa}
              className="mt-4 rounded-xl border border-slate-300 px-4 py-2.5 text-sm font-semibold text-slate-800 hover:bg-slate-50"
            >
              {overview?.mfaEnabled ? "Rotate Authenticator Secret" : "Set Up Authenticator App"}
            </button>
          ) : (
            <form onSubmit={handleConfirmMfa} className="mt-4 space-y-3">
              <div className="rounded-xl bg-slate-50 p-3 text-xs">
                <p className="font-semibold text-slate-700">Manual Base32 Secret:</p>
                <p className="mt-1 break-all font-mono text-sm font-bold text-slate-900">
                  {mfaSetup.secret}
                </p>
              </div>
              <div className="flex flex-col gap-2 sm:flex-row">
                <input
                  type="text"
                  maxLength={6}
                  required
                  value={mfaCode}
                  onChange={(e) => setMfaCode(e.target.value)}
                  placeholder="6-digit authenticator code"
                  className="flex-1 rounded-xl border border-slate-200 px-3 py-2 text-sm font-mono"
                />
                <button
                  type="submit"
                  className="rounded-xl bg-primary px-4 py-2 text-xs font-bold text-white hover:bg-primary-dark"
                >
                  Confirm MFA
                </button>
              </div>
            </form>
          )}
        </section>
      </div>

      {/* Member's Submitted Cases */}
      {overview && overview.cases.length > 0 && (
        <section className="mt-10">
          <h2 className="text-lg font-bold text-slate-900">Your Verification Submissions</h2>
          <div className="mt-3 grid grid-cols-1 gap-4 md:grid-cols-2">
            {overview.cases.map((c) => (
              <div key={c.id} className="rounded-2xl border border-slate-200 bg-white p-4">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="text-sm font-bold text-slate-900">
                    {c.caseType.replaceAll("_", " ")}
                  </span>
                  <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-xs font-bold text-slate-800">
                    {c.status}
                  </span>
                </div>
                <p className="mt-1 text-xs text-slate-500">
                  Document: {c.documentType} • Ref: {c.providerReference}
                </p>
                {c.reviewerNote && (
                  <p className="mt-2 rounded-lg bg-slate-50 p-2 text-xs text-slate-700">
                    Reviewer note: {c.reviewerNote}
                  </p>
                )}
              </div>
            ))}
          </div>
        </section>
      )}
    </div>
  );
}
