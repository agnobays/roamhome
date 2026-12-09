import { useEffect, useState } from "react";
import { AlertTriangle, CheckCircle2, PhoneCall, ShieldAlert } from "lucide-react";
import { api, EmergencyContactsResponse, SafetyCase } from "../lib/api";
import { useAuth } from "../lib/auth";
import { Link } from "react-router-dom";

const CATEGORIES = [
  "SUSPICIOUS_LISTING",
  "UNSAFE_ACCOMMODATION",
  "PAYMENT_DISPUTE",
  "PROPERTY_DISPUTE",
  "HARASSMENT_OR_MISCONDUCT",
  "OTHER",
];

export function SafetyCentrePage() {
  const { user } = useAuth();
  const [emergency, setEmergency] = useState<EmergencyContactsResponse | null>(null);
  const [cases, setCases] = useState<SafetyCase[]>([]);
  const [category, setCategory] = useState(CATEGORIES[0]);
  const [severity, setSeverity] = useState("MEDIUM");
  const [contactMethod, setContactMethod] = useState("EMAIL");
  const [description, setDescription] = useState("");
  const [evidenceFile, setEvidenceFile] = useState<File | null>(null);
  const [submittedRef, setSubmittedRef] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    api.getEmergencyContacts().then(setEmergency).catch(() => setEmergency(null));
  }, []);

  useEffect(() => {
    if (user) {
      api.mySafetyCases().then(setCases).catch(() => setCases([]));
    }
  }, [user]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmittedRef(null);
    try {
      const evidenceDocumentIds: string[] = [];
      if (evidenceFile) {
        const uploaded = await api.uploadEvidence("SAFETY_EVIDENCE", evidenceFile);
        evidenceDocumentIds.push(uploaded.id);
      }
      const created = await api.reportSafetyCase({
        category,
        severity,
        description,
        preferredContactMethod: contactMethod,
        evidenceDocumentIds,
      });
      setSubmittedRef(created.caseReference);
      setDescription("");
      setEvidenceFile(null);
      setCases((prev) => [created, ...prev]);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : "Failed to submit case.");
    }
  };

  const handleAppeal = async (caseId: string) => {
    setError(null);
    try {
      const updated = await api.appealSafetyCase(
        caseId,
        "Requesting senior Support Ops review of resolution."
      );
      setCases((prev) => prev.map((c) => (c.id === caseId ? updated : c)));
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : "Failed to submit appeal.");
    }
  };

  return (
    <div className="mx-auto max-w-5xl px-4 py-8 sm:px-6 lg:px-8">
      <div className="flex items-center gap-3">
        <ShieldAlert className="h-8 w-8 text-primary" />
        <div>
          <h1 className="text-2xl font-bold text-slate-900 sm:text-3xl">
            Safety Centre &amp; Dispute Support
          </h1>
          <p className="text-sm text-slate-600">
            Report safety concerns, suspicious listings, or stay disputes with auditable tracking.
          </p>
        </div>
      </div>

      {/* Mandatory South Africa Emergency Services Disclaimer (PRD Section 11) */}
      <div className="mt-6 rounded-2xl border border-red-200 bg-red-50 p-5">
        <div className="flex items-start gap-3">
          <AlertTriangle className="mt-0.5 h-6 w-6 shrink-0 text-red-600" />
          <div className="flex-1">
            <h2 className="text-base font-bold text-red-900">
              RoamHome Support is NOT an Emergency Response Service
            </h2>
            <p className="mt-1 text-sm text-red-800">
              {emergency?.disclaimer ||
                "If you are in immediate physical danger, contact South African emergency services right away."}
            </p>
            <div className="mt-4 grid grid-cols-1 gap-2.5 sm:grid-cols-2 lg:grid-cols-4">
              {(
                emergency?.contacts || [
                  { service: "Police (SAPS)", number: "10111" },
                  { service: "Ambulance & Fire", number: "10177" },
                  { service: "Mobile Emergency", number: "112" },
                  { service: "GBV Command Centre", number: "0800 428 428" },
                ]
              ).map((c) => (
                <a
                  key={c.number}
                  href={`tel:${c.number.replace(/\s+/g, "")}`}
                  className="flex items-center justify-between rounded-xl border border-red-200 bg-white px-3.5 py-2.5 text-sm font-semibold text-red-900 hover:bg-red-100/50"
                >
                  <span className="truncate pr-2 text-xs">{c.service}</span>
                  <span className="inline-flex shrink-0 items-center gap-1 text-red-700">
                    <PhoneCall className="h-3.5 w-3.5" /> {c.number}
                  </span>
                </a>
              ))}
            </div>
          </div>
        </div>
      </div>

      {/* Report Form */}
      <div className="mt-8 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
        <h2 className="text-lg font-bold text-slate-900">Open a Safety or Dispute Case</h2>
        {!user ? (
          <div className="mt-4 rounded-xl bg-slate-50 p-4 text-sm text-slate-700">
            Please{" "}
            <Link to="/auth" className="font-semibold text-primary-dark underline">
              sign in
            </Link>{" "}
            to submit a tracked Safety Centre case with a unique reference number.
          </div>
        ) : (
          <form onSubmit={handleSubmit} className="mt-4 space-y-4">
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
              <div>
                <label className="block text-xs font-semibold text-slate-700">Category</label>
                <select
                  value={category}
                  onChange={(e) => setCategory(e.target.value)}
                  className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
                >
                  {CATEGORIES.map((c) => (
                    <option key={c} value={c}>
                      {c.replaceAll("_", " ")}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700">Severity</label>
                <select
                  value={severity}
                  onChange={(e) => setSeverity(e.target.value)}
                  className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
                >
                  <option value="LOW">Low</option>
                  <option value="MEDIUM">Medium</option>
                  <option value="HIGH">High</option>
                  <option value="CRITICAL">Critical</option>
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700">
                  Preferred Contact
                </label>
                <select
                  value={contactMethod}
                  onChange={(e) => setContactMethod(e.target.value)}
                  className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
                >
                  <option value="EMAIL">Email</option>
                  <option value="PHONE">Phone Call</option>
                  <option value="WHATSAPP">WhatsApp</option>
                </select>
              </div>
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700">Description</label>
              <textarea
                required
                rows={4}
                value={description}
                onChange={(e) => setDescription(e.target.value)}
                placeholder="Describe what happened, including relevant dates or listing references..."
                className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700">
                Supporting Evidence (optional photo/PDF, stored in private vault)
              </label>
              <input
                type="file"
                onChange={(e) => setEvidenceFile(e.target.files?.[0] ?? null)}
                className="mt-1 block w-full text-xs text-slate-600 file:mr-3 file:rounded-lg file:border-0 file:bg-slate-100 file:px-3 file:py-1.5 file:text-xs file:font-semibold"
              />
            </div>

            {error && <p className="text-xs font-medium text-red-600">{error}</p>}
            {submittedRef && (
              <div className="flex items-center gap-2 rounded-xl border border-emerald-200 bg-emerald-50 p-3 text-sm text-emerald-800">
                <CheckCircle2 className="h-4 w-4 shrink-0" />
                Case logged with reference <strong>{submittedRef}</strong>.
              </div>
            )}

            <button
              type="submit"
              className="w-full rounded-xl bg-secondary px-5 py-2.5 text-sm font-semibold text-white hover:bg-slate-800 sm:w-auto"
            >
              Submit Safety Case
            </button>
          </form>
        )}
      </div>

      {/* Existing Cases */}
      {user && cases.length > 0 && (
        <div className="mt-8">
          <h2 className="text-lg font-bold text-slate-900">Your Reported Cases</h2>
          <div className="mt-3 space-y-3">
            {cases.map((c) => (
              <div
                key={c.id}
                className="flex flex-col justify-between gap-2 rounded-xl border border-slate-200 bg-white p-4 sm:flex-row sm:items-center"
              >
                <div>
                  <p className="text-sm font-bold text-slate-900">
                    {c.caseReference} • {c.category.replaceAll("_", " ")}
                  </p>
                  <p className="mt-0.5 text-xs text-slate-600">{c.description}</p>
                  {c.resolutionNotes && (
                    <p className="mt-1.5 rounded-lg bg-slate-50 px-2.5 py-1.5 text-xs text-slate-700">
                      <strong>Support Ops update:</strong> {c.resolutionNotes}
                    </p>
                  )}
                </div>
                <div className="flex flex-col items-end gap-2">
                  <span className="w-fit rounded-full bg-amber-50 px-3 py-1 text-xs font-semibold text-amber-800">
                    {c.status} ({c.severity})
                  </span>
                  {(c.status === "RESOLVED" || c.status === "CLOSED") && (
                    <button
                      type="button"
                      onClick={() => handleAppeal(c.id)}
                      className="rounded-lg border border-slate-300 px-2.5 py-1 text-[11px] font-semibold text-slate-700 hover:bg-slate-50"
                    >
                      Appeal Resolution
                    </button>
                  )}
                </div>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}
