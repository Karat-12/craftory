"use client";

import { useCallback, useEffect, useState } from "react";
import { AdminGuard, AdminLayout, getAdminToken } from "@/components/admin-ui";
import { AdminImageUpload } from "@/components/admin-image-upload";
import { adminApi, ApiError } from "@/lib/api";
import type { AdminCategory, AdminPackage, AdminProduct, PackageInput } from "@/lib/contracts";

type ComponentDraft = {
  type: "PRODUCT" | "CUSTOM";
  productId: string;
  name: string;
  description: string;
  customizationDetails: string;
  quantity: number;
  displayOrder: number;
};
type Draft = Omit<PackageInput, "price" | "components"> & {
  price: string;
  components: ComponentDraft[];
};
const blank: Draft = {
  categoryId: "", name: "", slug: "", shortDescription: "", description: "",
  pricingMode: "FIXED", price: "", imageUrl: "", imageAlt: "",
  available: true, active: true, featured: false, components: [],
};
const emptyComponent = (type: ComponentDraft["type"], displayOrder: number): ComponentDraft => ({
  type, productId: "", name: "", description: "", customizationDetails: "",
  quantity: 1, displayOrder,
});

function AdminPackagesContent() {
  const [categories, setCategories] = useState<AdminCategory[]>([]);
  const [products, setProducts] = useState<AdminProduct[]>([]);
  const [packages, setPackages] = useState<AdminPackage[]>([]);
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
      const [categoryRows, productPage, packagePage] = await Promise.all([
        adminApi.categories(token),
        adminApi.products(token, 0, 100),
        adminApi.packages(token, 0, 100),
      ]);
      setCategories(categoryRows);
      setProducts(productPage.content);
      setPackages(packagePage.content);
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "Gift packages couldn’t be loaded.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    const timer = window.setTimeout(() => { void load(); }, 0);
    return () => window.clearTimeout(timer);
  }, [load]);

  function edit(giftPackage: AdminPackage) {
    setEditing(giftPackage.id);
    setDraft({
      categoryId: giftPackage.categoryId,
      name: giftPackage.name,
      slug: giftPackage.slug,
      shortDescription: giftPackage.shortDescription ?? "",
      description: giftPackage.description ?? "",
      pricingMode: giftPackage.pricingMode,
      price: giftPackage.price == null ? "" : String(giftPackage.price),
      imageUrl: giftPackage.imageUrl ?? "",
      imageAlt: giftPackage.imageAlt ?? "",
      available: giftPackage.available,
      active: giftPackage.active,
      featured: giftPackage.featured,
      components: [...giftPackage.components]
        .sort((a, b) => a.displayOrder - b.displayOrder)
        .map((component) => ({
          type: component.type,
          productId: component.productId ?? "",
          name: component.type === "CUSTOM" ? component.name : "",
          description: component.description ?? "",
          customizationDetails: component.customizationDetails ?? "",
          quantity: component.quantity,
          displayOrder: component.displayOrder,
        })),
    });
    setNotice("");
  }

  function reset() { setEditing(null); setDraft(blank); }

  function updateComponent(index: number, patch: Partial<ComponentDraft>) {
    setDraft((current) => ({
      ...current,
      components: current.components.map((component, componentIndex) =>
        componentIndex === index ? { ...component, ...patch } : component),
    }));
  }

  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const token = getAdminToken();
    if (!token) return;
    setSaving(true);
    setError("");
    setNotice("");
    try {
      const input: PackageInput = {
        ...draft,
        name: draft.name.trim(),
        slug: draft.slug.trim(),
        shortDescription: draft.shortDescription.trim(),
        description: draft.description.trim(),
        imageUrl: draft.imageUrl.trim(),
        imageAlt: draft.imageAlt.trim(),
        price: draft.pricingMode === "FIXED" ? Number(draft.price) : null,
        components: draft.components.map((component) => ({
          type: component.type,
          ...(component.type === "PRODUCT"
            ? { productId: component.productId }
            : { name: component.name.trim() }),
          description: component.description.trim(),
          customizationDetails: component.customizationDetails.trim(),
          quantity: Number(component.quantity),
          displayOrder: Number(component.displayOrder),
        })),
      };
      if (editing) await adminApi.updatePackage(token, editing, input);
      else await adminApi.createPackage(token, input);
      setNotice(editing ? "Gift package updated." : "Gift package created.");
      reset();
      await load();
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "The gift package couldn’t be saved.");
    } finally {
      setSaving(false);
    }
  }

  const currency = (price: number | null) => price == null ? "Quote only" : new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR", maximumFractionDigits: 2 }).format(price);

  return <AdminGuard><AdminLayout>
    <div className="admin-greeting"><div><span className="eyebrow">Curated with intention</span><h1>Gift packages.</h1><p>Bring catalogue pieces and bespoke components together in one considered offering.</p></div></div>
    {error && <div role="alert" className="form-error">{error}<button className="text-link" onClick={() => void load()}>Try again</button></div>}
    {notice && <p className="form-success" role="status">{notice}</p>}
    <div className="admin-manage-grid package-manage-grid">
      <section className="admin-form-panel"><div className="admin-panel-heading"><div><span className="eyebrow">{editing ? "Refine this offering" : "A considered collection"}</span><h2>{editing ? "Edit package" : "Add package"}</h2></div></div>
        <form className="admin-form" onSubmit={(event) => void submit(event)}>
          <label className="field-label">Category<select required value={draft.categoryId} onChange={(event) => setDraft({ ...draft, categoryId: event.target.value })}><option value="">Choose a category</option>{categories.map((category) => <option key={category.id} value={category.id}>{category.name}{category.active ? "" : " · inactive"}</option>)}</select></label>
          <div className="admin-form-two"><label className="field-label">Name<input required maxLength={200} value={draft.name} onChange={(event) => setDraft({ ...draft, name: event.target.value })} /></label><label className="field-label">URL slug<input required maxLength={220} value={draft.slug} onChange={(event) => setDraft({ ...draft, slug: event.target.value })} /></label></div>
          <label className="field-label">Short description<input maxLength={500} value={draft.shortDescription} onChange={(event) => setDraft({ ...draft, shortDescription: event.target.value })} /></label>
          <label className="field-label">Full description<textarea rows={4} maxLength={10000} value={draft.description} onChange={(event) => setDraft({ ...draft, description: event.target.value })} /></label>
          <div className="admin-form-two"><label className="field-label">Pricing mode<select value={draft.pricingMode} onChange={(event) => setDraft({ ...draft, pricingMode: event.target.value as Draft["pricingMode"], price: "" })}><option value="FIXED">Fixed price</option><option value="QUOTE_ONLY">Quote only</option></select></label>{draft.pricingMode === "FIXED" && <label className="field-label">Price (INR)<input required type="number" min="0" step="0.01" value={draft.price} onChange={(event) => setDraft({ ...draft, price: event.target.value })} /></label>}</div>
          <AdminImageUpload resource="packages" imageUrl={draft.imageUrl} imageAlt={draft.imageAlt} onImageUrlChange={(imageUrl) => setDraft({ ...draft, imageUrl })} />
          <label className="field-label">Image alt text<input maxLength={500} value={draft.imageAlt} onChange={(event) => setDraft({ ...draft, imageAlt: event.target.value })} /></label>
          <div className="admin-check-row"><label className="admin-checkbox"><input type="checkbox" checked={draft.available} onChange={(event) => setDraft({ ...draft, available: event.target.checked })} /> Available</label><label className="admin-checkbox"><input type="checkbox" checked={draft.active} onChange={(event) => setDraft({ ...draft, active: event.target.checked })} /> Active</label><label className="admin-checkbox"><input type="checkbox" checked={draft.featured} onChange={(event) => setDraft({ ...draft, featured: event.target.checked })} /> Featured</label></div>
          <div className="package-components-heading"><div><span className="eyebrow">The thoughtful details</span><h3>Package contents</h3></div><div className="admin-component-add"><button type="button" className="button button-outline" onClick={() => setDraft((current) => ({ ...current, components: [...current.components, emptyComponent("PRODUCT", current.components.length)] }))}>+ Product</button><button type="button" className="button button-outline" onClick={() => setDraft((current) => ({ ...current, components: [...current.components, emptyComponent("CUSTOM", current.components.length)] }))}>+ Custom component</button></div></div>
          {!draft.components.length && <p className="admin-help">Add at least one product or custom component to the package.</p>}
          {draft.components.map((component, index) => <fieldset className="component-editor" key={`component-${index}`}><legend>Component {index + 1}</legend>
            <div className="component-editor-heading"><span className="eyebrow">{component.type === "PRODUCT" ? "Catalogue product" : "Bespoke component"}</span><button type="button" className="text-link" onClick={() => setDraft((current) => ({ ...current, components: current.components.filter((_, itemIndex) => itemIndex !== index).map((item, order) => ({ ...item, displayOrder: order })) }))}>Remove</button></div>
            {component.type === "PRODUCT" ? <label className="field-label">Product<select required value={component.productId} onChange={(event) => updateComponent(index, { productId: event.target.value })}><option value="">Choose a product</option>{products.map((product) => <option key={product.id} value={product.id}>{product.name}{product.active && product.available ? "" : " · unavailable"}</option>)}</select></label> : <label className="field-label">Component name<input required maxLength={200} value={component.name} onChange={(event) => updateComponent(index, { name: event.target.value })} placeholder="e.g. Handwritten card" /></label>}
            <div className="admin-form-two"><label className="field-label">Quantity<input type="number" min={1} required value={component.quantity} onChange={(event) => updateComponent(index, { quantity: Number(event.target.value) })} /></label><label className="field-label">Display order<input type="number" min={0} required value={component.displayOrder} onChange={(event) => updateComponent(index, { displayOrder: Number(event.target.value) })} /></label></div>
            <label className="field-label">Component description<textarea rows={2} maxLength={10000} value={component.description} onChange={(event) => updateComponent(index, { description: event.target.value })} /></label>
            <label className="field-label">Customization details<textarea rows={2} maxLength={10000} value={component.customizationDetails} onChange={(event) => updateComponent(index, { customizationDetails: event.target.value })} placeholder="Optional personalization or finish details" /></label>
          </fieldset>)}
          <div className="admin-form-actions"><button className="button button-dark" disabled={saving || categories.length === 0 || !draft.components.length}>{saving ? "Saving…" : editing ? "Save package" : "Create package"}</button>{editing && <button className="button button-outline" type="button" onClick={reset}>Cancel</button>}</div>
          {categories.length === 0 && <p className="admin-help">Create a category before adding packages.</p>}
        </form>
      </section>
      <section className="admin-table-panel"><div className="admin-panel-heading"><div><span className="eyebrow">Curated offerings</span><h2>All packages</h2></div><span className="admin-count">{packages.length} total</span></div>
        {loading ? <div className="admin-empty">Gathering packages…</div> : packages.length ? <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Package</th><th>Contents</th><th>Price</th><th>New enquiries</th><th></th></tr></thead><tbody>{packages.map((giftPackage) => <tr key={giftPackage.id}><td><strong>{giftPackage.name}</strong><small>/{giftPackage.slug} · {giftPackage.categoryName ?? "—"}</small></td><td>{giftPackage.components.length} components</td><td>{currency(giftPackage.price)}</td><td><span className={`catalogue-state ${giftPackage.eligibleForEnquiry ? "is-active" : ""}`}>{giftPackage.eligibleForEnquiry ? "Available" : "Unavailable"}</span></td><td><button className="text-link" onClick={() => edit(giftPackage)}>Edit</button></td></tr>)}</tbody></table></div> : <div className="admin-empty">No gift packages yet. Create a curated offering to get started.</div>}
      </section>
    </div>
  </AdminLayout></AdminGuard>;
}

export default function AdminPackagesPage() { return <AdminPackagesContent />; }
