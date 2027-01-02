"use client";

import Link from "next/link";
import { ArrowLeft, Check, ChevronDown } from "lucide-react";
import { useParams } from "next/navigation";
import { Suspense, useCallback, useEffect, useState } from "react";
import { AdminGuard, AdminLayout, getAdminToken, StatusTag } from "@/components/admin-ui";
import { adminApi, ApiError } from "@/lib/api";
import type { EnquiryDetail, EnquiryStatus, QuoteDecisionInput, QuoteRevision } from "@/lib/contracts";

const statuses: EnquiryStatus[] = ["NEW", "CONTACTED", "QUOTATION_PREPARED", "AWAITING_CUSTOMER_CONFIRMATION", "CONFIRMED", "IN_PROGRESS", "COMPLETED", "CANCELLED"];
function EnquiryDetailView() {
  const { id } = useParams<{ id: string }>();
  const [record, setRecord] = useState<EnquiryDetail | null>(null);
  const [status, setStatus] = useState<EnquiryStatus>("NEW");
  const [notes, setNotes] = useState("");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [savingNotes, setSavingNotes] = useState(false);
  const [notesMessage, setNotesMessage] = useState("");
  const [quotes, setQuotes] = useState<QuoteRevision[]>([]);
  const [quoteAmount, setQuoteAmount] = useState("");
  const [quoteNotes, setQuoteNotes] = useState("");
  const [decisionChannel, setDecisionChannel] = useState<QuoteDecisionInput["channel"]>("PHONE");
  const [decisionReason, setDecisionReason] = useState("");
  const [savingQuote, setSavingQuote] = useState(false);
  const [error, setError] = useState("");
  const load = useCallback(async () => {
    const token = getAdminToken();
    if (!token) return;
    try {
      const detail = await adminApi.enquiry(token, id);
      setRecord(detail);
      setStatus(detail.status);
      setNotes(detail.adminNotes ?? "");
      const history = await adminApi.quotations(token, id);
      setQuotes(history);
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "We couldn’t load this enquiry.");
    } finally {
      setLoading(false);
    }
  }, [id]);
  useEffect(() => {
    const timer = window.setTimeout(() => { void load(); }, 0);
    return () => window.clearTimeout(timer);
  }, [load]);
  async function updateStatus() {
    const token = getAdminToken();
    if (!token) return;
    setSaving(true);
    setError("");
    try {
      const updated = await adminApi.updateStatus(token, id, status);
      setRecord((current) => current ? { ...current, ...updated, status } : updated);
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "The status couldn’t be updated.");
    } finally {
      setSaving(false);
    }
  }
  async function updateNotes() {
    const token = getAdminToken();
    if (!token) return;
    setSavingNotes(true);
    setError("");
    setNotesMessage("");
    try {
      const updated = await adminApi.updateNotes(token, id, notes);
      setRecord((current) => current ? { ...current, ...updated } : updated);
      setNotes(updated.adminNotes ?? "");
      setNotesMessage("Internal notes saved.");
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "The internal notes couldn’t be updated.");
    } finally {
      setSavingNotes(false);
    }
  }
    async function prepareQuote() {
      const token = getAdminToken();
      if (!token) return;
      setSavingQuote(true);
      setError("");
      try {
        const quote = await adminApi.createQuotation(token, id, {
          amount: quoteAmount,
          customerFacingNotes: quoteNotes,
        });
        setQuotes((current) => [quote, ...current]);
        setQuoteAmount("");
        setQuoteNotes("");
        await load();
      } catch (cause) {
        setError(cause instanceof ApiError ? cause.message : "The quotation could not be prepared.");
      } finally {
        setSavingQuote(false);
      }
    }
    async function sendQuote(quoteId: string) {
      const token = getAdminToken();
      if (!token) return;
      setSavingQuote(true);
      setError("");
      try {
        const updated = await adminApi.sendQuotation(token, id, quoteId);
        setQuotes((current) => current.map((quote) => quote.id === updated.id ? updated : quote));
        await load();
      } catch (cause) {
        setError(cause instanceof ApiError ? cause.message : "The quotation could not be sent.");
      } finally {
        setSavingQuote(false);
      }
    }
    async function decideQuote(quoteId: string, decision: "ACCEPTED" | "REJECTED") {
      const token = getAdminToken();
      if (!token) return;
      setSavingQuote(true);
      setError("");
      try {
        const updated = await adminApi.decideQuotation(token, id, quoteId, {
          decision,
          channel: decisionChannel,
          reason: decisionReason,
        });
        setQuotes((current) => current.map((quote) => quote.id === updated.id ? updated : quote));
        setDecisionReason("");
        await load();
      } catch (cause) {
        setError(cause instanceof ApiError ? cause.message : "The customer decision could not be recorded.");
      } finally {
        setSavingQuote(false);
      }
    }
  if (loading) return <AdminGuard><AdminLayout><div className="admin-empty">Finding this enquiry…</div></AdminLayout></AdminGuard>;
  if (!record) return <AdminGuard><AdminLayout><div className="admin-empty"><p>{error || "This enquiry could not be found."}</p><Link className="text-link" href="/admin/enquiries">Back to enquiries</Link></div></AdminLayout></AdminGuard>;
  const reference = record.referenceCode;
  const currency = record.currencyCode;
  const amount = (value: number | null | undefined) => value == null ? "Quote required" : new Intl.NumberFormat("en-IN", { style: "currency", currency, maximumFractionDigits: 2 }).format(value);
  return <AdminGuard><AdminLayout>
    <Link className="admin-back" href="/admin/enquiries"><ArrowLeft size={15} /> All enquiries</Link>
    <div className="admin-detail-heading"><div><span className="eyebrow">Customer enquiry · {reference}</span><h1>{record.customerName}</h1><p>Received {new Date(record.createdAt).toLocaleString("en-IN", { dateStyle: "long", timeStyle: "short" })}</p></div><StatusTag status={record.status} /></div>
    {error && <div role="alert" className="form-error">{error}</div>}
    <div className="admin-detail-grid"><div className="admin-detail-main">
      <section className="admin-detail-card"><span className="eyebrow">The request</span><h2>What they have in mind</h2>{record.items.length ? record.items.map((item, index) => {
        return <article className="snapshot-item" key={`${item.name ?? "item"}-${index}`}><div className="snapshot-top"><div><span className="eyebrow">{item.type ?? "ITEM"} · QTY {item.quantity ?? 1}</span><h3>{item.name ?? "Requested item"}</h3></div><strong>{amount(item.lineTotal)}</strong></div>{item.description && <p>{item.description}</p>}{item.customizationDetails && <p className="snapshot-custom">Personalisation: {item.customizationDetails}</p>}{item.components?.map((component, componentIndex) => <div className="snapshot-component" key={`${component.name}-${componentIndex}`}><span>✳</span><div><strong>{component.name}</strong><small>{component.type ?? "COMPONENT"}{component.quantityPerPackage ? ` · ${component.quantityPerPackage} per gift` : ""}</small>{component.description && <p>{component.description}</p>}{component.customizationDetails && <small>{component.customizationDetails}</small>}</div></div>)}</article>;
      }) : <p>No item snapshots were returned for this enquiry.</p>}
      <div className="pricing-summary"><span>{record.pricingRequiresQuote ? "Pricing needs a conversation" : "Indicative known subtotal"}</span><strong>{amount(record.knownSubtotal)}</strong><small>Estimate only · not a confirmed order total</small></div>
      </section>
      {record.message && <section className="admin-detail-card"><span className="eyebrow">A note from the customer</span><p className="customer-message">{record.message}</p></section>}
      <section className="admin-detail-card">
        <span className="eyebrow">Quotation history</span><h2>Prepare a personalised quotation</h2>
        <p>Use current supplier, packaging and delivery rates. Quotes remain separate from actual collected revenue.</p>
        <form className="admin-form" onSubmit={(event) => { event.preventDefault(); void prepareQuote(); }}>
          <label className="field-label">Quoted total (INR)<input required inputMode="decimal" pattern="[0-9]+(\\.[0-9]{1,2})?" value={quoteAmount} onChange={(event) => setQuoteAmount(event.target.value)} placeholder="e.g. 1250.00" /></label>
          <label className="field-label">Customer-facing notes<textarea maxLength={10000} value={quoteNotes} onChange={(event) => setQuoteNotes(event.target.value)} placeholder="Explain what is included and any delivery details." /></label>
          <button className="button button-dark" disabled={savingQuote}>{savingQuote ? "Saving…" : "Prepare new revision"}</button>
        </form>
        {quotes.map((quote, index) => <article className="quote-history-item" key={quote.id}>
          <div className="snapshot-top"><div><span className="eyebrow">Revision {quote.revisionNumber} · {quote.decision.replaceAll("_", " ")}</span><p>{new Date(quote.createdAt).toLocaleString("en-IN")}</p></div><strong>{amount(quote.amount)}</strong></div>
          {quote.customerFacingNotes && <p>{quote.customerFacingNotes}</p>}
          {quote.decisionReason && <small>Customer response: {quote.decisionReason} ({quote.decisionChannel})</small>}
          {index === 0 && quote.decision === "PREPARED" && <button className="button button-dark" disabled={savingQuote} onClick={() => void sendQuote(quote.id)}>Send quotation email</button>}
          {index === 0 && quote.decision === "SENT" && <>
            <label className="field-label">Confirmation channel<select value={decisionChannel} onChange={(event) => setDecisionChannel(event.target.value as QuoteDecisionInput["channel"])}><option value="PHONE">Phone</option><option value="WHATSAPP">WhatsApp</option><option value="EMAIL">Email</option><option value="ADMIN">Other / recorded by admin</option></select></label>
            <label className="field-label">Customer response note<input required maxLength={1000} value={decisionReason} onChange={(event) => setDecisionReason(event.target.value)} placeholder="Record how the customer responded." /></label>
            <div className="admin-form-actions"><button className="button button-dark" disabled={savingQuote || !decisionReason.trim()} onClick={() => void decideQuote(quote.id, "ACCEPTED")}>Record accepted</button><button className="button button-light" disabled={savingQuote || !decisionReason.trim()} onClick={() => void decideQuote(quote.id, "REJECTED")}>Record rejected</button></div>
          </>}
        </article>)}
      </section>
      <section className="admin-detail-card internal-note"><span className="eyebrow">Internal notes · only visible to your team</span><label className="field-label" htmlFor="admin-notes">Team notes<textarea id="admin-notes" rows={5} maxLength={10000} value={notes} onChange={(event) => setNotes(event.target.value)} placeholder="Keep private context for the team here." /></label>{notesMessage && <p className="form-success" role="status">{notesMessage}</p>}<button className="button button-dark" disabled={savingNotes || notes === (record.adminNotes ?? "")} onClick={() => void updateNotes()}>{savingNotes ? "Saving…" : "Save internal notes"}</button></section>
    </div><aside className="admin-detail-aside">
      <section className="admin-detail-card"><span className="eyebrow">Keep the conversation moving</span><h2>Update status</h2><label className="field-label">Enquiry status<div className="admin-select"><select value={status} onChange={(event) => setStatus(event.target.value as EnquiryStatus)}>{statuses.map((value) => <option key={value} value={value}>{value.replace("_", " ")}</option>)}</select><ChevronDown size={16} /></div></label><button className="button button-dark status-save" disabled={saving || status === record.status} onClick={updateStatus}>{saving ? "Saving…" : "Save status"} {!saving && <Check size={16} />}</button><p className="admin-help">Changing a status does not send an automatic message to the customer.</p></section>
      <section className="admin-detail-card"><span className="eyebrow">Customer details</span><h2>{record.customerName}</h2><p><a href={`tel:${record.customerPhone}`}>{record.customerPhone}</a></p>{record.customerEmail && <p><a href={`mailto:${record.customerEmail}`}>{record.customerEmail}</a></p>}{record.occasion && <p><span className="eyebrow">Occasion</span><br />{record.occasion}</p>}{record.recipientName && <p><span className="eyebrow">Recipient</span><br />{record.recipientName}{record.recipientPhone ? ` · ${record.recipientPhone}` : ""}</p>}</section>
      <section className="admin-detail-card"><span className="eyebrow">Delivery</span><h2>{record.requestedDeliveryDate ? new Date(`${record.requestedDeliveryDate}T00:00:00`).toLocaleDateString("en-IN", { dateStyle: "long" }) : "Date not set"}</h2>{record.delivery.addressProvidedLater ? <p>Customer will share the address later.</p> : <p>{record.delivery.line1}{record.delivery.line2 ? `, ${record.delivery.line2}` : ""}<br />{record.delivery.city}, {record.delivery.state} {record.delivery.postalCode}<br />{record.delivery.countryCode}</p>}{record.budget != null && <p><span className="eyebrow">Customer budget</span><br />{amount(record.budget)}</p>}</section>
      <section className="admin-detail-card"><span className="eyebrow">Internal actuals</span><h2>Collections & costs</h2><p>Actual collections and expenses are recorded separately from quotations.</p><Link className="text-link" href="/admin/financials">Open financial ledger</Link></section>
    </aside></div>
  </AdminLayout></AdminGuard>;
}
export default function AdminEnquiryDetailPage() {
  return <Suspense fallback={<div className="admin-loading"><span className="eyebrow">Finding this enquiry…</span></div>}><EnquiryDetailView /></Suspense>;
}
