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
  proposedCheckInDate?: string;
  proposedCheckOutDate?: string;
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
  onTimePaymentsCount: number;
  rentalBehaviourSummary: string;
  fairnessNotice: string;
  disputes: {
    openCount: number;
    resolvedCount: number;
    withdrawnCount: number;
    appealedCount: number;
  };
  verifiedLandlordReviews?: Array<{
    id: string;
    overallRating: number;
    comment: string;
    publicResponse?: string;
    createdAt: string;
  }>;
  activeAndHistoricalShares: Array<{
    id: string;
    landlordId: string;
    bookingId?: string;
    purpose: string;
    grantedAt: string;
    revokedAt?: string;
  }>;
}

export interface PaymentTransactionRecord {
  id: string;
  idempotencyKey: string;
  providerName: string;
  providerReference?: string;
  paymentType: string;
  amountCents: number;
  currency: string;
  status: string;
  bookingId?: string;
  subscriptionId?: string;
  createdAt: string;
}

export interface EmergencyContactsResponse {
  market: string;
  disclaimer: string;
  contacts: Array<{ service: string; number: string }>;
}

export interface SafetyCase {
  id: string;
  caseReference: string;
  reporterId?: string;
  propertyId?: string;
  bookingId?: string;
  category: string;
  severity: string;
  status: string;
  description: string;
  preferredContactMethod: string;
  assignedToUserId?: string;
  resolutionNotes?: string;
  resolvedAt?: string;
  createdAt: string;
}

export interface AppNotificationRecord {
  id: string;
  userId: string;
  eventType: string;
  channel: string;
  title: string;
  body: string;
  deliveryStatus: string;
  createdAt: string;
}

export interface NotificationInboxResponse {
  unreadCount: number;
  notifications: AppNotificationRecord[];
}

export interface NotificationPreferences {
  userId: string;
  emailEnabled: boolean;
  smsEnabled: boolean;
  whatsappEnabled: boolean;
  pushEnabled: boolean;
}

export interface AdminUserSummary {
  id: string;
  email: string;
  fullName: string;
  roles: UserRole[];
  emailVerified: boolean;
  phoneVerified: boolean;
  identityVerified: boolean;
  mfaEnabled: boolean;
  accountStatus: string;
  createdAt: string;
}

export interface LedgerReconciliation {
  currency: string;
  totalDebitsCents: number;
  totalCreditsCents: number;
  balanced: boolean;
  totalEntries: number;
  accounts: Array<{
    accountCode: string;
    debitsCents: number;
    creditsCents: number;
    netCents: number;
  }>;
}

export interface AuditChainVerification {
  valid: boolean;
  totalEvents: number;
  latestHash: string;
  firstBrokenEventId?: string | null;
}

export interface AdminMetrics {
  users: {
    total: number;
    verifiedIdentityCount: number;
    byRole: Record<string, number>;
  };
  properties: {
    total: number;
    activeCount: number;
    pendingCount: number;
    level1DigitalVerifiedCount: number;
    level2PhysicalSafetyCheckedCount: number;
  };
  bookings: {
    total: number;
    confirmedOrActiveCount: number;
    completedCount: number;
    cancelledCount?: number;
    cancellationRatePct?: number;
    averageStayDays: number;
    minimumStayInvariantHeld: boolean;
  };
  financials: {
    currency: string;
    grossAccommodationCents: number;
    platformFeeRevenueCents: number;
    subscriptionRevenueCents: number;
    activeSubscriptionsCount: number;
    totalLedgerDebitsCents: number;
    totalLedgerCreditsCents: number;
    ledgerBalanced: boolean;
  };
  safety: {
    totalCases: number;
    openCases: number;
    inReviewCases: number;
    escalatedCases: number;
    resolvedCases: number;
    criticalOpenCases: number;
  };
  maintenance?: {
    totalCases: number;
    outstandingCases: number;
  };
  verification: {
    pendingCasesCount: number;
  };
  auditChain: {
    valid: boolean;
    totalEvents: number;
    latestHash: string;
  };
  compliance: {
    minimumStayDays: number;
    defaultHoldHours: number;
    defaultTimezone: string;
    defaultPlatformFeeBps: number;
    currency: string;
    customerWalletEnabled: boolean;
    depositsEnabled: boolean;
  };
}

export interface AvailabilityBlock {
  id: string;
  propertyId: string;
  startDate: string;
  endDate: string;
  reason?: string;
}

export interface PropertyInspectionRecord {
  id: string;
  propertyId: string;
  inspectionLevel: string;
  inspectedAt: string;
  checklistJson: string;
  outcome: string;
  limitations?: string;
  reinspectionDueAt?: string;
}

export interface BookingAgreementRecord {
  id: string;
  bookingId: string;
  agreementType: string;
  versionNumber: number;
  termsBody: string;
  tenantAcceptedAt?: string;
  landlordAcceptedAt?: string;
  createdAt: string;
}

export interface BookingMessageRecord {
  id: string;
  bookingId: string;
  propertyId: string;
  senderId: string;
  senderName: string;
  body: string;
  createdAt: string;
}

export interface SubscriptionRecord {
  id: string;
  userId: string;
  planCode: string;
  audience: string;
  monthlyPriceCents: number;
  currency: string;
  status: string;
  providerSubscriptionRef?: string;
  currentPeriodStart: string;
  currentPeriodEnd: string;
  cancelledAt?: string;
}

export interface LandlordEarningsSummary {
  grossAccommodationCents: number;
  platformFeesCents: number;
  cleaningCents: number;
  netPayableCents: number;
  confirmedBookingsCount: number;
  averageStayDays?: number;
  bookingConversionPct?: number;
  occupancyRatePct?: number;
  rentalTargetAttainmentPct?: number;
  maintenanceSpendCents?: number;
  payoutSchedule?: string;
}

export interface BookingExtensionRecord {
  id: string;
  bookingId: string;
  requestedNewCheckout: string;
  extraDays: number;
  addedAccommodationCents: number;
  addedPlatformFeeCents: number;
  status: string;
  landlordNote?: string;
  createdAt: string;
  decidedAt?: string;
}

export interface WaitlistEntryRecord {
  id: string;
  propertyId: string;
  userId: string;
  desiredCheckIn: string;
  desiredDurationDays: number;
  occupancy: number;
  contactPreference: string;
  status: string;
  createdAt: string;
}

export interface ConditionReportRecord {
  id: string;
  bookingId: string;
  propertyId: string;
  reportType: string;
  roomsJson: string;
  damageAllegationsJson: string;
  tenantAcknowledgedAt?: string;
  landlordAcknowledgedAt?: string;
  disagreementNote?: string;
  createdAt: string;
}

export interface MaintenanceRequestRecord {
  id: string;
  propertyId: string;
  bookingId?: string;
  requesterId: string;
  category: string;
  urgency: string;
  description: string;
  preferredAccessTimes?: string;
  status: string;
  contractorName?: string;
  estimatedCostCents?: number;
  finalCostCents?: number;
  resolutionNote?: string;
  createdAt: string;
}

export interface ReviewRecord {
  id: string;
  bookingId: string;
  propertyId: string;
  reviewerId: string;
  revieweeId: string;
  reviewDirection: string;
  overallRating: number;
  ratingsBreakdownJson: string;
  comment: string;
  publicResponse?: string;
  moderationStatus: string;
  createdAt: string;
}

export interface TrustPassportCorrectionRecord {
  id: string;
  tenantId: string;
  fieldReference: string;
  reason: string;
  status: string;
  resolutionNote?: string;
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
  if (res.status === 204) {
    return undefined as T;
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
    termsAccepted?: boolean;
  }) =>
    request<{ accessToken: string; user: UserProfile }>("/auth/register", {
      method: "POST",
      body: JSON.stringify(payload),
    }),
  me: () => request<UserProfile>("/auth/me"),

  listProperties: (params?: {
    city?: string;
    query?: string;
    propertyType?: string;
    minBedrooms?: number;
    minBathrooms?: number;
    furnished?: boolean;
    amenity?: string;
    min14DayCents?: number;
    max14DayCents?: number;
    safetyCheckedOnly?: boolean;
    checkIn?: string;
    checkOut?: string;
  }) => {
    const qs = new URLSearchParams();
    if (params?.city) qs.set("city", params.city);
    if (params?.query) qs.set("query", params.query);
    if (params?.propertyType) qs.set("propertyType", params.propertyType);
    if (params?.minBedrooms) qs.set("minBedrooms", String(params.minBedrooms));
    if (params?.minBathrooms) qs.set("minBathrooms", String(params.minBathrooms));
    if (params?.furnished !== undefined) qs.set("furnished", String(params.furnished));
    if (params?.amenity) qs.set("amenity", params.amenity);
    if (params?.min14DayCents) qs.set("min14DayCents", String(params.min14DayCents));
    if (params?.max14DayCents) qs.set("max14DayCents", String(params.max14DayCents));
    if (params?.safetyCheckedOnly) qs.set("safetyCheckedOnly", "true");
    if (params?.checkIn && params?.checkOut) {
      qs.set("checkIn", params.checkIn);
      qs.set("checkOut", params.checkOut);
    }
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
  decideBooking: (
    bookingId: string,
    decision: "ACCEPT" | "DECLINE" | "REQUEST_INFO" | "PROPOSE_ALTERNATIVE_DATES",
    note?: string,
    proposedCheckInDate?: string,
    proposedCheckOutDate?: string
  ) =>
    request<BookingRecord>(`/bookings/${bookingId}/decision`, {
      method: "POST",
      body: JSON.stringify({ decision, note, proposedCheckInDate, proposedCheckOutDate }),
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
    evidenceDocumentIds?: string[];
  }) =>
    request<SafetyCase>("/safety/cases", {
      method: "POST",
      body: JSON.stringify(payload),
    }),
  appealSafetyCase: (caseId: string, reason: string) =>
    request<SafetyCase>(`/safety/cases/${caseId}/appeal`, {
      method: "POST",
      body: JSON.stringify({ reason }),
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

  // Milestone 6: Notifications, Safety Centre Staff Triage, Admin Metrics & Hardening
  getMyNotifications: (channel: "IN_APP" | "ALL" = "IN_APP") =>
    request<NotificationInboxResponse>(`/notifications/mine?channel=${channel}`),
  markNotificationRead: (id: string) =>
    request<AppNotificationRecord>(`/notifications/${id}/read`, { method: "POST" }),
  markAllNotificationsRead: () =>
    request<{ markedReadCount: number; unreadCount: number }>("/notifications/read-all", {
      method: "POST",
    }),
  getNotificationPreferences: () =>
    request<NotificationPreferences>("/notifications/preferences"),
  updateNotificationPreferences: (prefs: {
    emailEnabled: boolean;
    smsEnabled: boolean;
    whatsappEnabled: boolean;
    pushEnabled: boolean;
  }) =>
    request<NotificationPreferences>("/notifications/preferences", {
      method: "PUT",
      body: JSON.stringify(prefs),
    }),

  getAllSafetyCases: (status?: string) =>
    request<SafetyCase[]>(`/safety/cases${status ? `?status=${status}` : ""}`),
  triageSafetyCase: (
    id: string,
    payload: { status: string; severity?: string; resolutionNotes?: string }
  ) =>
    request<SafetyCase>(`/safety/cases/${id}/triage`, {
      method: "POST",
      body: JSON.stringify(payload),
    }),

  getAdminMetrics: () => request<AdminMetrics>("/admin/metrics"),
  getAdminUsers: () => request<AdminUserSummary[]>("/admin/users"),
  getLedgerReconciliation: () => request<LedgerReconciliation>("/admin/ledger/reconciliation"),
  verifyAuditChain: () => request<AuditChainVerification>("/admin/audit-events/verify"),

  // Milestone 2: Property Creation, Availability Blocks, Inspections & Favorites
  createProperty: (payload: {
    title: string;
    propertyType: string;
    city: string;
    suburb: string;
    fullAddress: string;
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
    perNightRateCents?: number;
    monthlyTargetCents?: number;
    cleaningFeeCents: number;
    maxStayDays?: number;
  }) =>
    request<PropertySummary>("/properties", {
      method: "POST",
      body: JSON.stringify(payload),
    }),
  listAvailabilityBlocks: (propertyId: string) =>
    request<AvailabilityBlock[]>(`/properties/${propertyId}/availability-blocks`),
  createAvailabilityBlock: (
    propertyId: string,
    payload: { startDate: string; endDate: string; reason?: string }
  ) =>
    request<AvailabilityBlock>(`/properties/${propertyId}/availability-blocks`, {
      method: "POST",
      body: JSON.stringify(payload),
    }),
  deleteAvailabilityBlock: (propertyId: string, blockId: string) =>
    request<void>(`/properties/${propertyId}/availability-blocks/${blockId}`, {
      method: "DELETE",
    }),
  listInspections: (propertyId: string) =>
    request<PropertyInspectionRecord[]>(`/properties/${propertyId}/inspections`),
  myFavorites: () => request<string[]>("/properties/favorites/mine"),
  toggleFavorite: (propertyId: string) =>
    request<{ propertyId: string; saved: boolean }>(`/properties/${propertyId}/favorite`, {
      method: "POST",
    }),

  // Milestone 3: Single Booking, Check-In/Out, Cancel, Digital Agreements & Messaging
  getBooking: (bookingId: string) => request<BookingRecord>(`/bookings/${bookingId}`),
  checkInBooking: (bookingId: string) =>
    request<BookingRecord>(`/bookings/${bookingId}/check-in`, { method: "POST" }),
  checkOutBooking: (bookingId: string) =>
    request<BookingRecord>(`/bookings/${bookingId}/check-out`, { method: "POST" }),
  cancelBooking: (bookingId: string, reason?: string) =>
    request<BookingRecord>(`/bookings/${bookingId}/cancel`, {
      method: "POST",
      body: JSON.stringify({ reason }),
    }),
  listAgreements: (bookingId: string) =>
    request<BookingAgreementRecord[]>(`/agreements/booking/${bookingId}`),
  acceptAgreement: (agreementId: string) =>
    request<BookingAgreementRecord>(`/agreements/${agreementId}/accept`, { method: "POST" }),
  listBookingMessages: (bookingId: string) =>
    request<BookingMessageRecord[]>(`/messages/booking/${bookingId}`),
  sendBookingMessage: (bookingId: string, body: string) =>
    request<BookingMessageRecord>(`/messages/booking/${bookingId}`, {
      method: "POST",
      body: JSON.stringify({ body }),
    }),

  // Milestone 4: Subscriptions & Landlord Earnings
  subscribeToPlan: (planCode: string) =>
    request<SubscriptionRecord>("/subscriptions/subscribe", {
      method: "POST",
      body: JSON.stringify({ planCode }),
    }),
  cancelSubscription: (subscriptionId: string) =>
    request<SubscriptionRecord>(`/subscriptions/${subscriptionId}/cancel`, { method: "POST" }),
  mySubscriptions: () => request<SubscriptionRecord[]>("/subscriptions/mine"),
  landlordEarnings: () => request<LandlordEarningsSummary>("/payments/landlord/earnings"),

  // Milestone 5: Trust Passport PDF/Shares/Corrections, Extensions, Waitlist, Condition Reports, Maintenance & Reviews
  downloadTrustPassportPdf: async (): Promise<Blob> => {
    const token = localStorage.getItem("roamhome_token");
    const res = await fetch(`${API_BASE}/trust-passport/me/pdf`, {
      headers: token ? { Authorization: `Bearer ${token}` } : {},
    });
    if (!res.ok) {
      throw new ApiError(res.status, "Failed to download Trust Passport PDF.");
    }
    return res.blob();
  },
  grantPassportShare: (payload: { landlordId: string; bookingId?: string; purpose: string }) =>
    request("/trust-passport/shares", {
      method: "POST",
      body: JSON.stringify(payload),
    }),
  requestPassportCorrection: (fieldReference: string, reason: string) =>
    request<TrustPassportCorrectionRecord>("/trust-passport/corrections", {
      method: "POST",
      body: JSON.stringify({ fieldReference, reason }),
    }),
  myPassportCorrections: () =>
    request<TrustPassportCorrectionRecord[]>("/trust-passport/corrections/mine"),

  listBookingExtensions: (bookingId: string) =>
    request<BookingExtensionRecord[]>(`/bookings/${bookingId}/extensions`),
  requestExtension: (bookingId: string, newCheckOutDate: string) =>
    request<BookingExtensionRecord>(`/bookings/${bookingId}/extensions`, {
      method: "POST",
      body: JSON.stringify({ newCheckOutDate }),
    }),
  decideExtension: (extensionId: string, decision: "APPROVE" | "DECLINE", note?: string) =>
    request<BookingExtensionRecord>(`/extensions/${extensionId}/decide`, {
      method: "POST",
      body: JSON.stringify({ decision, note }),
    }),

  joinWaitlist: (payload: {
    propertyId: string;
    desiredCheckIn: string;
    desiredDurationDays: number;
    occupancy: number;
    contactPreference: string;
  }) =>
    request<WaitlistEntryRecord>("/waitlist", {
      method: "POST",
      body: JSON.stringify(payload),
    }),
  myWaitlist: () => request<WaitlistEntryRecord[]>("/waitlist/mine"),
  leaveWaitlist: (id: string) =>
    request<WaitlistEntryRecord>(`/waitlist/${id}/leave`, { method: "POST" }),

  listConditionReports: (bookingId: string) =>
    request<ConditionReportRecord[]>(`/condition-reports/booking/${bookingId}`),
  createConditionReport: (payload: {
    bookingId: string;
    reportType: "CHECK_IN" | "CHECK_OUT";
    rooms: Array<Record<string, unknown>>;
    damageAllegations?: Array<Record<string, unknown>>;
  }) =>
    request<ConditionReportRecord>("/condition-reports", {
      method: "POST",
      body: JSON.stringify(payload),
    }),
  acknowledgeConditionReport: (id: string, disagreementNote?: string) =>
    request<ConditionReportRecord>(`/condition-reports/${id}/acknowledge`, {
      method: "POST",
      body: JSON.stringify({ disagreementNote }),
    }),

  myMaintenance: () => request<MaintenanceRequestRecord[]>("/maintenance/mine"),
  createMaintenance: (payload: {
    propertyId: string;
    bookingId?: string;
    category: string;
    urgency: string;
    description: string;
    preferredAccessTimes?: string;
  }) =>
    request<MaintenanceRequestRecord>("/maintenance", {
      method: "POST",
      body: JSON.stringify(payload),
    }),
  updateMaintenance: (
    id: string,
    payload: {
      status?: string;
      contractorName?: string;
      estimatedCostCents?: number;
      finalCostCents?: number;
      resolutionNote?: string;
    }
  ) =>
    request<MaintenanceRequestRecord>(`/maintenance/${id}/update`, {
      method: "POST",
      body: JSON.stringify(payload),
    }),

  propertyReviews: (propertyId: string) =>
    request<ReviewRecord[]>(`/reviews/property/${propertyId}`),
  submitReview: (payload: {
    bookingId: string;
    overallRating: number;
    ratingsBreakdown?: Record<string, number>;
    comment: string;
  }) =>
    request<ReviewRecord>("/reviews", {
      method: "POST",
      body: JSON.stringify(payload),
    }),
  respondToReview: (reviewId: string, response: string) =>
    request<ReviewRecord>(`/reviews/${reviewId}/respond`, {
      method: "POST",
      body: JSON.stringify({ response }),
    }),
  flagReview: (reviewId: string, reason: string) =>
    request<ReviewRecord>(`/reviews/${reviewId}/flag`, {
      method: "POST",
      body: JSON.stringify({ reason }),
    }),

  // Spec v1.0 Completion: Edit/Status Property, Tenant Passport View, Statements, Refunds & Admin Moderation/Settings
  updateProperty: (
    propertyId: string,
    payload: { title?: string; description?: string; rate14DayCents?: number; houseRules?: string }
  ) =>
    request<PropertySummary>(`/properties/${propertyId}`, {
      method: "PUT",
      body: JSON.stringify(payload),
    }),
  updatePropertyStatus: (propertyId: string, status: string, reason?: string) =>
    request<PropertySummary>(`/properties/${propertyId}/status`, {
      method: "PATCH",
      body: JSON.stringify({ status, reason }),
    }),
  viewTenantPassport: (tenantId: string) =>
    request<TrustPassport>(`/trust-passport/tenant/${tenantId}`),
  myPaymentStatements: () => request<PaymentTransactionRecord[]>("/payments/statements/mine"),
  refundPayment: (transactionId: string, reason?: string) =>
    request<PaymentTransactionRecord>(`/payments/${transactionId}/refund`, {
      method: "POST",
      body: JSON.stringify({ reason }),
    }),
  getAdminReviews: () => request<ReviewRecord[]>("/admin/reviews"),
  moderateReview: (reviewId: string, status: "PUBLISHED" | "FLAGGED" | "HIDDEN", note?: string) =>
    request<ReviewRecord>(`/admin/reviews/${reviewId}/moderate`, {
      method: "POST",
      body: JSON.stringify({ status, note }),
    }),
  getAdminWaitlist: () => request<WaitlistEntryRecord[]>("/admin/waitlist"),
  getAdminCorrections: () => request<TrustPassportCorrectionRecord[]>("/admin/trust-passport/corrections"),
  resolveAdminCorrection: (id: string, status: string, resolutionNote: string) =>
    request<TrustPassportCorrectionRecord>(`/admin/trust-passport/corrections/${id}/resolve`, {
      method: "POST",
      body: JSON.stringify({ status, resolutionNote }),
    }),
  getAdminSettings: () =>
    request<{
      platformFeeBps: number;
      activePromoCode: string;
      promoDiscountBps: number;
      minimumStayDays: number;
      customerWalletEnabled: boolean;
      depositsEnabled: boolean;
    }>("/admin/settings"),
  updateAdminSettings: (payload: {
    platformFeeBps?: number;
    activePromoCode?: string;
    promoDiscountBps?: number;
  }) =>
    request("/admin/settings", {
      method: "PUT",
      body: JSON.stringify(payload),
    }),
  updateUserStatus: (userId: string, accountStatus: "ACTIVE" | "RESTRICTED" | "SUSPENDED", reason?: string) =>
    request<AdminUserSummary>(`/admin/users/${userId}/status`, {
      method: "POST",
      body: JSON.stringify({ accountStatus, reason }),
    }),
};
