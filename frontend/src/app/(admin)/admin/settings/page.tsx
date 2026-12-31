"use client";

import { useCallback, useEffect, useState } from "react";
import { AdminGuard, AdminLayout, getAdminToken } from "@/components/admin-ui";
import { adminApi, ApiError } from "@/lib/api";
import type { AdminStoreSettings, StoreSettingsInput } from "@/lib/contracts";

type Draft = {
  displayName: string;
  contactEmail: string;
  contactPhone: string;
  instagramUrl: string;
  facebookUrl: string;
  websiteUrl: string;
};
const blank: Draft = { displayName: "", contactEmail: "", contactPhone: "", instagramUrl: "", facebookUrl: "", websiteUrl: "" };

function StoreSettingsContent() {
  const [record, setRecord] = useState<AdminStoreSettings | null>(null);
  const [draft, setDraft] = useState<Draft>(blank);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  const load = useCallback(async () => {
    const token = getAdminToken();
    if (!token) return;
    setError("");
    try {
      const settings = await adminApi.storeSettings(token);
      setRecord(settings);
      setDraft({
        displayName: settings.displayName,
        contactEmail: settings.contactEmail,
        contactPhone: settings.contactPhone ?? "",
        instagramUrl: settings.instagramUrl ?? "",
        facebookUrl: settings.facebookUrl ?? "",
        websiteUrl: settings.websiteUrl ?? "",
      });
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "Store settings couldn’t be loaded.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    const timer = window.setTimeout(() => { void load(); }, 0);
    return () => window.clearTimeout(timer);
  }, [load]);

  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const token = getAdminToken();
    if (!token) return;
    setSaving(true);
    setError("");
    setNotice("");
    try {
      const input: StoreSettingsInput = {
        displayName: draft.displayName.trim(),
        contactEmail: draft.contactEmail.trim(),
        contactPhone: draft.contactPhone.trim() || null,
        instagramUrl: draft.instagramUrl.trim() || null,
        facebookUrl: draft.facebookUrl.trim() || null,
        websiteUrl: draft.websiteUrl.trim() || null,
      };
      const updated = await adminApi.updateStoreSettings(token, input);
      setRecord(updated);
      setNotice("Store settings saved. Public pages will use these details.");
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "Store settings couldn’t be saved.");
    } finally {
      setSaving(false);
    }
  }

  return <AdminGuard><AdminLayout>
    <div className="admin-greeting"><div><span className="eyebrow">Your public presence</span><h1>Store settings.</h1><p>Keep Crafttory’s public contact and social details in one place.</p></div></div>
    {error && <div role="alert" className="form-error">{error}<button className="text-link" onClick={() => void load()}>Try again</button></div>}
    {notice && <p className="form-success" role="status">{notice}</p>}
    <section className="admin-form-panel settings-panel">
      <div className="admin-panel-heading"><div><span className="eyebrow">Public store details</span><h2>Contact & links</h2></div></div>
      {loading ? <div className="admin-empty">Loading store settings…</div> : <form className="admin-form settings-form" onSubmit={(event) => void submit(event)}>
        <label className="field-label">Store display name<input required maxLength={160} value={draft.displayName} onChange={(event) => setDraft({ ...draft, displayName: event.target.value })} /></label>
        <div className="admin-form-two"><label className="field-label">Contact email<input required type="email" maxLength={320} value={draft.contactEmail} onChange={(event) => setDraft({ ...draft, contactEmail: event.target.value })} /></label><label className="field-label">Contact phone<input maxLength={40} value={draft.contactPhone} onChange={(event) => setDraft({ ...draft, contactPhone: event.target.value })} /></label></div>
        <label className="field-label">Instagram URL<input type="url" maxLength={2048} value={draft.instagramUrl} onChange={(event) => setDraft({ ...draft, instagramUrl: event.target.value })} placeholder="https://instagram.com/…" /></label>
        <label className="field-label">Facebook URL<input type="url" maxLength={2048} value={draft.facebookUrl} onChange={(event) => setDraft({ ...draft, facebookUrl: event.target.value })} placeholder="https://facebook.com/…" /></label>
        <label className="field-label">Website URL<input type="url" maxLength={2048} value={draft.websiteUrl} onChange={(event) => setDraft({ ...draft, websiteUrl: event.target.value })} placeholder="https://…" /></label>
        <div className="admin-form-actions"><button className="button button-dark" disabled={saving || !record}>{saving ? "Saving…" : "Save store settings"}</button>{record && <small className="admin-help">Last updated {new Date(record.updatedAt).toLocaleString("en-IN")}</small>}</div>
      </form>}
    </section>
  </AdminLayout></AdminGuard>;
}

export default function AdminSettingsPage() { return <StoreSettingsContent />; }
