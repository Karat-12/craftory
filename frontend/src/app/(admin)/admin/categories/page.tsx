"use client";

import { useCallback, useEffect, useState } from "react";
import { AdminGuard, AdminLayout, getAdminToken } from "@/components/admin-ui";
import { adminApi, ApiError } from "@/lib/api";
import type { AdminCategory, CategoryInput } from "@/lib/contracts";

type Draft = CategoryInput;
const blank: Draft = { name: "", slug: "", description: "", active: true, displayOrder: 0 };

function CategoriesPageContent() {
  const [categories, setCategories] = useState<AdminCategory[]>([]);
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
      setCategories(await adminApi.categories(token));
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "Categories couldn’t be loaded.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    const timer = window.setTimeout(() => { void load(); }, 0);
    return () => window.clearTimeout(timer);
  }, [load]);

  function edit(category: AdminCategory) {
    setEditing(category.id);
    setDraft({
      name: category.name,
      slug: category.slug ?? "",
      description: category.description ?? "",
      active: category.active,
      displayOrder: category.displayOrder,
    });
    setNotice("");
  }

  function reset() {
    setEditing(null);
    setDraft(blank);
  }

  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const token = getAdminToken();
    if (!token) return;
    setSaving(true);
    setError("");
    setNotice("");
    try {
      const input = { ...draft, name: draft.name.trim(), slug: draft.slug.trim(), description: draft.description.trim() };
      if (editing) await adminApi.updateCategory(token, editing, input);
      else await adminApi.createCategory(token, input);
      setNotice(editing ? "Category updated." : "Category created.");
      reset();
      await load();
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "The category couldn’t be saved.");
    } finally {
      setSaving(false);
    }
  }

  return <AdminGuard><AdminLayout>
    <div className="admin-greeting"><div><span className="eyebrow">Catalogue foundations</span><h1>Categories.</h1><p>Organise the ways customers discover thoughtful gifts.</p></div></div>
    {error && <div role="alert" className="form-error">{error}<button className="text-link" onClick={() => void load()}>Try again</button></div>}
    {notice && <p className="form-success" role="status">{notice}</p>}
    <div className="admin-manage-grid">
      <section className="admin-form-panel">
        <div className="admin-panel-heading"><div><span className="eyebrow">{editing ? "Refine a collection" : "A new collection"}</span><h2>{editing ? "Edit category" : "Add category"}</h2></div></div>
        <form className="admin-form" onSubmit={(event) => void submit(event)}>
          <label className="field-label">Name<input required maxLength={160} value={draft.name} onChange={(event) => setDraft({ ...draft, name: event.target.value })} /></label>
          <label className="field-label">URL slug<input required maxLength={180} value={draft.slug} onChange={(event) => setDraft({ ...draft, slug: event.target.value })} placeholder="e.g. thoughtful-keepsakes" /></label>
          <label className="field-label">Description<textarea maxLength={10000} rows={4} value={draft.description} onChange={(event) => setDraft({ ...draft, description: event.target.value })} /></label>
          <label className="field-label">Display order<input type="number" min={0} required value={draft.displayOrder} onChange={(event) => setDraft({ ...draft, displayOrder: Number(event.target.value) })} /></label>
          <label className="admin-checkbox"><input type="checkbox" checked={draft.active} onChange={(event) => setDraft({ ...draft, active: event.target.checked })} /> Active in the public catalogue</label>
          <div className="admin-form-actions"><button className="button button-dark" disabled={saving}>{saving ? "Saving…" : editing ? "Save category" : "Create category"}</button>{editing && <button className="button button-outline" type="button" onClick={reset}>Cancel</button>}</div>
        </form>
      </section>
      <section className="admin-table-panel">
        <div className="admin-panel-heading"><div><span className="eyebrow">Your catalogue</span><h2>All categories</h2></div><span className="admin-count">{categories.length} total</span></div>
        {loading ? <div className="admin-empty">Gathering categories…</div> : categories.length ? <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Order</th><th>Category</th><th>Visibility</th><th></th></tr></thead><tbody>{categories.map((category) => <tr key={category.id}><td>{category.displayOrder}</td><td><strong>{category.name}</strong><small>/{category.slug}{category.productEligible === false ? " · legacy package tier" : ""}</small></td><td><span className={`catalogue-state ${category.active ? "is-active" : ""}`}>{category.active ? "Active" : "Inactive"}</span></td><td>{category.productEligible === false ? <span className="admin-help">Reserved</span> : <button className="text-link" onClick={() => edit(category)}>Edit</button>}</td></tr>)}</tbody></table></div> : <div className="admin-empty">No categories yet. Add the first collection to get started.</div>}
      </section>
    </div>
  </AdminLayout></AdminGuard>;
}

export default function AdminCategoriesPage() { return <CategoriesPageContent />; }
