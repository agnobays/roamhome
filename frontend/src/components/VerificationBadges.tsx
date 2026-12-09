import { useState } from "react";
import { CheckCircle2, FileCheck2, ShieldCheck, Info } from "lucide-react";
import { VerificationBadge } from "../lib/api";

interface Props {
  badges: VerificationBadge[];
  compact?: boolean;
}

export function VerificationBadges({ badges, compact = false }: Props) {
  const [activeCode, setActiveCode] = useState<string | null>(null);

  if (!badges.length) return null;

  const badgeStyle = (code: string) => {
    switch (code) {
      case "PROPERTY_SAFETY_CHECKED":
        return "bg-emerald-50 text-emerald-800 border-emerald-200";
      case "PROPERTY_DETAILS_VERIFIED":
        return "bg-teal-50 text-teal-800 border-teal-200";
      default:
        return "bg-slate-100 text-slate-700 border-slate-200";
    }
  };

  const badgeIcon = (code: string) => {
    switch (code) {
      case "PROPERTY_SAFETY_CHECKED":
        return <ShieldCheck className="h-3.5 w-3.5 shrink-0" />;
      case "PROPERTY_DETAILS_VERIFIED":
        return <FileCheck2 className="h-3.5 w-3.5 shrink-0" />;
      default:
        return <CheckCircle2 className="h-3.5 w-3.5 shrink-0" />;
    }
  };

  const activeBadge = badges.find((b) => b.code === activeCode);

  return (
    <div className="space-y-2">
      <div className="flex flex-wrap gap-1.5">
        {badges.map((badge) => (
          <button
            key={badge.code}
            type="button"
            onClick={(e) => {
              e.preventDefault();
              e.stopPropagation();
              setActiveCode((prev) => (prev === badge.code ? null : badge.code));
            }}
            className={`inline-flex items-center gap-1 rounded-full border px-2.5 py-1 text-xs font-medium transition hover:opacity-90 ${badgeStyle(
              badge.code
            )}`}
            title={badge.explanation}
          >
            {badgeIcon(badge.code)}
            <span>{badge.label}</span>
            {!compact && <Info className="h-3 w-3 opacity-70" />}
          </button>
        ))}
      </div>

      {activeBadge && (
        <div
          onClick={(e) => {
            e.preventDefault();
            e.stopPropagation();
          }}
          className="rounded-lg border border-slate-200 bg-slate-50 p-2.5 text-xs leading-relaxed text-slate-700"
        >
          <span className="font-semibold text-slate-900">{activeBadge.label}:</span>{" "}
          {activeBadge.explanation}
        </div>
      )}
    </div>
  );
}
