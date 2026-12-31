import type {
  AdminCategory,
  AdminLoginResponse,
  AdminPackage,
  AdminProduct,
  AdminStoreSettings,
  CatalogueItem,
  Category,
  CategoryInput,
  EnquiryDetail,
  EnquiryListItem,
  EnquiryStatus,
  EnquirySubmission,
  ImageUploadResponse,
  PackageInput,
  PageResponse,
  ProductInput,
  PublicStoreSettings,
  StoreSettingsInput,
} from "@/lib/contracts";

const API_BASE =
  process.env.NEXT_PUBLIC_API_BASE_URL?.replace(/\/$/, "") ??
  "http://localhost:8080/api/v1";

export class ApiError extends Error {
  status: number;

  constructor(message: string, status: number) {
    super(message);
    this.name = "ApiError";
    this.status = status;
  }
}

async function request<T>(
  path: string,
  options: RequestInit = {},
  token?: string,
): Promise<T> {
  let response: Response;
  try {
    response = await fetch(`${API_BASE}${path}`, {
      ...options,
      headers: {
        Accept: "application/json",
        ...(options.body ? { "Content-Type": "application/json" } : {}),
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...options.headers,
      },
    });
  } catch {
    throw new ApiError("We couldn’t reach the Crafttory service. Please try again.", 0);
  }

  const body = await response.json().catch(() => null);
  if (!response.ok) {
    const message = response.status >= 500
      ? "The Crafttory service had a problem. Please try again shortly."
      : body?.message ??
        body?.detail ??
        (response.status === 401
          ? "Your session has expired. Please sign in again."
          : "Something went wrong. Please try again.");
    throw new ApiError(message, response.status);
  }
  return body as T;
}

export const catalogApi = {
  async categories() {
    const categories = await request<Category[]>("/categories");
    if (!Array.isArray(categories)) throw new ApiError("The category response was not valid.", 502);
    return categories;
  },
  async products(): Promise<CatalogueItem[]> {
    const page = await request<PageResponse<CatalogueItem>>("/products");
    if (!Array.isArray(page.content)) throw new ApiError("The product response was not valid.", 502);
    return page.content;
  },
  async packages(): Promise<CatalogueItem[]> {
    const page = await request<PageResponse<CatalogueItem>>("/packages");
    if (!Array.isArray(page.content)) throw new ApiError("The package response was not valid.", 502);
    return page.content;
  },
  product(slug: string) {
    return request<CatalogueItem>(`/products/${encodeURIComponent(slug)}`);
  },
  package(slug: string) {
    return request<CatalogueItem>(`/packages/${encodeURIComponent(slug)}`);
  },
};

export const enquiryApi = {
  submit(payload: EnquirySubmission) {
    return request<{
      referenceCode: string;
      status: EnquiryStatus;
      message: string;
    }>("/enquiries", { method: "POST", body: JSON.stringify(payload) });
  },
};

export const adminApi = {
  uploadImage(
    token: string,
    resource: "products" | "packages",
    file: File,
    onProgress: (progress: number) => void,
  ): Promise<ImageUploadResponse> {
    return new Promise((resolve, reject) => {
      const request = new XMLHttpRequest();
      request.open("POST", `${API_BASE}/admin/images/${resource}`);
      request.setRequestHeader("Accept", "application/json");
      request.setRequestHeader("Authorization", `Bearer ${token}`);
      request.timeout = 120_000;
      request.upload.addEventListener("progress", (event) => {
        if (event.lengthComputable) onProgress(Math.round((event.loaded / event.total) * 100));
      });
      request.addEventListener("load", () => {
        let body: (ImageUploadResponse & { message?: string; detail?: string }) | null = null;
        try {
          body = JSON.parse(request.responseText) as ImageUploadResponse & { message?: string; detail?: string };
        } catch {
          body = null;
        }
        if (request.status < 200 || request.status >= 300) {
          const message = body?.message ?? body?.detail ?? (request.status >= 500
            ? "The image service had a problem. Please try again shortly."
            : "The image couldn’t be uploaded. Please try again.");
          reject(new ApiError(message, request.status));
          return;
        }
        if (!body || typeof body.secureUrl !== "string" || !body.secureUrl.startsWith("https://")) {
          reject(new ApiError("The image service returned an invalid response.", 502));
          return;
        }
        onProgress(100);
        resolve(body);
      });
      request.addEventListener("error", () => {
        reject(new ApiError("We couldn’t reach the Crafttory service. Please try again.", 0));
      });
      request.addEventListener("timeout", () => {
        reject(new ApiError("The image upload took too long. Please try again.", 0));
      });
      const form = new FormData();
      form.append("file", file, file.name);
      request.send(form);
    });
  },
  login(email: string, password: string) {
    return request<AdminLoginResponse>(
      "/admin/auth/login",
      { method: "POST", body: JSON.stringify({ email, password }) },
    );
  },
  enquiries(token: string, page = 0, size = 20, status?: EnquiryStatus) {
    const params = new URLSearchParams({ page: String(page), size: String(size) });
    if (status) params.set("status", status);
    return request<PageResponse<EnquiryListItem>>(`/admin/enquiries?${params}`, {}, token);
  },
  enquiry(token: string, id: string) {
    return request<EnquiryDetail>(`/admin/enquiries/${encodeURIComponent(id)}`, {}, token);
  },
  updateStatus(token: string, id: string, status: EnquiryStatus) {
    return request<EnquiryDetail>(`/admin/enquiries/${encodeURIComponent(id)}/status`, {
      method: "PATCH",
      body: JSON.stringify({ status }),
    }, token);
  },
  updateNotes(token: string, id: string, notes: string) {
    return request<EnquiryDetail>(`/admin/enquiries/${encodeURIComponent(id)}/notes`, {
      method: "PATCH",
      body: JSON.stringify({ notes }),
    }, token);
  },
  categories(token: string) {
    return request<AdminCategory[]>("/admin/categories", {}, token);
  },
  createCategory(token: string, input: CategoryInput) {
    return request<AdminCategory>("/admin/categories", {
      method: "POST",
      body: JSON.stringify(input),
    }, token);
  },
  updateCategory(token: string, id: string, input: CategoryInput) {
    return request<AdminCategory>(`/admin/categories/${encodeURIComponent(id)}`, {
      method: "PUT",
      body: JSON.stringify(input),
    }, token);
  },
  products(token: string, page = 0, size = 100) {
    return request<PageResponse<AdminProduct>>(`/admin/products?page=${page}&size=${size}`, {}, token);
  },
  createProduct(token: string, input: ProductInput) {
    return request<AdminProduct>("/admin/products", {
      method: "POST",
      body: JSON.stringify(input),
    }, token);
  },
  updateProduct(token: string, id: string, input: ProductInput) {
    return request<AdminProduct>(`/admin/products/${encodeURIComponent(id)}`, {
      method: "PUT",
      body: JSON.stringify(input),
    }, token);
  },
  packages(token: string, page = 0, size = 100) {
    return request<PageResponse<AdminPackage>>(`/admin/packages?page=${page}&size=${size}`, {}, token);
  },
  createPackage(token: string, input: PackageInput) {
    return request<AdminPackage>("/admin/packages", {
      method: "POST",
      body: JSON.stringify(input),
    }, token);
  },
  updatePackage(token: string, id: string, input: PackageInput) {
    return request<AdminPackage>(`/admin/packages/${encodeURIComponent(id)}`, {
      method: "PUT",
      body: JSON.stringify(input),
    }, token);
  },
  storeSettings(token: string) {
    return request<AdminStoreSettings>("/admin/store-settings", {}, token);
  },
  updateStoreSettings(token: string, input: StoreSettingsInput) {
    return request<AdminStoreSettings>("/admin/store-settings", {
      method: "PUT",
      body: JSON.stringify(input),
    }, token);
  },
};

export const storeSettingsApi = {
  publicSettings() {
    return request<PublicStoreSettings>("/store-settings");
  },
};
