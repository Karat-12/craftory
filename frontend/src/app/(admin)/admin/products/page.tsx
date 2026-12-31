"use client";

import { useCallback, useEffect, useState } from "react";
import { AdminGuard, AdminLayout, getAdminToken } from "@/components/admin-ui";
import { AdminImageUpload } from "@/components/admin-image-upload";
import { adminApi, ApiError } from "@/lib/api";
import type { AdminCategory, AdminProduct, ProductInput } from "@/lib/contracts";

type Draft = Omit<ProductInput, "price"> & { price: string };
const blank: Draft = {
  categoryId: "", name: "", slug: "", shortDescription: "", description: "",
  pricingMode: "FIXED", price: "", imageUrl: "", imageAlt: "", available: true, active: true,
};

function AdminProductsContent() {
  const [categories, setCategories] = useState<AdminCategory[]>([]);
  const [products, setProducts] = useState<AdminProduct[]>([]);
  const [draft, setDraft] = useState<Draft>(blank);
  const [editing, setEditing] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  const load = useCallback(async () => {
    const token = getAdminToken();
    if (!token) return;
    setError("");
    try {
      const [categoryRows, productPage] = await Promise.all([
        adminApi.categories(token),
        adminApi.products(token, 0, 100),
      ]);
      setCategories(categoryRows);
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
      categoryId: product.categoryId, name: product.name, slug: product.slug,
      shortDescription: product.shortDescription ?? "", description: product.description ?? "",
      pricingMode: product.pricingMode, price: product.price == null ? "" : String(product.price),
      imageUrl: product.imageUrl ?? "", imageAlt: product.imageAlt ?? "",
      available: product.available, active: product.active,
    });
    setNotice("");
  }

  function reset() { setEditing(null); setDraft(blank); }

  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const token = getAdminToken();
    if (!token) return;
    setSaving(true);
    setError("");
    setNotice("");
    try {
      const input: ProductInput = {
        ...draft,
        name: draft.name.trim(),
        slug: draft.slug.trim(),
        shortDescription: draft.shortDescription.trim(),
        description: draft.description.trim(),
        imageUrl: draft.imageUrl.trim(),
        imageAlt: draft.imageAlt.trim(),
        price: draft.pricingMode === "FIXED" ? Number(draft.price) : null,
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

  const currency = (price: number | null) => price == null ? "Quote only" : new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR", maximumFractionDigits: 2 }).format(price);

  return <AdminGuard><AdminLayout>
    <div className="admin-greeting"><div><span className="eyebrow">Individual keepsakes</span><h1>Products.</h1><p>Shape each catalogue item with clear pricing and availability.</p></div></div>
    {error && <div role="alert" className="form-error">{error}<button className="text-link" onClick={() => void load()}>Try again</button></div>}
    {notice && <p className="form-success" role="status">{notice}</p>}
    <div className="admin-manage-grid">
      <section className="admin-form-panel"><div className="admin-panel-heading"><div><span className="eyebrow">{editing ? "Refine this item" : "A new keepsake"}</span><h2>{editing ? "Edit product" : "Add product"}</h2></div></div>
        <form className="admin-form" onSubmit={(event) => void submit(event)}>
          <label className="field-label">Category<select required value={draft.categoryId} onChange={(event) => setDraft({ ...draft, categoryId: event.target.value })}><option value="">Choose a category</option>{categories.map((category) => <option key={category.id} value={category.id}>{category.name}{category.active ? "" : " · inactive"}</option>)}</select></label>
          <div className="admin-form-two"><label className="field-label">Name<input required maxLength={200} value={draft.name} onChange={(event) => setDraft({ ...draft, name: event.target.value })} /></label><label className="field-label">URL slug<input required maxLength={220} value={draft.slug} onChange={(event) => setDraft({ ...draft, slug: event.target.value })} /></label></div>
          <label className="field-label">Short description<input maxLength={500} value={draft.shortDescription} onChange={(event) => setDraft({ ...draft, shortDescription: event.target.value })} /></label>
          <label className="field-label">Full description<textarea rows={4} maxLength={10000} value={draft.description} onChange={(event) => setDraft({ ...draft, description: event.target.value })} /></label>
          <div className="admin-form-two"><label className="field-label">Pricing mode<select value={draft.pricingMode} onChange={(event) => setDraft({ ...draft, pricingMode: event.target.value as Draft["pricingMode"], price: "" })}><option value="FIXED">Fixed price</option><option value="QUOTE_ONLY">Quote only</option></select></label>{draft.pricingMode === "FIXED" && <label className="field-label">Price (INR)<input required type="number" min="0" step="0.01" value={draft.price} onChange={(event) => setDraft({ ...draft, price: event.target.value })} /></label>}</div>
          <AdminImageUpload resource="products" imageUrl={draft.imageUrl} imageAlt={draft.imageAlt} onImageUrlChange={(imageUrl) => setDraft({ ...draft, imageUrl })} />
          <label className="field-label">Image alt text<input maxLength={500} value={draft.imageAlt} onChange={(event) => setDraft({ ...draft, imageAlt: event.target.value })} /></label>
          <div className="admin-check-row"><label className="admin-checkbox"><input type="checkbox" checked={draft.available} onChange={(event) => setDraft({ ...draft, available: event.target.checked })} /> Available</label><label className="admin-checkbox"><input type="checkbox" checked={draft.active} onChange={(event) => setDraft({ ...draft, active: event.target.checked })} /> Active</label></div>
          <div className="admin-form-actions"><button className="button button-dark" disabled={saving || categories.length === 0}>{saving ? "Saving…" : editing ? "Save product" : "Create product"}</button>{editing && <button className="button button-outline" type="button" onClick={reset}>Cancel</button>}</div>
          {categories.length === 0 && <p className="admin-help">Create a category before adding products.</p>}
        </form>
      </section>
      <section className="admin-table-panel"><div className="admin-panel-heading"><div><span className="eyebrow">Individual catalogue items</span><h2>All products</h2></div><span className="admin-count">{products.length} total</span></div>
        {loading ? <div className="admin-empty">Gathering products…</div> : products.length ? <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Product</th><th>Category</th><th>Price</th><th>State</th><th></th></tr></thead><tbody>{products.map((product) => <tr key={product.id}><td><strong>{product.name}</strong><small>/{product.slug}</small></td><td>{product.categoryName ?? "—"}</td><td>{currency(product.price)}</td><td><span className={`catalogue-state ${product.active && product.available ? "is-active" : ""}`}>{!product.active ? "Inactive" : product.available ? "Available" : "Unavailable"}</span></td><td><button className="text-link" onClick={() => edit(product)}>Edit</button></td></tr>)}</tbody></table></div> : <div className="admin-empty">No products yet. Add a product to build the catalogue.</div>}
      </section>
    </div>
  </AdminLayout></AdminGuard>;
}

export default function AdminProductsPage() { return <AdminProductsContent />; }
