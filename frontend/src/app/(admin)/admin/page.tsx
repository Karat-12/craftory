"use client";

import Link from "next/link";
import { ArrowUpRight, Inbox, PackageCheck, Sparkles } from "lucide-react";
import { useEffect, useState } from "react";
import { AdminGuard, AdminLayout, getAdminToken, StatusTag } from "@/components/admin-ui";
import { adminApi, ApiError } from "@/lib/api";
import type { EnquiryListItem, FinancialSummary } from "@/lib/contracts";

function Dashboard() {
  const [items, setItems] = useState<EnquiryListItem[]>([]);
  const [total, setTotal] = useState<number | null>(null);
  const [financials, setFinancials] = useState<FinancialSummary | null>(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  const [today, setToday] = useState("");
  useEffect(() => {
    const timer = window.setTimeout(() => setToday(new Intl.DateTimeFormat("en-IN", { dateStyle: "long" }).format(new Date())), 0);
    return () => window.clearTimeout(timer);
  }, []);
  useEffect(() => {
    const token = getAdminToken();
    if (!token) return;
    Promise.all([adminApi.enquiries(token, 0, 8), adminApi.dashboard(token)]).then(([response, report]) => {
      setItems(response.content);
      setTotal(response.totalElements);
      setFinancials(report);
    }).catch((cause: unknown) => setError(cause instanceof ApiError ? cause.message : "We couldn’t load your enquiries and reports."))
      .finally(() => setLoading(false));
  }, []);
  const newCount = financials?.orderCounts.NEW ?? 0;
  return <AdminGuard><AdminLayout>
    <div className="admin-greeting"><div><span className="eyebrow">Your studio, at a glance</span><h1>Good morning.</h1><p>A little view into what’s happening at Crafttory.</p></div><span className="admin-date">{today}</span></div>
    {error && <div role="alert" className="form-error">{error}</div>}
    <div className="admin-stat-grid"><div className="admin-stat"><span className="stat-icon"><Inbox size={18} /></span><span className="eyebrow">Enquiries</span><strong>{loading ? "—" : total ?? "—"}</strong><small>All customer requests</small></div><div className="admin-stat blush"><span className="stat-icon"><Sparkles size={18} /></span><span className="eyebrow">Need a first look</span><strong>{loading ? "—" : newCount}</strong><small>New in this page</small></div><div className="admin-stat sand"><span className="stat-icon"><PackageCheck size={18} /></span><span className="eyebrow">Customer promise</span><strong>No rush.</strong><small>Every request gets a human reply.</small></div></div>
    <div className="admin-stat-grid financial-stat-grid">
      <div className="admin-stat"><span className="eyebrow">Actual collections</span><strong>{loading || !financials ? "—" : `₹${financials.collected.toLocaleString("en-IN")}`}</strong><small>Current month · INR</small></div>
      <div className="admin-stat blush"><span className="eyebrow">Recorded expenses</span><strong>{loading || !financials ? "—" : `₹${financials.expenses.toLocaleString("en-IN")}`}</strong><small>Current month · INR</small></div>
      <div className="admin-stat sand"><span className="eyebrow">Net {financials?.outcome === "BREAK_EVEN" ? "result" : financials?.outcome.toLowerCase()}</span><strong>{loading || !financials ? "—" : `₹${financials.profitOrLoss.toLocaleString("en-IN")}`}</strong><small>Actual collections less recorded expenses</small></div>
    </div>
    <section className="admin-table-panel dashboard-status-panel"><div className="admin-panel-heading"><div><span className="eyebrow">Order overview</span><h2>Requests by status</h2></div><Link className="text-link" href="/admin/financials">Reports & ledger</Link></div><div className="dashboard-status-grid">{financials && Object.entries(financials.orderCounts).map(([status, count]) => <div key={status}><strong>{count}</strong><span>{status.replaceAll("_", " ")}</span></div>)}</div></section>
    <section className="admin-table-panel"><div className="admin-panel-heading"><div><span className="eyebrow">The latest notes</span><h2>Recent enquiries</h2></div><Link className="text-link" href="/admin/enquiries">See all <ArrowUpRight size={16} /></Link></div>
      {loading ? <div className="admin-empty">Gathering your latest enquiries…</div> : items.length ? <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Reference</th><th>Customer</th><th>Received</th><th>Status</th><th></th></tr></thead><tbody>{items.slice(0, 6).map((item) => <tr key={item.id}><td><Link href={`/admin/enquiries/${item.id}`} className="table-reference">{item.referenceCode}</Link></td><td>{item.customerName}<small>{item.customerPhone}</small></td><td>{new Date(item.createdAt).toLocaleDateString("en-IN")}</td><td><StatusTag status={item.status} /></td><td><Link href={`/admin/enquiries/${item.id}`} aria-label={`View ${item.referenceCode}`}><ArrowUpRight size={16} /></Link></td></tr>)}</tbody></table></div> : <div className="admin-empty"><span className="eyebrow">A quiet moment</span><p>No enquiries yet. When someone sends a note, it’ll appear here.</p></div>}
    </section>
  </AdminLayout></AdminGuard>;
}

export default function AdminDashboardPage() { return <Dashboard />; }
