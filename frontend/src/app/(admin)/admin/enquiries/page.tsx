"use client";

import Link from "next/link";
import { ArrowLeft, ArrowRight, ArrowUpRight } from "lucide-react";
import { useCallback, useEffect, useState } from "react";
import { AdminGuard, AdminLayout, getAdminToken, StatusTag } from "@/components/admin-ui";
import { adminApi, ApiError } from "@/lib/api";
import type { EnquiryListItem, EnquiryStatus } from "@/lib/contracts";

const statuses: Array<EnquiryStatus | ""> = [
  "", "NEW", "CONTACTED", "QUOTATION_PREPARED", "AWAITING_CUSTOMER_CONFIRMATION",
  "CONFIRMED", "IN_PROGRESS", "COMPLETED", "CANCELLED",
];

function EnquiriesList() {
  const [items, setItems] = useState<EnquiryListItem[]>([]);
  const [page, setPage] = useState(0);
  const [pages, setPages] = useState(1);
  const [status, setStatus] = useState<EnquiryStatus | "">("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const load = useCallback(async () => {
    const token = getAdminToken();
    if (!token) return;
    setLoading(true);
    setError("");
    try {
      const response = await adminApi.enquiries(token, page, 20, status || undefined);
      setItems(response.content);
      setPages(response.totalPages);
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "We couldn’t load enquiries.");
    } finally {
      setLoading(false);
    }
  }, [page, status]);
  useEffect(() => {
    const timer = window.setTimeout(() => { void load(); }, 0);
    return () => window.clearTimeout(timer);
  }, [load]);
  return <AdminGuard><AdminLayout>
    <div className="admin-greeting"><div><span className="eyebrow">Every thoughtful request</span><h1>Enquiries.</h1><p>A little care goes a long way. Here’s where it begins.</p></div></div>
    <section className="admin-table-panel"><div className="admin-panel-heading"><div><span className="eyebrow">Your inbox</span><h2>Customer notes</h2></div><label className="filter-label">Filter by status<select value={status} onChange={(event) => { setStatus(event.target.value as EnquiryStatus | ""); setPage(0); }}>{statuses.map((value) => <option key={value || "all"} value={value}>{value ? value.replace("_", " ") : "All enquiries"}</option>)}</select></label></div>
      {error && <div role="alert" className="form-error">{error} <button className="text-link" onClick={() => void load()}>Try again</button></div>}
      {loading ? <div className="admin-empty">Gathering your enquiries…</div> : items.length ? <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Reference</th><th>Customer</th><th>Received</th><th>Status</th><th></th></tr></thead><tbody>{items.map((item) => <tr key={item.id}><td><Link href={`/admin/enquiries/${item.id}`} className="table-reference">{item.referenceCode}</Link></td><td>{item.customerName}<small>{item.customerPhone}</small></td><td>{new Date(item.createdAt).toLocaleDateString("en-IN")}</td><td><StatusTag status={item.status} /></td><td><Link href={`/admin/enquiries/${item.id}`} aria-label={`Open ${item.referenceCode}`}><ArrowUpRight size={16} /></Link></td></tr>)}</tbody></table></div> : <div className="admin-empty"><span className="eyebrow">A quiet moment</span><p>No enquiries match this view.</p></div>}
      <div className="pagination"><span>Page {page + 1} of {Math.max(pages, 1)}</span><div><button disabled={page <= 0 || loading} onClick={() => setPage((current) => Math.max(0, current - 1))} aria-label="Previous page"><ArrowLeft size={15} /></button><button disabled={page + 1 >= pages || loading} onClick={() => setPage((current) => current + 1)} aria-label="Next page"><ArrowRight size={15} /></button></div></div>
    </section>
  </AdminLayout></AdminGuard>;
}
export default function AdminEnquiriesPage() { return <EnquiriesList />; }
