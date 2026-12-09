import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { Check, Eye, FileCheck2, ShieldCheck, X } from "lucide-react";
import { api, AuditEventRecord, PropertySummary, VerificationCaseRecord } from "../lib/api";
import { useAuth } from "../lib/auth";
import { VerificationBadges } from "../components/VerificationBadges";

export function ReviewerPortalPage() {
  const { user } = useAuth();
  const [tab, setTab] = useState<"CASES" | "PROPERTIES" | "AUDIT">("CASES");
  const [cases, setCases] = useState<VerificationCaseRecord[]>([]);
  const [properties, setProperties] = useState<PropertySummary[]>([]);
  const [auditEvents, setAuditEvents] = useState<AuditEventRecord[]>([]);
  const [notes, setNotes] = useState<Record<string, string>>({});
  const [feedback, setFeedback] = useState<string | null>(null);

  const isReviewer =
    user?.roles.includes("VERIFICATION_REVIEWER") || user?.roles.includes("ADMIN");
  const isAdmin = user?.roles.includes("ADMIN");

  const loadAll = () => {
    if (!isReviewer) return;
    api.getReviewQueue().then(setCases).catch(() => setCases([]));
    api.propertiesForReview().then(setProperties).catch(() => setProperties([]));
    if (isAdmin) {
      api.getAuditEvents().then(setAuditEvents).catch(() => setAuditEvents([]));
    }
  };

  useEffect(() => {
    loadAll();
  }, [isReviewer, isAdmin]);

  const handleInspectEvidence = async (docId: string) => {
    try {
      const blobUrl = await api.fetchEvidenceBlobUrl(docId);
      window.open(blobUrl, "_blank", "noopener,noreferrer");
    } catch (err: unknown) {
      setFeedback(err instanceof Error ? err.message : "Could not open document.");
    }
  };

  const handleDecide = async (
    caseId: string,
    decision: "APPROVE" | "REJECT" | "REQUEST_MORE_INFO"
  ) => {
    setFeedback(null);
    const note = notes[caseId]?.trim() || `Reviewed and marked ${decision}.`;
    try {
      await api.decideReviewCase(caseId, decision, note);
      setFeedback(`Case updated (${decision}) and recorded in tamper-evident audit log.`);
      loadAll();
    } catch (err: unknown) {
      setFeedback(err instanceof Error ? err.message : "Failed to submit decision.");
    }
  };

  const handlePropertyVerify = async (propertyId: string, level: 1 | 2) => {
    setFeedback(null);
    try {
      if (level === 1) await api.verifyPropertyLevel1(propertyId);
      else await api.verifyPropertyLevel2(propertyId);
      setFeedback(`Property Level ${level} verification recorded.`);
      loadAll();
    } catch (err: unknown) {
      setFeedback(err instanceof Error ? err.message : "Failed to verify property.");
    }
  };

  if (!user || !isReviewer) {
    return (
      <div className="mx-auto max-w-2xl px-4 py-16 text-center">
        <ShieldCheck className="mx-auto h-12 w-12 text-secondary" />
        <h1 className="mt-4 text-2xl font-bold text-slate-900">Verification Reviewer Portal</h1>
        <p className="mt-2 text-sm text-slate-600">
          Restricted to authorised Verification Reviewers and Administrators (least-privilege RBAC).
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
            Verification Reviewer Back-Office
          </h1>
          <p className="mt-1 text-sm text-slate-600">
            Least-privilege queue for identity, landlord authority, and Level 1/2 property safety
            approvals. Every document inspection is audit-logged.
          </p>
        </div>

        <div className="inline-flex rounded-xl border border-slate-200 bg-slate-100 p-1 text-xs font-bold">
          <button
            onClick={() => setTab("CASES")}
            className={`rounded-lg px-3 py-2 ${tab === "CASES" ? "bg-white text-slate-900 shadow-sm" : "text-slate-600"}`}
          >
            KYC Queue ({cases.length})
          </button>
          <button
            onClick={() => setTab("PROPERTIES")}
            className={`rounded-lg px-3 py-2 ${tab === "PROPERTIES" ? "bg-white text-slate-900 shadow-sm" : "text-slate-600"}`}
          >
            Properties ({properties.length})
          </button>
          {isAdmin && (
            <button
              onClick={() => setTab("AUDIT")}
              className={`rounded-lg px-3 py-2 ${tab === "AUDIT" ? "bg-white text-slate-900 shadow-sm" : "text-slate-600"}`}
            >
              Audit Log
            </button>
          )}
        </div>
      </div>

      {feedback && (
        <div className="mt-5 rounded-xl border border-teal-200 bg-teal-50 p-3.5 text-sm text-teal-900">
          {feedback}
        </div>
      )}

      {tab === "CASES" && (
        <div className="mt-6 grid grid-cols-1 gap-5 lg:grid-cols-2">
          {cases.length === 0 ? (
            <p className="rounded-2xl border border-dashed border-slate-300 p-8 text-sm text-slate-500 lg:col-span-2">
              No pending identity or landlord authority cases in the queue. Submit one from{" "}
              <Link to="/verify" className="font-semibold text-primary-dark underline">
                /verify
              </Link>{" "}
              to test the review workflow.
            </p>
          ) : (
            cases.map((c) => (
              <div key={c.id} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <h2 className="text-base font-bold text-slate-900">
                      {c.applicantName} • {c.caseType.replaceAll("_", " ")}
                    </h2>
                    <p className="text-xs text-slate-500">
                      {c.applicantEmail} • {c.documentType} • Liveness: {c.livenessStatus}
                    </p>
                  </div>
                  <span className="rounded-full bg-amber-50 px-2.5 py-0.5 text-xs font-bold text-amber-800">
                    {c.status}
                  </span>
                </div>

                {c.submissionNote && (
                  <p className="mt-3 rounded-lg bg-slate-50 p-2.5 text-xs text-slate-700">
                    Applicant note: {c.submissionNote}
                  </p>
                )}

                {c.evidenceDocumentIds.length > 0 && (
                  <div className="mt-3 flex flex-wrap gap-2">
                    {c.evidenceDocumentIds.map((docId, i) => (
                      <button
                        key={docId}
                        type="button"
                        onClick={() => handleInspectEvidence(docId)}
                        className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-slate-50 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-100"
                      >
                        <Eye className="h-3.5 w-3.5 text-primary" /> Inspect Private Document #{i + 1}
                      </button>
                    ))}
                  </div>
                )}

                <input
                  type="text"
                  value={notes[c.id] ?? ""}
                  onChange={(e) => setNotes((prev) => ({ ...prev, [c.id]: e.target.value }))}
                  placeholder="Reviewer decision note (recorded in audit trail)..."
                  className="mt-4 w-full rounded-xl border border-slate-200 px-3 py-2 text-xs"
                />

                <div className="mt-3 flex flex-wrap gap-2">
                  <button
                    onClick={() => handleDecide(c.id, "APPROVE")}
                    className="inline-flex flex-1 items-center justify-center gap-1 rounded-xl bg-primary px-3 py-2 text-xs font-bold text-white hover:bg-primary-dark"
                  >
                    <Check className="h-4 w-4" /> Approve
                  </button>
                  <button
                    onClick={() => handleDecide(c.id, "REQUEST_MORE_INFO")}
                    className="flex-1 rounded-xl border border-slate-300 px-3 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                  >
                    More Info
                  </button>
                  <button
                    onClick={() => handleDecide(c.id, "REJECT")}
                    className="inline-flex flex-1 items-center justify-center gap-1 rounded-xl border border-red-200 px-3 py-2 text-xs font-semibold text-red-700 hover:bg-red-50"
                  >
                    <X className="h-4 w-4" /> Reject
                  </button>
                </div>
              </div>
            ))
          )}
        </div>
      )}

      {tab === "PROPERTIES" && (
        <div className="mt-6 grid grid-cols-1 gap-5 md:grid-cols-2">
          {properties.map((p) => (
            <div key={p.id} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <h2 className="font-bold text-slate-900">{p.title}</h2>
              <p className="text-xs text-slate-500">
                {p.suburb}, {p.city} • Status: {p.listingStatus}
              </p>
              <div className="mt-3">
                <VerificationBadges badges={p.badges} />
              </div>
              <div className="mt-4 flex flex-wrap gap-2">
                {!p.propertyDetailsVerified && (
                  <button
                    onClick={() => handlePropertyVerify(p.id, 1)}
                    className="inline-flex items-center gap-1.5 rounded-xl bg-secondary px-3.5 py-2 text-xs font-bold text-white"
                  >
                    <FileCheck2 className="h-4 w-4" /> Approve Level 1 Digital
                  </button>
                )}
                {!p.propertySafetyChecked && (
                  <button
                    onClick={() => handlePropertyVerify(p.id, 2)}
                    className="inline-flex items-center gap-1.5 rounded-xl bg-emerald-600 px-3.5 py-2 text-xs font-bold text-white hover:bg-emerald-700"
                  >
                    <ShieldCheck className="h-4 w-4" /> Record Level 2 Physical Safety Pass
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}

      {tab === "AUDIT" && isAdmin && (
        <div className="mt-6 overflow-x-auto rounded-2xl border border-slate-200 bg-white">
          <table className="min-w-full divide-y divide-slate-200 text-left text-xs">
            <thead className="bg-slate-50 font-semibold text-slate-600">
              <tr>
                <th className="px-4 py-3">Time</th>
                <th className="px-4 py-3">Actor</th>
                <th className="px-4 py-3">Action</th>
                <th className="px-4 py-3">Entity</th>
                <th className="px-4 py-3">Chain Hash</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {auditEvents.map((ev) => (
                <tr key={ev.id}>
                  <td className="whitespace-nowrap px-4 py-2.5 text-slate-500">
                    {new Date(ev.createdAt).toLocaleString("en-ZA")}
                  </td>
                  <td className="px-4 py-2.5 font-medium text-slate-800">{ev.actorEmail}</td>
                  <td className="px-4 py-2.5 font-bold text-secondary">{ev.action}</td>
                  <td className="px-4 py-2.5 text-slate-600">
                    {ev.entityType} ({ev.entityId.slice(0, 8)})
                  </td>
                  <td className="px-4 py-2.5 font-mono text-[11px] text-slate-400">
                    {ev.eventHash.slice(0, 14)}…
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
