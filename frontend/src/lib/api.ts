const API_BASE = import.meta.env.VITE_API_BASE_URL ?? "/api/v1";

export type UserRole =
  | "VISITOR"
  | "TENANT"
  | "LANDLORD"
  | "SUPPORT_OPS"
  | "VERIFICATION_REVIEWER"
  | "ADMIN";

export interface UserProfile {
  id: string;
  email: string;
  fullName: string;
  phoneNumber?: string;
  roles: UserRole[];
  emailVerified: boolean;
  phoneVerified: boolean;
  identityVerified: boolean;
  identityVerifiedAt?: string;
  mfaEnabled: boolean;
  memberSince: string;
}

export interface EvidenceSummary {
  id: string;
  category: string;
  originalFilename: string;
  contentType: string;
  sizeBytes: number;
  createdAt: string;
}

export interface VerificationCaseRecord {
  id: string;
  userId: string;
  applicantName: string;
  applicantEmail: string;
  caseType: string;
  status: string;
  documentType?: string;
  providerName?: string;
  providerReference?: string;
  livenessStatus?: string;
  evidenceDocumentIds: string[];
  submissionNote?: string;
  reviewerNote?: string;
  reviewedAt?: string;
  createdAt: string;
}

export interface VerificationOverview {
  emailVerified: boolean;
  phoneVerified: boolean;
  identityVerified: boolean;
  mfaEnabled: boolean;
  landlordProfile?: {
    entityType?: string;
    legalEntityName?: string;
    registrationNumber?: string;
    authorityStatus?: string;
    payoutAccountStatus?: string;
  };
  cases: VerificationCaseRecord[];
  evidenceDocuments: EvidenceSummary[];
  privacyGuarantee: string;
}

export interface AuditEventRecord {
  id: string;
  actorEmail?: string;
  actorRoles?: string;
  action: string;
  entityType: string;
  entityId: string;
  eventHash: string;
  createdAt: string;
}

export interface VerificationBadge {
  code: string;
  label: string;
  explanation: string;
}

export interface PropertySummary {
  id: string;
  landlordId: string;
  title: string;
  propertyType: string;
  city: string;
  suburb: string;
  timezone: string;
  description: string;
  bedrooms: number;
  bathrooms: number;
  maxOccupancy: number;
  furnished: boolean;
  amenities: string[];
  houseRules?: string;
  photos: string[];
  pricingMode: "HYBRID_14_DAY_BASE" | "PER_NIGHT" | "MONTHLY_TARGET_PRORATED";
  rate14DayCents: number;
  extraDayRateCents?: number;
  monthlyTargetCents?: number;
  cleaningFeeCents: number;
  minStayDays: number;
  maxStayDays?: number;
  listingStatus: string;
  landlordVerified: boolean;
  propertyDetailsVerified: boolean;
  propertySafetyChecked: boolean;
  lastPhysicalInspectionAt?: string;
  badges: VerificationBadge[];
}

export interface PriceBreakdown {
  checkInDate: string;
  checkOutDate: string;
  stayDays: number;
  pricingMode: string;
  currency: string;
  accommodationAmountCents: number;
  platformFeeCents: number;
  platformFeeBps: number;
  cleaningFeeCents: number;
  depositAmountCents: number;
  totalDueCents: number;
  calculationSummary: string;
  membershipSeparationNotice: string;
}

export interface MembershipPlan {
  id: string;
  code: string;
  audience: "TENANT" | "LANDLORD";
  name: string;
  monthlyPriceCents: number;
  currency: string;
  description: string;
  features: string[];
  indicativePricing: boolean;
}

export interface BookingRecord {
  id: string;
  propertyId: string;
  tenantId: string;
  checkInDate: string;
  checkOutDate: string;
  stayDays: number;
  guestsCount: number;
  status: string;
  currency: string;
  accommodationAmountCents: number;
  platformFeeCents: number;
  cleaningFeeCents: number;
  totalDueCents: number;
  holdExpiresAt?: string;
  landlordDecisionNote?: string;
  tenantNote?: string;
  createdAt: string;
}

export interface TrustPassport {
  tenantId: string;
  memberName: string;
  identityVerified: boolean;
  identityVerifiedAt?: string;
  memberSince: string;
  accountStatus: string;
  completedBookingsCount: number;
  totalVerifiedStayDays: number;
  rentalBehaviourSummary: string;
  fairnessNotice: string;
  disputes: {
    openCount: number;
    resolvedCount: number;
    withdrawnCount: number;
    appealedCount: number;
  };
  activeAndHistoricalShares: Array<{
    id: string;
    landlordId: string;
    bookingId?: string;
    purpose: string;
    grantedAt: string;
    revokedAt?: string;
  }>;
}

export interface EmergencyContactsResponse {
  market: string;
  disclaimer: string;
  contacts: Array<{ service: string; number: string }>;
}

export interface SafetyCase {
  id: string;
  caseReference: string;
  category: string;
  severity: string;
  status: string;
  description: string;
  preferredContactMethod: string;
  createdAt: string;
}

class ApiError extends Error {
  status: number;
  code?: string;
  constructor(status: number, message: string, code?: string) {
    super(message);
    this.status = status;
    this.code = code;
  }
}

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const token = localStorage.getItem("roamhome_token");
  const headers: Record<string, string> = {
    "Content-Type": "application/json",
    ...(options.headers as Record<string, string>),
  };
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }

  const res = await fetch(`${API_BASE}${path}`, { ...options, headers });
  if (!res.ok) {
    const body = await res.json().catch(() => ({}));
    throw new ApiError(res.status, body.message || `Request failed (${res.status})`, body.code);
  }
  return res.json() as Promise<T>;
}

export const api = {
  login: (email: string, password: string) =>
    request<{ accessToken: string; user: UserProfile }>("/auth/login", {
      method: "POST",
      body: JSON.stringify({ email, password }),
    }),
  register: (payload: {
    email: string;
    password: string;
    fullName: string;
    phoneNumber?: string;
    accountType: "TENANT" | "LANDLORD";
  }) =>
    request<{ accessToken: string; user: UserProfile }>("/auth/register", {
      method: "POST",
      body: JSON.stringify(payload),
    }),
  me: () => request<UserProfile>("/auth/me"),

  listProperties: (params?: { city?: string; query?: string; safetyCheckedOnly?: boolean }) => {
    const qs = new URLSearchParams();
    if (params?.city) qs.set("city", params.city);
    if (params?.query) qs.set("query", params.query);
    if (params?.safetyCheckedOnly) qs.set("safetyCheckedOnly", "true");
    const suffix = qs.toString() ? `?${qs}` : "";
    return request<PropertySummary[]>(`/properties${suffix}`);
  },
  getProperty: (id: string) => request<PropertySummary>(`/properties/${id}`),
  myProperties: () => request<PropertySummary[]>("/properties/mine"),

  quotePrice: (propertyId: string, checkInDate: string, checkOutDate: string) =>
    request<PriceBreakdown>("/pricing/quote", {
      method: "POST",
      body: JSON.stringify({ propertyId, checkInDate, checkOutDate }),
    }),

  createBooking: (payload: {
    propertyId: string;
    checkInDate: string;
    checkOutDate: string;
    guestsCount: number;
    tenantNote?: string;
  }) =>
    request<BookingRecord>("/bookings", {
      method: "POST",
      body: JSON.stringify(payload),
    }),
  myBookings: () => request<BookingRecord[]>("/bookings/mine"),
  landlordBookings: () => request<BookingRecord[]>("/bookings/landlord"),
  decideBooking: (bookingId: string, decision: "ACCEPT" | "DECLINE" | "REQUEST_INFO", note?: string) =>
    request<BookingRecord>(`/bookings/${bookingId}/decision`, {
      method: "POST",
      body: JSON.stringify({ decision, note }),
    }),
  confirmBookingPayment: (bookingId: string) =>
    request<BookingRecord>(`/bookings/${bookingId}/confirm-payment`, { method: "POST" }),

  getMembershipPlans: (audience?: "TENANT" | "LANDLORD") =>
    request<{
      plans: MembershipPlan[];
      billingSeparationNotice: string;
      customerWalletEnabled: boolean;
    }>(`/memberships/plans${audience ? `?audience=${audience}` : ""}`),

  getMyTrustPassport: () => request<TrustPassport>("/trust-passport/me"),
  revokePassportShare: (shareId: string) =>
    request(`/trust-passport/shares/${shareId}/revoke`, { method: "POST" }),

  getEmergencyContacts: () => request<EmergencyContactsResponse>("/safety/emergency-contacts"),
  reportSafetyCase: (payload: {
    category: string;
    severity: string;
    description: string;
    preferredContactMethod: string;
  }) =>
    request<SafetyCase>("/safety/cases", {
      method: "POST",
      body: JSON.stringify(payload),
    }),
  mySafetyCases: () => request<SafetyCase[]>("/safety/cases/mine"),

  // Milestone 1: Contact OTP, Private Evidence Vault, KYC, Landlord Authority, Reviewer Queue, MFA
  sendContactOtp: (channel: "EMAIL" | "MOBILE", destination?: string) =>
    request<{
      verificationId: string;
      channel: string;
      destination: string;
      expiresAt: string;
      devOtpPreview?: string;
    }>("/verification/contact/send-otp", {
      method: "POST",
      body: JSON.stringify({ channel, destination }),
    }),
  verifyContactOtp: (channel: "EMAIL" | "MOBILE", code: string) =>
    request<{ verified: boolean; channel: string }>("/verification/contact/verify-otp", {
      method: "POST",
      body: JSON.stringify({ channel, code }),
    }),
  uploadEvidence: async (category: string, file: File): Promise<EvidenceSummary> => {
    const token = localStorage.getItem("roamhome_token");
    const form = new FormData();
    form.append("category", category);
    form.append("file", file);
    const res = await fetch(`${API_BASE}/verification/evidence`, {
      method: "POST",
      headers: token ? { Authorization: `Bearer ${token}` } : {},
      body: form,
    });
    if (!res.ok) {
      const body = await res.json().catch(() => ({}));
      throw new ApiError(res.status, body.message || "File upload failed.", body.code);
    }
    return res.json();
  },
  fetchEvidenceBlobUrl: async (evidenceId: string): Promise<string> => {
    const token = localStorage.getItem("roamhome_token");
    const res = await fetch(`${API_BASE}/verification/evidence/${evidenceId}/download`, {
      headers: token ? { Authorization: `Bearer ${token}` } : {},
    });
    if (!res.ok) {
      const body = await res.json().catch(() => ({}));
      throw new ApiError(res.status, body.message || "Not authorised to view document.", body.code);
    }
    const blob = await res.blob();
    return URL.createObjectURL(blob);
  },
  submitKyc: (payload: {
    documentType: string;
    selfieLivenessCompleted: boolean;
    evidenceDocumentIds: string[];
    note?: string;
  }) =>
    request<VerificationCaseRecord>("/verification/kyc", {
      method: "POST",
      body: JSON.stringify(payload),
    }),
  submitLandlordAuthority: (payload: {
    entityType: string;
    legalEntityName?: string;
    registrationNumber?: string;
    authorityDocumentType: string;
    evidenceDocumentIds: string[];
    note?: string;
  }) =>
    request<VerificationCaseRecord>("/verification/landlord-authority", {
      method: "POST",
      body: JSON.stringify(payload),
    }),
  getMyVerification: () => request<VerificationOverview>("/verification/mine"),
  getReviewQueue: () => request<VerificationCaseRecord[]>("/verification/review-queue"),
  decideReviewCase: (
    caseId: string,
    decision: "APPROVE" | "REJECT" | "REQUEST_MORE_INFO",
    reviewerNote: string
  ) =>
    request<VerificationCaseRecord>(`/verification/review-queue/${caseId}/decide`, {
      method: "POST",
      body: JSON.stringify({ decision, reviewerNote }),
    }),
  propertiesForReview: () => request<PropertySummary[]>("/properties/review-list"),
  verifyPropertyLevel1: (propertyId: string) =>
    request<PropertySummary>(`/properties/${propertyId}/verify/level1`, { method: "POST" }),
  verifyPropertyLevel2: (propertyId: string) =>
    request<PropertySummary>(`/properties/${propertyId}/verify/level2-physical`, {
      method: "POST",
    }),
  enrollMfa: () =>
    request<{ secret: string; otpAuthUri: string; instructions: string }>("/auth/mfa/enroll", {
      method: "POST",
    }),
  confirmMfa: (code: string) =>
    request<{ mfaEnabled: boolean }>("/auth/mfa/confirm", {
      method: "POST",
      body: JSON.stringify({ code }),
    }),
  getAuditEvents: () => request<AuditEventRecord[]>("/admin/audit-events"),
};
