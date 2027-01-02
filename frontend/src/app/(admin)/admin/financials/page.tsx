"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { AdminGuard, AdminLayout, getAdminToken } from "@/components/admin-ui";
import { adminApi, ApiError } from "@/lib/api";
import type {
  EnquiryListItem,
  EnquiryStatus,
  FailedNotification,
  FinancialEntry,
  FinancialEntryInput,
  FinancialSummary,
} from "@/lib/contracts";

const statuses: EnquiryStatus[] = [
  "NEW", "CONTACTED", "QUOTATION_PREPARED", "AWAITING_CUSTOMER_CONFIRMATION",
  "CONFIRMED", "IN_PROGRESS", "COMPLETED", "CANCELLED",
];
const categories: NonNullable<FinancialEntryInput["category"]>[] = [
  "PRODUCT", "WRAPPING", "DELIVERY", "ADDITIONAL", "OTHER",
];
const money = (value: number | string) => new Intl.NumberFormat("en-IN", {
  style: "currency", currency: "INR", maximumFractionDigits: 2,
}).format(Number(value));

function FinancialsView() {
  const [summary, setSummary] = useState<FinancialSummary | null>(null);
  const [orders, setOrders] = useState<EnquiryListItem[]>([]);
  const [notifications, setNotifications] = useState<FailedNotification[]>([]);
  const [selectedOrder, setSelectedOrder] = useState("");
  const [entries, setEntries] = useState<FinancialEntry[]>([]);
  const [from, setFrom] = useState("");
  const [to, setTo] = useState("");
  const [entryType, setEntryType] = useState<FinancialEntryInput["entryType"]>("EXPENSE");
  const [category, setCategory] = useState<NonNullable<FinancialEntryInput["category"]>>("PRODUCT");
  const [amount, setAmount] = useState("");
  const [recordedOn, setRecordedOn] = useState("");
  const [reason, setReason] = useState("");
  const [correctionOf, setCorrectionOf] = useState("");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [retrying, setRetrying] = useState("");
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  const load = useCallback(async () => {
    const token = getAdminToken();
    if (!token) return;
    setLoading(true);
    setError("");
    try {
      const [report, page, failed] = await Promise.all([
        adminApi.financialSummary(token, from || undefined, to || undefined),
        adminApi.enquiries(token, 0, 100),
        adminApi.failedNotifications(token),
      ]);
      setSummary(report);
      setOrders(page.content);
      setNotifications(failed);
      if (!selectedOrder && page.content.length) setSelectedOrder(page.content[0].id);
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "The financial report could not be loaded.");
    } finally {
      setLoading(false);
    }
  }, [from, to, selectedOrder]);

  const loadEntries = useCallback(async () => {
    const token = getAdminToken();
    if (!token || !selectedOrder) {
      setEntries([]);
      return;
    }
    try {
      setEntries(await adminApi.financialEntries(token, selectedOrder));
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "The selected order ledger could not be loaded.");
    }
  }, [selectedOrder]);

  useEffect(() => {
    const timer = window.setTimeout(() => { void load(); }, 0);
    return () => window.clearTimeout(timer);
  }, [load]);
  useEffect(() => {
    const timer = window.setTimeout(() => { void loadEntries(); }, 0);
    return () => window.clearTimeout(timer);
  }, [loadEntries]);

  function chooseRange(kind: "daily" | "weekly" | "monthly") {
    const date = new Date();
    const end = date.toISOString().slice(0, 10);
    if (kind === "daily") {
      setFrom(end);
    } else if (kind === "weekly") {
      const mondayOffset = (date.getDay() + 6) % 7;
      date.setDate(date.getDate() - mondayOffset);
      setFrom(date.toISOString().slice(0, 10));
    } else {
      setFrom(`${end.slice(0, 8)}01`);
    }
    setTo(end);
  }

  async function addEntry(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const token = getAdminToken();
    if (!token || !selectedOrder) return;
    setSaving(true);
    setError("");
    setNotice("");
    try {
      await adminApi.addFinancialEntry(token, selectedOrder, {
        entryType,
        category: entryType === "EXPENSE" ? category : null,
        amount,
        recordedOn,
        correctionOf: correctionOf || undefined,
        reason,
      });
      setAmount("");
      setReason("");
      setCorrectionOf("");
      setNotice("Financial entry added to the order history.");
      await Promise.all([load(), loadEntries()]);
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "The financial entry could not be saved.");
    } finally {
      setSaving(false);
    }
  }

  async function retryNotification(id: string) {
    const token = getAdminToken();
    if (!token) return;
    setRetrying(id);
    setError("");
    try {
      await adminApi.retryNotification(token, id);
      setNotifications((current) => current.filter((item) => item.id !== id));
      setNotice("Notification queued for retry.");
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "The notification could not be queued.");
    } finally {
      setRetrying("");
    }
  }

  return <AdminGuard><AdminLayout>
    <div className="admin-greeting">
      <div><span className="eyebrow">The business behind each gift</span><h1>Financials & reports.</h1>
        <p>Only recorded collections and expenses contribute to actual profit or loss.</p></div>
    </div>
    {error && <div role="alert" className="form-error">{error}</div>}
    {notice && <p className="form-success" role="status">{notice}</p>}

    <section className="admin-table-panel">
      <div className="admin-panel-heading"><div><span className="eyebrow">Actuals only</span><h2>Financial overview</h2></div>
        <div className="filter-label">
          <button type="button" className="text-link" onClick={() => chooseRange("daily")}>Today</button>{" · "}
          <button type="button" className="text-link" onClick={() => chooseRange("weekly")}>This week</button>{" · "}
          <button type="button" className="text-link" onClick={() => chooseRange("monthly")}>This month</button>
        </div>
      </div>
      <div className="admin-form-grid">
        <label className="field-label">From<input type="date" value={from} max={to} onChange={(event) => setFrom(event.target.value)} /></label>
        <label className="field-label">To<input type="date" value={to} min={from} onChange={(event) => setTo(event.target.value)} /></label>
      </div>
      {loading ? <div className="admin-empty">Gathering recorded financials…</div> : summary && <>
        <div className="admin-stat-grid financial-stat-grid">
          <div className="admin-stat"><span className="eyebrow">Collected</span><strong>{money(summary.collected)}</strong><small>Actual customer collections</small></div>
          <div className="admin-stat blush"><span className="eyebrow">Expenses</span><strong>{money(summary.expenses)}</strong><small>Recorded costs and charges</small></div>
          <div className="admin-stat sand"><span className="eyebrow">Net {summary.outcome === "BREAK_EVEN" ? "result" : summary.outcome.toLowerCase()}</span><strong>{money(summary.profitOrLoss)}</strong><small>{summary.from} to {summary.to} · INR</small></div>
        </div>
        <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Expense category</th><th>Recorded total</th></tr></thead><tbody>
          {summary.expensesByCategory.length ? summary.expensesByCategory.map((row) => <tr key={row.category}><td>{row.category.replace("_", " ")}</td><td>{money(row.amount)}</td></tr>) : <tr><td colSpan={2}>No expense entries in this date range.</td></tr>}
        </tbody></table></div>
      </>}
    </section>

    <section className="admin-table-panel">
      <div className="admin-panel-heading"><div><span className="eyebrow">Order pipeline</span><h2>Requests by status</h2></div></div>
      <div className="admin-stat-grid financial-stat-grid">{statuses.map((status) =>
        <div className="admin-stat" key={status}><span className="eyebrow">{status.replaceAll("_", " ")}</span><strong>{summary?.orderCounts[status] ?? "—"}</strong></div>,
      )}</div>
    </section>

    <section className="admin-detail-grid financial-entry-grid">
      <div className="admin-detail-card">
        <span className="eyebrow">Append-only ledger</span><h2>Record an actual amount</h2>
        <label className="field-label">Order<select value={selectedOrder} onChange={(event) => setSelectedOrder(event.target.value)}>
          <option value="">Select an order request</option>
          {orders.map((order) => <option key={order.id} value={order.id}>{order.referenceCode} · {order.customerName}</option>)}
        </select></label>
        {selectedOrder && <Link className="text-link" href={`/admin/enquiries/${selectedOrder}`}>View order details</Link>}
        <form className="admin-form" onSubmit={(event) => void addEntry(event)}>
          <label className="field-label">Entry type<select value={entryType} onChange={(event) => { setEntryType(event.target.value as FinancialEntryInput["entryType"]); setCorrectionOf(""); }}><option value="EXPENSE">Expense</option><option value="COLLECTION">Customer collection</option></select></label>
          {entryType === "EXPENSE" && <label className="field-label">Expense category<select value={category} onChange={(event) => { setCategory(event.target.value as NonNullable<FinancialEntryInput["category"]>); setCorrectionOf(""); }}>{categories.map((value) => <option key={value} value={value}>{value.replace("_", " ")}</option>)}</select></label>}
          <label className="field-label">Amount (INR)<input required inputMode="decimal" pattern="-?[0-9]+(\\.[0-9]{1,2})?" value={amount} onChange={(event) => setAmount(event.target.value)} placeholder="e.g. 500.00" /></label>
          <label className="field-label">Date recorded<input required type="date" value={recordedOn} onChange={(event) => setRecordedOn(event.target.value)} /></label>
          <label className="field-label">Correction of (optional)<select value={correctionOf} onChange={(event) => setCorrectionOf(event.target.value)}><option value="">New entry</option>{entries.filter((entry) => entry.entryType === entryType && (entryType === "COLLECTION" || entry.category === category)).map((entry) => <option key={entry.id} value={entry.id}>{entry.entryType} {entry.category ?? ""} · {money(entry.amount)} · {entry.recordedOn}</option>)}</select></label>
          <label className="field-label">Reason<textarea required maxLength={1000} value={reason} onChange={(event) => setReason(event.target.value)} placeholder="Record what this collection or cost represents." /></label>
          <button className="button button-dark" disabled={saving || !selectedOrder}>{saving ? "Saving…" : "Add to financial history"}</button>
        </form>
      </div>
      <div className="admin-detail-card">
        <span className="eyebrow">Selected order history</span><h2>Collections & expenses</h2>
        {entries.length ? <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Date / category</th><th>Amount</th><th>Reason</th></tr></thead><tbody>{entries.map((entry) =>
          <tr key={entry.id}><td>{entry.recordedOn}<small>{entry.entryType}{entry.category ? ` · ${entry.category}` : ""}{entry.correctionOf ? " · correction" : ""}</small></td><td>{money(entry.amount)}</td><td>{entry.reason}<small>Recorded by {entry.createdBy ?? "administrator"}</small></td></tr>,
        )}</tbody></table></div> : <p>{selectedOrder ? "No financial entries recorded for this order yet." : "Select an order to view its ledger."}</p>}
      </div>
    </section>

    <section className="admin-table-panel">
      <div className="admin-panel-heading"><div><span className="eyebrow">Delivery status</span><h2>Failed notifications</h2></div><span>{notifications.length} failed</span></div>
      {notifications.length ? <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Order</th><th>Attempts</th><th>Failure</th><th></th></tr></thead><tbody>{notifications.map((item) =>
        <tr key={item.id}><td>{item.eventType}<small>{item.enquiryId}</small></td><td>{item.attempts}</td><td>{item.failureReason ?? "No provider detail"}</td><td><button className="text-link" disabled={retrying === item.id} onClick={() => void retryNotification(item.id)}>{retrying === item.id ? "Queueing…" : "Retry"}</button></td></tr>,
      )}</tbody></table></div> : <div className="admin-empty">No failed notifications.</div>}
    </section>
  </AdminLayout></AdminGuard>;
}

export default function AdminFinancialsPage() { return <FinancialsView />; }
