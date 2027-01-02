"use client";

import Link from "next/link";
import Image from "next/image";
import { ArrowLeft, ArrowUpRight, Check, Gift, Minus, Plus, Trash2 } from "lucide-react";
import { FormEvent, useEffect, useRef, useState } from "react";
import { useCart } from "@/components/cart-provider";
import { ApiError, enquiryApi } from "@/lib/api";
import type { EnquirySubmission } from "@/lib/contracts";

type CustomItem = { key: string; name: string; description: string; quantity: number; customizationDetails: string };

export default function EnquiryPage() {
  const { items, remove, quantity, customize, personalize, clear } = useCart();
  const [customItems, setCustomItems] = useState<CustomItem[]>([]);
  const [addressLater, setAddressLater] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState<{ referenceCode: string; message: string } | null>(null);
  const dateInput = useRef<HTMLInputElement>(null);
  const occasionInput = useRef<HTMLInputElement>(null);
  const submissionKey = useRef<string | null>(null);
  const submissionFingerprint = useRef<string | null>(null);

  useEffect(() => {
    if (dateInput.current) {
      const today = new Date();
      const localDate = [today.getFullYear(), String(today.getMonth() + 1).padStart(2, "0"), String(today.getDate()).padStart(2, "0")].join("-");
      dateInput.current.min = localDate;
    }
    const occasion = new URLSearchParams(window.location.search).get("occasion")?.trim();
    if (occasion && occasionInput.current) occasionInput.current.value = occasion.slice(0, 120);
  }, []);

  function addCustomItem() {
    setCustomItems((current) => [...current, { key: crypto.randomUUID(), name: "", description: "", quantity: 1, customizationDetails: "" }]);
  }
  function updateCustom(key: string, values: Partial<CustomItem>) {
    setCustomItems((current) => current.map((item) => item.key === key ? { ...item, ...values } : item));
  }

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    const formElement = event.currentTarget;
    const form = new FormData(formElement);
    if (items.length + customItems.filter((item) => item.name.trim()).length === 0) {
      setError("Add at least one individual gift, available hamper or custom gifting idea before sending your enquiry.");
      return;
    }
    const validCustom = customItems.filter((item) => item.name.trim());
    if (customItems.some((item) => !item.name.trim())) {
      setError("Please add a name for each custom item, or remove the empty row.");
      return;
    }
    if (items.some((item) => item.personalizationFields?.some((field) =>
      field.required && !item.personalization?.[field.key]?.trim(),
    ))) {
      setError("Complete the required personalization details for each selected gift.");
      return;
    }
    const preferredGifts = String(form.get("preferredGifts") ?? "").trim();
    const preferences = form.getAll("preferences").map(String);
    const additionalMessage = String(form.get("message") ?? "").trim();
    const messageParts = [
      preferredGifts ? `Preferred gifts: ${preferredGifts}` : "",
      preferences.length ? `Please consider: ${preferences.join(", ")}` : "",
      additionalMessage ? `Additional message: ${additionalMessage}` : "",
    ].filter(Boolean);
    const payload: EnquirySubmission = {
      customer: {
        name: String(form.get("name") ?? "").trim(),
        phone: String(form.get("phone") ?? "").trim(),
        email: String(form.get("email") ?? "").trim(),
      },
      ...(String(form.get("occasion") ?? "").trim() ? { occasion: String(form.get("occasion")).trim() } : {}),
      ...(String(form.get("recipient") ?? "").trim() || String(form.get("recipientPhone") ?? "").trim()
        ? {
            recipient: {
              ...(String(form.get("recipient") ?? "").trim() ? { name: String(form.get("recipient")).trim() } : {}),
              ...(String(form.get("recipientPhone") ?? "").trim() ? { phone: String(form.get("recipientPhone")).trim() } : {}),
            },
          }
        : {}),
      delivery: {
        addressProvidedLater: addressLater,
        ...(String(form.get("requestedDate") ?? "").trim() ? { requestedDate: String(form.get("requestedDate")) } : {}),
        ...(!addressLater ? {
          address: {
            line1: String(form.get("line1") ?? "").trim(),
            ...(String(form.get("line2") ?? "").trim() ? { line2: String(form.get("line2")).trim() } : {}),
            city: String(form.get("city") ?? "").trim(),
            state: String(form.get("state") ?? "").trim(),
            postalCode: String(form.get("postalCode") ?? "").trim(),
            countryCode: "IN",
          },
        } : {}),
      },
      ...(String(form.get("budget") ?? "").trim() ? { budget: { amount: Number(form.get("budget")), currencyCode: "INR" } } : {}),
      ...(messageParts.length ? { message: messageParts.join("\n") } : {}),
      items: [
        ...items.map((item) => ({
          type: item.type,
          ...(item.type === "PRODUCT" ? { productId: item.id } : { packageId: item.id }),
          ...(item.variantId ? { variantId: item.variantId } : {}),
          quantity: item.quantity,
          ...(item.customizationDetails.trim() ? { customizationDetails: item.customizationDetails.trim() } : {}),
          ...(item.personalization && Object.keys(item.personalization).length ? { personalization: item.personalization } : {}),
        })),
        ...validCustom.map((item) => ({
          type: "CUSTOM" as const,
          name: item.name.trim(),
          ...(item.description.trim() ? { description: item.description.trim() } : {}),
          quantity: item.quantity,
          ...(item.customizationDetails.trim() ? { customizationDetails: item.customizationDetails.trim() } : {}),
        })),
      ],
    };
    setLoading(true);
    try {
      const fingerprint = JSON.stringify(payload);
      if (!submissionKey.current || submissionFingerprint.current !== fingerprint) {
        submissionKey.current = crypto.randomUUID();
        submissionFingerprint.current = fingerprint;
      }
      const result = await enquiryApi.submit(payload, submissionKey.current);
      clear();
      setCustomItems([]);
      setAddressLater(false);
      submissionKey.current = null;
      submissionFingerprint.current = null;
      setSuccess({ referenceCode: result.referenceCode, message: result.message });
      formElement.reset();
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "Your enquiry couldn’t be sent. Please try again.");
    } finally {
      setLoading(false);
    }
  }

  if (success) return <section className="success-page"><div className="success-seal"><Check /></div><span className="eyebrow">A note from us</span><h1>Your order request<br /><em>is with us.</em></h1><p>{success.message || "Our team will be in touch to make your gift feel just right."}</p><div className="reference-code"><span className="eyebrow">Your reference</span><strong>{success.referenceCode}</strong></div><p className="success-disclaimer">This is an order request, not a confirmed order. We’ll follow up with a personalised quotation based on current availability and pricing. No payment has been taken.</p><Link className="button button-dark" href="/">Back to Crafttory <ArrowUpRight size={16} /></Link></section>;

  return <section className="enquiry-page">
    <div className="form-heading"><Link className="back-link" href="/collections"><ArrowLeft size={15} /> Keep browsing</Link><span className="eyebrow">A personal note, from you</span><h1>Tell us what<br /><em>you have in mind.</em></h1><p>Choose your favourite gifts and submit your order request. We’ll contact you with a personalised quotation based on current availability and pricing.</p></div>
    <form className="enquiry-form" onSubmit={submit}>
      <section className="form-section"><div className="form-section-heading"><span>01</span><div><h2>Your gifts</h2><p>A little of what you’d like to send.</p></div></div>
        {items.length === 0 && customItems.length === 0 && <div className="empty-cart"><span className="eyebrow">Your order list is waiting</span><p>Add an individual gift, choose an available hamper, or tell us about something bespoke.</p><Link className="text-link" href="/collections">Shop gifts <ArrowUpRight size={16} /></Link></div>}
        <div className="basket-items">{items.map((item) => <div className="basket-item" key={item.key}><div className="basket-thumb">{item.imageUrl ? <Image src={item.imageUrl} alt="" fill sizes="70px" unoptimized /> : <span className="basket-art-fallback" aria-hidden="true"><Gift size={22} strokeWidth={1} /></span>}</div><div className="basket-detail"><span className="eyebrow">{item.type === "PACKAGE" ? "Gift hamper" : "Individual gift"}</span><strong>{item.name}</strong>{item.variantName && <span className="basket-variant">Option: {item.variantName}</span>}{item.personalizationFields?.length ? item.personalizationFields.map((field) => {
          const value = item.personalization?.[field.key] ?? "";
          return <label className="field-label" key={field.key}>{field.label}{field.required && <span> *</span>}{["PHOTO", "IMAGE", "IMAGE_UPLOAD"].includes(field.type) ? <span className="photo-attached">{value ? "Photo attached" : "No photo attached"}{value && <button className="text-link" type="button" onClick={() => personalize(item.key, field.key, "")}>Remove</button>}</span> : field.options.length ? <select required={field.required} value={value} onChange={(event) => personalize(item.key, field.key, event.target.value)}><option value="">Choose an option</option>{field.options.map((option) => <option key={option} value={option}>{option}</option>)}</select> : <input required={field.required} value={value} onChange={(event) => personalize(item.key, field.key, event.target.value)} />}</label>;
        }) : Object.entries(item.personalization ?? {}).map(([field, value]) => <label className="field-label" key={field}>{field}<input value={value} onChange={(event) => personalize(item.key, field, event.target.value)} /></label>)}<label className="field-label">Additional personalisation or notes<input value={item.customizationDetails} onChange={(event) => customize(item.key, event.target.value)} placeholder="A colour, a note, a little detail…" /></label></div><div className="basket-controls"><button type="button" aria-label={`Decrease ${item.name} quantity`} onClick={() => quantity(item.key, item.quantity - 1)}><Minus size={14} /></button><span>{item.quantity}</span><button type="button" aria-label={`Increase ${item.name} quantity`} onClick={() => quantity(item.key, item.quantity + 1)}><Plus size={14} /></button><button type="button" className="remove-button" aria-label={`Remove ${item.name}`} onClick={() => remove(item.key)}><Trash2 size={15} /></button></div></div>)}</div>
          {customItems.map((item) => <div className="custom-item-row" key={item.key}><span className="eyebrow">Something bespoke</span><label className="field-label">What would you like?<input required value={item.name} onChange={(event) => updateCustom(item.key, { name: event.target.value })} placeholder="A custom add-on" /></label><label className="field-label">A little more about it<textarea value={item.description} onChange={(event) => updateCustom(item.key, { description: event.target.value })} rows={2} placeholder="Share a little detail…" /></label><label className="field-label">Personalisation<input value={item.customizationDetails} onChange={(event) => updateCustom(item.key, { customizationDetails: event.target.value })} /></label><div className="custom-row-bottom"><label className="field-label">Quantity<input type="number" min={1} max={100} step={1} value={item.quantity} onChange={(event) => { const value = Number(event.target.value); if (Number.isSafeInteger(value) && value >= 1 && value <= 100) updateCustom(item.key, { quantity: value }); }} /></label><button className="text-link remove-custom" type="button" onClick={() => setCustomItems((current) => current.filter((entry) => entry.key !== item.key))}><Trash2 size={14} /> Remove</button></div></div>)}
          <button type="button" className="add-custom" onClick={addCustomItem}><Plus size={16} /> Add a custom item or add-on</button>
      </section>
      <section className="form-section"><div className="form-section-heading"><span>02</span><div><h2>A few details</h2><p>So our team knows who to reach.</p></div></div>
        <div className="field-grid"><label className="field-label">Your name <span>*</span><input name="name" autoComplete="name" required maxLength={120} /></label><label className="field-label">Phone number <span>*</span><input name="phone" type="tel" autoComplete="tel" required minLength={7} maxLength={20} /></label><label className="field-label">Email address <span>*</span><input name="email" type="email" autoComplete="email" required maxLength={254} /></label><label className="field-label">What are we celebrating? <input ref={occasionInput} name="occasion" placeholder="A birthday, a thank you…" maxLength={120} /></label><label className="field-label">Who’s the lucky one? <input name="recipient" placeholder="Recipient’s name" maxLength={120} /></label><label className="field-label">Recipient phone, if relevant<input name="recipientPhone" type="tel" autoComplete="tel-national" maxLength={40} /></label><label className="field-label">A date to keep in mind <input ref={dateInput} name="requestedDate" type="date" /></label></div>
      </section>
      <section className="form-section"><div className="form-section-heading"><span>03</span><div><h2>Getting it there</h2><p>Where should the lovely arrive?</p></div></div>
        <label className="check-label"><input type="checkbox" checked={addressLater} onChange={(event) => setAddressLater(event.target.checked)} /> I’ll share the delivery address later</label>
        {!addressLater && <div className="field-grid address-fields"><label className="field-label field-wide">Address line 1 <span>*</span><input name="line1" required autoComplete="address-line1" /></label><label className="field-label field-wide">Address line 2 <input name="line2" autoComplete="address-line2" /></label><label className="field-label">City <span>*</span><input name="city" required autoComplete="address-level2" /></label><label className="field-label">State <span>*</span><input name="state" required autoComplete="address-level1" /></label><label className="field-label">PIN code <span>*</span><input name="postalCode" required inputMode="numeric" autoComplete="postal-code" /></label></div>}
      </section>
      <section className="form-section"><div className="form-section-heading"><span>04</span><div><h2>The little extras</h2><p>Anything else we should know?</p></div></div>
        <div className="field-grid"><label className="field-label">Budget, if you have one <div className="input-prefix"><span>₹</span><input name="budget" type="number" min="0" step="0.01" placeholder="Optional" /></div></label><label className="field-label field-wide">Preferred gifts or ideas<input name="preferredGifts" maxLength={500} placeholder="For example, a keepsake or their favourite treat" /></label><fieldset className="preference-options field-wide"><legend>Would you like us to consider any of these?</legend><label><input type="checkbox" name="preferences" value="Chocolates" /> Chocolates</label><label><input type="checkbox" name="preferences" value="Flowers" /> Flowers</label><label><input type="checkbox" name="preferences" value="Personalised card" /> Personalised card</label></fieldset><label className="field-label field-wide">Personalisation or delivery preferences<textarea name="message" rows={4} maxLength={1500} placeholder="Share a note, preferred colours, personalisation details or delivery preferences…" /></label></div>
      </section>
      {error && <div className="form-error" role="alert">{error}</div>}
      <div className="form-submit"><p>Nothing is confirmed until we’ve spoken, and no payment is taken here.</p><button className="button button-dark" type="submit" disabled={loading}>{loading ? "Placing your order request…" : "Place Order"} <ArrowUpRight size={16} /></button></div>
    </form>
  </section>;
}
