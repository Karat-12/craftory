"use client";

import { useCallback, useEffect, useState } from "react";
import { AdminGuard, AdminLayout, getAdminToken } from "@/components/admin-ui";
import { AdminImageUpload } from "@/components/admin-image-upload";
import { adminApi, ApiError } from "@/lib/api";
import type {
  AdminCategory,
  AdminProduct,
  CatalogueImportSummary,
  FulfilmentType,
  PersonalizationField,
  PersonalizationFieldType,
  ProductInput,
  ProductVariantInput,
} from "@/lib/contracts";

type Draft = ProductInput;
const blank: Draft = {
  categoryId: "", name: "", slug: "", sku: "", shortDescription: "", description: "",
  fulfilmentType: null, stockQuantity: null, leadTimeDays: null, featured: false,
  variants: [], personalizationFields: [],
  imageUrl: "", imageAlt: "", available: false, active: true,
};
const fulfilmentTypes: FulfilmentType[] = ["READY_STOCK", "MADE_TO_ORDER", "SUPPLIER_BASED"];
const personalizationTypes: PersonalizationFieldType[] = ["TEXT", "MESSAGE", "PHOTO", "COLOR", "OTHER"];

function optionalInteger(value: string) {
  if (!value.trim()) return null;
  const parsed = Number(value);
  return Number.isSafeInteger(parsed) && parsed >= 0 ? parsed : null;
}

function emptyVariant(): ProductVariantInput {
  return {
    id: crypto.randomUUID(), name: "", sku: "", fulfilmentType: null, available: false,
    stockQuantity: null, leadTimeDays: null, active: true,
  };
}

function emptyPersonalizationField(): PersonalizationField {
  return { key: "", label: "", type: "TEXT", required: false, options: [] };
}

function AdminProductsContent() {
  const [categories, setCategories] = useState<AdminCategory[]>([]);
  const [products, setProducts] = useState<AdminProduct[]>([]);
  const [draft, setDraft] = useState<Draft>(blank);
  const [editing, setEditing] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [importSummary, setImportSummary] = useState<CatalogueImportSummary | null>(null);
  const [importing, setImporting] = useState(false);

  const load = useCallback(async () => {
    const token = getAdminToken();
    if (!token) return;
    setError("");
    try {
      const [categoryRows, productPage] = await Promise.all([
        adminApi.categories(token),
        adminApi.products(token, 0, 100),
      ]);
      setCategories(categoryRows.filter((category) => category.productEligible !== false));
      setProducts(productPage.content);
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "Products couldn’t be loaded.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    const timer = window.setTimeout(() => { void load(); }, 0);
    return () => window.clearTimeout(timer);
  }, [load]);

  function edit(product: AdminProduct) {
    setEditing(product.id);
    setDraft({
      categoryId: product.categoryId, name: product.name, slug: product.slug, sku: product.sku ?? "",
      shortDescription: product.shortDescription ?? "", description: product.description ?? "",
      fulfilmentType: product.fulfilmentType,
      stockQuantity: product.stockQuantity,
      leadTimeDays: product.leadTimeDays,
      featured: product.featured,
      variants: product.variants.map((variant) => ({ ...variant, sku: variant.sku ?? "" })),
      personalizationFields: product.personalizationFields.map((field) => ({ ...field })),
      imageUrl: product.imageUrl ?? "", imageAlt: product.imageAlt ?? "",
      available: product.available, active: product.active,
    });
    setNotice("");
  }

  function reset() { setEditing(null); setDraft(blank); }

  async function importInitialCatalogue() {
    const token = getAdminToken();
    if (!token || !window.confirm("Import the configured 10 categories and 83 unavailable, unpriced products? Existing matching products will be preserved.")) return;
    setImporting(true);
    setError("");
    setNotice("");
    setImportSummary(null);
    try {
      const summary = await adminApi.importInitialCatalogue(token);
      setImportSummary(summary);
      if (summary.errors.length === 0) setNotice("Initial catalogue import completed.");
      await load();
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "The initial catalogue couldn’t be imported.");
    } finally {
      setImporting(false);
    }
  }

  function updateVariant(index: number, patch: Partial<ProductVariantInput>) {
    setDraft((current) => ({
      ...current,
      variants: current.variants.map((variant, variantIndex) =>
        variantIndex === index ? { ...variant, ...patch } : variant),
    }));
  }

  function updatePersonalizationField(index: number, patch: Partial<PersonalizationField>) {
    setDraft((current) => ({
      ...current,
      personalizationFields: current.personalizationFields.map((field, fieldIndex) =>
        fieldIndex === index ? { ...field, ...patch } : field),
    }));
  }

  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const token = getAdminToken();
    if (!token) return;
    if (draft.available && !draft.fulfilmentType
      && !draft.variants.some((variant) => variant.available && variant.fulfilmentType)) {
      setError("Configure fulfilment for the product or an available variant before making it available.");
      return;
    }
    setSaving(true);
    setError("");
    setNotice("");
    try {
      const input: ProductInput = {
        ...draft,
        name: draft.name.trim(),
        slug: draft.slug.trim(),
        sku: draft.sku.trim(),
        shortDescription: draft.shortDescription.trim(),
        description: draft.description.trim(),
        imageUrl: draft.imageUrl.trim(),
        imageAlt: draft.imageAlt.trim(),
        variants: draft.variants.map((variant) => ({
          ...variant,
          name: variant.name.trim(),
          sku: variant.sku.trim(),
        })),
        personalizationFields: draft.personalizationFields.map((field) => ({
          ...field,
          key: field.key.trim(),
          label: field.label.trim(),
          options: field.options.map((option) => option.trim()).filter(Boolean),
        })),
      };
      if (editing) await adminApi.updateProduct(token, editing, input);
      else await adminApi.createProduct(token, input);
      setNotice(editing ? "Product updated." : "Product created.");
      reset();
      await load();
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "The product couldn’t be saved.");
    } finally {
      setSaving(false);
    }
  }

  return <AdminGuard><AdminLayout>
    <div className="admin-greeting"><div><span className="eyebrow">Individual keepsakes</span><h1>Products.</h1><p>Configure fulfilment and availability before offering an item to customers.</p></div></div>
    {error && <div role="alert" className="form-error">{error}<button className="text-link" onClick={() => void load()}>Try again</button></div>}
    {notice && <p className="form-success" role="status">{notice}</p>}
    <section className="admin-detail-card catalogue-import-panel"><div><span className="eyebrow">One-time catalogue onboarding</span><h2>Initial products</h2><p>Imports the approved 83 products across 10 categories. Products remain unavailable, unpriced and without invented stock, fulfilment or images.</p></div><button className="button button-outline" type="button" disabled={importing} onClick={() => void importInitialCatalogue()}>{importing ? "Importing…" : "Import initial catalogue"}</button></section>
    {importSummary && <div className={importSummary.errors.length ? "form-error" : "form-success"} role={importSummary.errors.length ? "alert" : "status"}>{importSummary.errors.length ? importSummary.errors.join(" · ") : `Created ${importSummary.createdCategories} categories and ${importSummary.createdProducts} products; preserved ${importSummary.skippedCategories} categories and ${importSummary.skippedProducts} products.`}</div>}
    <div className="admin-manage-grid">
      <section className="admin-form-panel"><div className="admin-panel-heading"><div><span className="eyebrow">{editing ? "Refine this item" : "A new keepsake"}</span><h2>{editing ? "Edit product" : "Add product"}</h2></div></div>
        <form className="admin-form" onSubmit={(event) => void submit(event)}>
          <label className="field-label">Category<select required value={draft.categoryId} onChange={(event) => setDraft({ ...draft, categoryId: event.target.value })}><option value="">Choose a category</option>{categories.map((category) => <option key={category.id} value={category.id}>{category.name}{category.active ? "" : " · inactive"}</option>)}</select></label>
          <div className="admin-form-two"><label className="field-label">Name<input required maxLength={200} value={draft.name} onChange={(event) => setDraft({ ...draft, name: event.target.value })} /></label><label className="field-label">URL slug<input required maxLength={220} value={draft.slug} onChange={(event) => setDraft({ ...draft, slug: event.target.value })} /></label></div>
          <label className="field-label">SKU, if assigned<input maxLength={100} value={draft.sku} onChange={(event) => setDraft({ ...draft, sku: event.target.value })} /></label>
          <div className="admin-form-two">
            <label className="field-label">Fulfilment type<select value={draft.fulfilmentType ?? ""} onChange={(event) => setDraft({ ...draft, fulfilmentType: (event.target.value || null) as FulfilmentType | null })}><option value="">Not configured</option>{fulfilmentTypes.map((value) => <option key={value} value={value}>{value.replaceAll("_", " ")}</option>)}</select></label>
            <label className="field-label">Lead time in days, if known<input type="number" min={0} step={1} value={draft.leadTimeDays ?? ""} onChange={(event) => setDraft({ ...draft, leadTimeDays: optionalInteger(event.target.value) })} /></label>
          </div>
          <label className="field-label">Stock quantity, if applicable<input type="number" min={0} step={1} value={draft.stockQuantity ?? ""} onChange={(event) => setDraft({ ...draft, stockQuantity: optionalInteger(event.target.value) })} /></label>
          <label className="field-label">Short description<input maxLength={500} value={draft.shortDescription} onChange={(event) => setDraft({ ...draft, shortDescription: event.target.value })} /></label>
          <label className="field-label">Full description<textarea rows={4} maxLength={10000} value={draft.description} onChange={(event) => setDraft({ ...draft, description: event.target.value })} /></label>
          <AdminImageUpload resource="products" imageUrl={draft.imageUrl} imageAlt={draft.imageAlt} onImageUrlChange={(imageUrl) => setDraft({ ...draft, imageUrl })} />
          <label className="field-label">Image alt text<input maxLength={500} value={draft.imageAlt} onChange={(event) => setDraft({ ...draft, imageAlt: event.target.value })} /></label>
          <div className="package-components-heading"><div><span className="eyebrow">Product options</span><h3>Variants</h3></div><button type="button" className="button button-outline" onClick={() => setDraft((current) => ({ ...current, variants: [...current.variants, emptyVariant()] }))}>+ Add variant</button></div>
          {!draft.variants.length && <p className="admin-help">Leave this empty unless the studio has confirmed sellable variants.</p>}
          {draft.variants.map((variant, index) => <fieldset className="component-editor" key={`variant-${index}`}><legend>Variant {index + 1}</legend>
            <div className="admin-form-two"><label className="field-label">Variant name<input required maxLength={160} value={variant.name} onChange={(event) => updateVariant(index, { name: event.target.value })} /></label><label className="field-label">SKU, if assigned<input maxLength={100} value={variant.sku} onChange={(event) => updateVariant(index, { sku: event.target.value })} /></label></div>
            <div className="admin-form-two"><label className="field-label">Fulfilment type<select value={variant.fulfilmentType ?? ""} onChange={(event) => updateVariant(index, { fulfilmentType: (event.target.value || null) as FulfilmentType | null })}><option value="">Use product setting / not configured</option>{fulfilmentTypes.map((value) => <option key={value} value={value}>{value.replaceAll("_", " ")}</option>)}</select></label><label className="field-label">Lead time in days<input type="number" min={0} step={1} value={variant.leadTimeDays ?? ""} onChange={(event) => updateVariant(index, { leadTimeDays: optionalInteger(event.target.value) })} /></label></div>
            <label className="field-label">Stock quantity, if applicable<input type="number" min={0} step={1} value={variant.stockQuantity ?? ""} onChange={(event) => updateVariant(index, { stockQuantity: optionalInteger(event.target.value) })} /></label>
            <div className="admin-check-row"><label className="admin-checkbox"><input type="checkbox" checked={variant.available} onChange={(event) => updateVariant(index, { available: event.target.checked })} /> Available</label><label className="admin-checkbox"><input type="checkbox" checked={variant.active} onChange={(event) => updateVariant(index, { active: event.target.checked })} /> Active</label><button type="button" className="text-link" onClick={() => setDraft((current) => ({ ...current, variants: current.variants.filter((_, variantIndex) => variantIndex !== index) }))}>Remove variant</button></div>
          </fieldset>)}
          <div className="package-components-heading"><div><span className="eyebrow">Configured by the studio</span><h3>Personalization fields</h3></div><button type="button" className="button button-outline" onClick={() => setDraft((current) => ({ ...current, personalizationFields: [...current.personalizationFields, emptyPersonalizationField()] }))}>+ Add field</button></div>
          {draft.personalizationFields.map((field, index) => <fieldset className="component-editor" key={`personalization-${index}`}><legend>Personalization field {index + 1}</legend>
            <div className="admin-form-two"><label className="field-label">Field key<input required maxLength={80} value={field.key} onChange={(event) => updatePersonalizationField(index, { key: event.target.value })} /></label><label className="field-label">Customer label<input required maxLength={160} value={field.label} onChange={(event) => updatePersonalizationField(index, { label: event.target.value })} /></label></div>
            <label className="field-label">Input type<select value={field.type} onChange={(event) => updatePersonalizationField(index, { type: event.target.value as PersonalizationFieldType })}>{personalizationTypes.map((value) => <option key={value} value={value}>{value}</option>)}</select></label>
            {(field.type === "COLOR" || field.type === "OTHER") && <label className="field-label">Choices, comma separated<input value={field.options.join(", ")} onChange={(event) => updatePersonalizationField(index, { options: event.target.value.split(",") })} /></label>}
            <div className="admin-check-row"><label className="admin-checkbox"><input type="checkbox" checked={field.required} onChange={(event) => updatePersonalizationField(index, { required: event.target.checked })} /> Required</label><button type="button" className="text-link" onClick={() => setDraft((current) => ({ ...current, personalizationFields: current.personalizationFields.filter((_, fieldIndex) => fieldIndex !== index) }))}>Remove field</button></div>
          </fieldset>)}
          <div className="admin-check-row"><label className="admin-checkbox"><input type="checkbox" checked={draft.available} disabled={!draft.fulfilmentType && !draft.variants.some((variant) => variant.fulfilmentType)} onChange={(event) => setDraft({ ...draft, available: event.target.checked })} /> Available</label><label className="admin-checkbox"><input type="checkbox" checked={draft.active} onChange={(event) => setDraft({ ...draft, active: event.target.checked })} /> Active</label><label className="admin-checkbox"><input type="checkbox" checked={draft.featured} onChange={(event) => setDraft({ ...draft, featured: event.target.checked })} /> Featured</label></div>
          <div className="admin-form-actions"><button className="button button-dark" disabled={saving || categories.length === 0}>{saving ? "Saving…" : editing ? "Save product" : "Create product"}</button>{editing && <button className="button button-outline" type="button" onClick={reset}>Cancel</button>}</div>
          {categories.length === 0 && <p className="admin-help">Create a category before adding products.</p>}
        </form>
      </section>
      <section className="admin-table-panel"><div className="admin-panel-heading"><div><span className="eyebrow">Individual catalogue items</span><h2>All products</h2></div><span className="admin-count">{products.length} total</span></div>
        {loading ? <div className="admin-empty">Gathering products…</div> : products.length ? <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Product</th><th>Category</th><th>SKU</th><th>State</th><th></th></tr></thead><tbody>{products.map((product) => <tr key={product.id}><td><strong>{product.name}</strong><small>/{product.slug}</small></td><td>{product.categoryName ?? "—"}</td><td>{product.sku || "Not set"}</td><td><span className={`catalogue-state ${product.active && product.available ? "is-active" : ""}`}>{!product.active ? "Inactive" : product.available ? "Available" : "Unavailable"}</span></td><td><button className="text-link" onClick={() => edit(product)}>Edit</button></td></tr>)}</tbody></table></div> : <div className="admin-empty">No products yet. Add a product to build the catalogue.</div>}
      </section>
    </div>
  </AdminLayout></AdminGuard>;
}

export default function AdminProductsPage() { return <AdminProductsContent />; }
