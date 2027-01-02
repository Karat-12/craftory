export interface Category {
  id: string;
  name: string;
  slug?: string;
  description?: string | null;
  active?: boolean;
  displayOrder?: number;
}

export interface AdminCategory extends Category {
  description: string | null;
  active: boolean;
  displayOrder: number;
  productEligible?: boolean;
}

export interface CategoryInput {
  name: string;
  slug: string;
  description: string;
  active: boolean;
  displayOrder: number;
}

export interface CatalogueItem {
  id: string;
  name: string;
  slug?: string;
  description?: string | null;
  shortDescription?: string | null;
  imageUrl?: string | null;
  imageAlt?: string | null;
  image?: string | null;
  category?: Category | string | null;
  categoryName?: string | null;
  categoryId?: string;
  featured?: boolean;
  availability?: string;
  availabilityStatus?: string;
  available?: boolean;
  isAvailable?: boolean;
  active?: boolean;
  variants?: CatalogueVariant[];
  personalizationFields?: PersonalizationField[];
  contents?: PackageComponent[];
  items?: PackageComponent[];
  components?: PackageComponent[];
  packageItems?: PackageComponent[];
}

export interface PackageComponent {
  id?: string;
  type?: "PRODUCT" | "CUSTOM";
  productId?: string | null;
  name: string;
  description?: string | null;
  customizationDetails?: string | null;
  quantity?: number;
  quantityPerPackage?: number;
  displayOrder?: number;
  optional?: boolean;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface CatalogueVariant {
  id: string;
  name: string;
  available: boolean;
  leadTimeDays: number | null;
}

export type FulfilmentType = "READY_STOCK" | "MADE_TO_ORDER" | "SUPPLIER_BASED";

export type PersonalizationFieldType =
  | "TEXT"
  | "MESSAGE"
  | "PHOTO"
  | "COLOR"
  | "OTHER"
  | "TEXTAREA"
  | "SELECT"
  | "IMAGE"
  | "IMAGE_UPLOAD";

export interface PersonalizationField {
  key: string;
  label: string;
  type: PersonalizationFieldType;
  required: boolean;
  options: string[];
}

export interface ProductVariant {
  id: string;
  name: string;
  sku: string | null;
  fulfilmentType: FulfilmentType | null;
  available: boolean;
  stockQuantity: number | null;
  leadTimeDays: number | null;
  active: boolean;
}

export interface ProductVariantInput {
  id?: string;
  name: string;
  sku: string;
  fulfilmentType: FulfilmentType | null;
  available: boolean;
  stockQuantity: number | null;
  leadTimeDays: number | null;
  active: boolean;
}

export interface AdminProduct extends CatalogueItem {
  id: string;
  categoryId: string;
  categoryName: string | null;
  name: string;
  slug: string;
  sku: string | null;
  fulfilmentType: FulfilmentType | null;
  stockQuantity: number | null;
  leadTimeDays: number | null;
  featured: boolean;
  variants: ProductVariant[];
  personalizationFields: PersonalizationField[];
  imageUrl: string | null;
  imageAlt: string | null;
  available: boolean;
  active: boolean;
}

export interface ProductInput {
  categoryId: string;
  name: string;
  slug: string;
  sku: string;
  fulfilmentType: FulfilmentType | null;
  stockQuantity: number | null;
  leadTimeDays: number | null;
  featured: boolean;
  variants: ProductVariantInput[];
  personalizationFields: PersonalizationField[];
  shortDescription: string;
  description: string;
  imageUrl: string;
  imageAlt: string;
  available: boolean;
  active: boolean;
}

export interface AdminPackageComponent {
  id: string;
  type: "PRODUCT" | "CUSTOM";
  productId: string | null;
  name: string;
  description: string | null;
  customizationDetails: string | null;
  quantity: number;
  displayOrder: number;
  optional: boolean;
}

export type PackageTier = "BASIC" | "CURATED" | "PREMIUM";

export interface AdminPackage extends CatalogueItem {
  id: string;
  tier: PackageTier;
  name: string;
  slug: string;
  imageUrl: string | null;
  imageAlt: string | null;
  available: boolean;
  active: boolean;
  featured: boolean;
  eligibleForEnquiry: boolean;
  components: AdminPackageComponent[];
}

export interface PackageInput {
  tier: PackageTier;
  name: string;
  slug: string;
  shortDescription: string;
  description: string;
  imageUrl: string;
  imageAlt: string;
  available: boolean;
  active: boolean;
  featured: boolean;
  components: Array<{
    type: "PRODUCT" | "CUSTOM";
    productId?: string;
    name?: string;
    description: string;
    customizationDetails: string;
    quantity: number;
    displayOrder: number;
    optional: boolean;
  }>;
}

export interface PublicStoreSettings {
  displayName: string;
  contactEmail: string;
  contactPhone: string | null;
  instagramUrl: string | null;
  facebookUrl: string | null;
  websiteUrl: string | null;
}

export interface AdminStoreSettings extends PublicStoreSettings {
  id: string;
  updatedBy: string | null;
  updatedAt: string;
}

export type StoreSettingsInput = PublicStoreSettings;

export interface ImageUploadResponse {
  secureUrl: string;
  publicId: string;
  format: string;
  bytes: number;
  width: number | null;
  height: number | null;
}

export type EnquiryStatus =
  | "NEW"
  | "CONTACTED"
  | "QUOTATION_PREPARED"
  | "AWAITING_CUSTOMER_CONFIRMATION"
  | "CONFIRMED"
  | "IN_PROGRESS"
  | "COMPLETED"
  | "CANCELLED";

export interface EnquiryListItem {
  id: string;
  referenceCode: string;
  status: EnquiryStatus;
  createdAt: string;
  customerName: string;
  customerPhone: string;
  knownSubtotal: number | null;
  pricingRequiresQuote: boolean;
}

export interface EnquiryDetail extends EnquiryListItem {
  updatedAt: string;
  customerEmail: string | null;
  occasion: string | null;
  recipientName: string | null;
  recipientPhone: string | null;
  delivery: {
    addressProvidedLater: boolean;
    line1: string | null;
    line2: string | null;
    city: string | null;
    state: string | null;
    postalCode: string | null;
    countryCode: string | null;
  };
  requestedDeliveryDate: string | null;
  budget: number | null;
  message: string | null;
  adminNotes: string | null;
  customerFacingNotes: string | null;
  acceptedAmount: number | null;
  currencyCode: string;
  knownSubtotal: number | null;
  estimatedTotal: number | null;
  pricingRequiresQuote: boolean;
  items: Array<{
    id: string;
    type: "PRODUCT" | "PACKAGE" | "CUSTOM";
    productId: string | null;
    packageId: string | null;
    name: string;
    description: string | null;
    quantity: number;
    unitPrice: number | null;
    lineTotal: number | null;
    customizationDetails: string | null;
    variantSnapshot: Record<string, unknown>;
    personalizationSnapshot: Record<string, {
      label: string;
      type: string;
      value: string;
    }>;
    components: Array<{
      type: "PRODUCT" | "CUSTOM";
      productId: string | null;
      name: string;
      description: string | null;
      quantityPerPackage: number;
      customizationDetails: string | null;
      displayOrder: number;
    }>;
  }>;
}

export interface AdminLoginResponse {
  accessToken: string;
  tokenType: "Bearer";
  expiresAt: string;
  admin: { id: string; name: string; email: string; role: "ADMIN" };
}

export interface CatalogueImportSummary {
  createdCategories: number;
  skippedCategories: number;
  createdProducts: number;
  skippedProducts: number;
  errors: string[];
}

export type QuoteDecision = "PREPARED" | "SENT" | "ACCEPTED" | "REJECTED" | "SUPERSEDED";

export interface QuoteRevision {
  id: string;
  revisionNumber: number;
  amount: number;
  currencyCode: "INR";
  customerFacingNotes: string | null;
  decision: QuoteDecision;
  decisionChannel: "PHONE" | "WHATSAPP" | "EMAIL" | "ADMIN" | null;
  decisionReason: string | null;
  createdBy: string | null;
  createdAt: string;
  sentAt: string | null;
  decidedAt: string | null;
}

export interface QuoteInput {
  amount: string;
  customerFacingNotes: string;
}

export interface QuoteDecisionInput {
  decision: "ACCEPTED" | "REJECTED";
  channel: "PHONE" | "WHATSAPP" | "EMAIL" | "ADMIN";
  reason: string;
}

export interface FinancialEntry {
  id: string;
  enquiryId: string;
  entryType: "COLLECTION" | "EXPENSE";
  category: "PRODUCT" | "WRAPPING" | "DELIVERY" | "ADDITIONAL" | "OTHER" | null;
  amount: number;
  currencyCode: "INR";
  recordedOn: string;
  correctionOf: string | null;
  reason: string;
  createdBy: string | null;
  createdAt: string;
}

export interface FinancialEntryInput {
  entryType: "COLLECTION" | "EXPENSE";
  category: "PRODUCT" | "WRAPPING" | "DELIVERY" | "ADDITIONAL" | "OTHER" | null;
  amount: string;
  recordedOn: string;
  correctionOf?: string;
  reason: string;
}

export interface FinancialSummary {
  from: string;
  to: string;
  currencyCode: "INR";
  collected: number;
  expenses: number;
  profitOrLoss: number;
  outcome: "PROFIT" | "LOSS" | "BREAK_EVEN";
  orderCounts: Record<EnquiryStatus, number>;
  expensesByCategory: Array<{ category: string; amount: number }>;
}

export interface FailedNotification {
  id: string;
  enquiryId: string;
  eventType: string;
  status: "FAILED";
  attempts: number;
  providerMessageId: string | null;
  failureReason: string | null;
  nextAttemptAt: string;
  createdAt: string;
}

export interface EnquirySubmission {
  customer: { name: string; phone: string; email: string };
  occasion?: string;
  recipient?: { name?: string; phone?: string };
  delivery: {
    requestedDate?: string;
    addressProvidedLater: boolean;
    address?: {
      line1: string;
      line2?: string;
      city: string;
      state: string;
      postalCode: string;
      countryCode: string;
    };
  };
  budget?: { amount: number; currencyCode: "INR" };
  message?: string;
  items: Array<{
    type: "PRODUCT" | "PACKAGE" | "CUSTOM";
    productId?: string;
    packageId?: string;
    variantId?: string;
    name?: string;
    description?: string;
    quantity: number;
    customizationDetails?: string;
    personalization?: Record<string, string>;
  }>;
}
