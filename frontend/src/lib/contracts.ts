export type PricingType = "FIXED" | "QUOTE_ONLY" | "FIXED_PRICE" | "QUOTE";

export interface Category {
  id: string;
  name: string;
  slug?: string;
  active?: boolean;
}

export interface AdminCategory extends Category {
  description: string | null;
  active: boolean;
  displayOrder: number;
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
  image?: string | null;
  price?: number | string | null;
  currencyCode?: string;
  pricingType?: PricingType;
  pricingMode?: PricingType;
  category?: Category | string | null;
  categoryName?: string | null;
  categoryId?: string;
  availability?: string;
  availabilityStatus?: string;
  available?: boolean;
  isAvailable?: boolean;
  active?: boolean;
  contents?: PackageComponent[];
  items?: PackageComponent[];
  components?: PackageComponent[];
  packageItems?: PackageComponent[];
}

export interface PackageComponent {
  id?: string;
  type?: "PRODUCT" | "CUSTOM";
  name: string;
  description?: string | null;
  customizationDetails?: string | null;
  quantity?: number;
  quantityPerPackage?: number;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface AdminProduct extends CatalogueItem {
  id: string;
  categoryId: string;
  categoryName: string | null;
  name: string;
  slug: string;
  pricingMode: "FIXED" | "QUOTE_ONLY";
  price: number | null;
  currencyCode: "INR";
  imageUrl: string | null;
  imageAlt: string | null;
  available: boolean;
  active: boolean;
}

export interface ProductInput {
  categoryId: string;
  name: string;
  slug: string;
  shortDescription: string;
  description: string;
  pricingMode: "FIXED" | "QUOTE_ONLY";
  price: number | null;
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
}

export interface AdminPackage extends CatalogueItem {
  id: string;
  categoryId: string;
  categoryName: string | null;
  name: string;
  slug: string;
  pricingMode: "FIXED" | "QUOTE_ONLY";
  price: number | null;
  currencyCode: "INR";
  imageUrl: string | null;
  imageAlt: string | null;
  available: boolean;
  active: boolean;
  featured: boolean;
  eligibleForEnquiry: boolean;
  components: AdminPackageComponent[];
}

export interface PackageInput {
  categoryId: string;
  name: string;
  slug: string;
  shortDescription: string;
  description: string;
  pricingMode: "FIXED" | "QUOTE_ONLY";
  price: number | null;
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
  currencyCode: string;
  estimatedTotal: number | null;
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

export interface EnquirySubmission {
  customer: { name: string; phone: string; email?: string };
  occasion?: string;
  recipient?: { name?: string };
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
    name?: string;
    description?: string;
    quantity: number;
    customizationDetails?: string;
  }>;
}
