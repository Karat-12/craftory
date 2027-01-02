"use client";

import Link from "next/link";
import Image from "next/image";
import { ArrowLeft, ArrowUpRight, Plus } from "lucide-react";
import { useParams } from "next/navigation";
import { Suspense, useEffect, useState } from "react";
import { ApiError, catalogApi, customerMediaApi } from "@/lib/api";
import type { CatalogueItem, Category, PersonalizationField } from "@/lib/contracts";
import { catalogueAvailability, isCatalogueUnavailable } from "@/lib/catalogue-display";
import { useCart } from "@/components/cart-provider";
import { CatalogCard } from "@/components/catalog";

export default function ProductDetailPage() {
  return <Suspense fallback={<section className="detail-state"><span className="eyebrow">Finding the details…</span></section>}><ProductDetailRoute /></Suspense>;
}

function ProductDetailRoute() {
  const { slug } = useParams<{ slug: string }>();
  return <ProductDetail key={slug} slug={slug} />;
}

function ProductDetail({ slug }: { slug: string }) {
  const [item, setItem] = useState<CatalogueItem | null>(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  const [quantity, setQuantity] = useState(1);
  const [selectedVariantId, setSelectedVariantId] = useState("");
  const [personalization, setPersonalization] = useState<Record<string, string>>({});
  const [uploadingField, setUploadingField] = useState<string | null>(null);
  const [uploadProgress, setUploadProgress] = useState(0);
  const [formError, setFormError] = useState("");
  const [formNotice, setFormNotice] = useState("");
  const [related, setRelated] = useState<CatalogueItem[]>([]);
  const [categories, setCategories] = useState<Category[]>([]);
  const [relatedError, setRelatedError] = useState("");
  const [categoryError, setCategoryError] = useState("");
  const { add, count } = useCart();
  useEffect(() => {
    let active = true;
    catalogApi.product(slug).then((value) => {
      if (!active) return;
      setItem(value);
      setSelectedVariantId(value.variants?.find((variant) => variant.available)?.id ?? "");
      setPersonalization({});
      const categoryId = value.categoryId ?? (typeof value.category === "object" ? value.category?.id : undefined);
      if (categoryId) {
        catalogApi.products({ page: 0, size: 4, categoryId })
          .then((page) => {
            if (active) setRelated(page.content.filter((product) => product.id !== value.id));
          })
          .catch((cause: unknown) => {
            if (active) setRelatedError(cause instanceof ApiError ? cause.message : "Related gifts could not be loaded.");
          });
      }
    })
      .catch((cause: unknown) => { if (active) setError(cause instanceof ApiError ? cause.message : "This piece is not available right now."); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [slug]);
  useEffect(() => {
    let active = true;
    catalogApi.categories()
      .then((result) => { if (active) setCategories(result.filter((category) => category.active !== false)); })
      .catch((cause: unknown) => {
        if (active) setCategoryError(cause instanceof ApiError ? cause.message : "Product categories could not be loaded.");
      });
    return () => { active = false; };
  }, []);
  if (loading) return <section className="detail-state"><div className="skeleton-detail" /><span className="eyebrow">Finding the details…</span></section>;
  if (!item || error) return <section className="detail-state"><span className="eyebrow">A small pause</span><h1>We couldn’t find this piece.</h1><p>{error}</p><Link className="text-link" href="/collections">Back to the collection <ArrowLeft size={16} /></Link></section>;
  const image = item.imageUrl ?? item.image;
  const availability = catalogueAvailability(item);
  const unavailable = isCatalogueUnavailable(item);
  const variants = item.variants ?? [];
  const selectedVariant = variants.find((variant) => variant.id === selectedVariantId);
  const personalizationFields = item.personalizationFields ?? [];
  const missingRequiredPersonalization = personalizationFields.some((field) =>
    field.required && !personalization[field.key]?.trim(),
  );
  const variantRequired = variants.length > 0;
  const addDisabled = unavailable
    || (variantRequired && (!selectedVariant || !selectedVariant.available))
    || missingRequiredPersonalization;

  function updatePersonalization(field: PersonalizationField, value: string) {
    setPersonalization((current) => ({ ...current, [field.key]: value }));
  }

  async function uploadPersonalizationPhoto(field: PersonalizationField, file?: File) {
    if (!file) return;
    if (!["image/jpeg", "image/png", "image/webp"].includes(file.type) || file.size > 10 * 1024 * 1024) {
      setFormError("Choose a JPG, PNG or WebP photo up to 10 MB.");
      return;
    }
    setFormError("");
    setFormNotice("");
    setUploadingField(field.key);
    setUploadProgress(0);
    try {
      const upload = await customerMediaApi.uploadPersonalizationImage(file, setUploadProgress);
      updatePersonalization(field, upload.secureUrl);
      setFormNotice(`${field.label} photo attached.`);
    } catch (cause) {
      setFormError(cause instanceof ApiError ? cause.message : "The photo couldn’t be uploaded. Please try again.");
    } finally {
      setUploadingField(null);
    }
  }

  return <section className="detail-page">
    <Link className="back-link" href="/collections"><ArrowLeft size={15} /> Shop gifts</Link>
    <div className="detail-layout"><div className={`detail-image ${image ? "has-image" : "no-image"}`}>{image ? <Image src={image} alt={item.imageAlt || item.name} fill sizes="(max-width: 600px) 100vw, 55vw" unoptimized /> : <span className="catalog-art-fallback" aria-hidden="true"><span>A gift, gathered with care</span></span>}</div><div className="detail-copy"><span className="eyebrow">{typeof item.category === "string" ? item.category : item.category?.name ?? item.categoryName ?? "Individual gift"}</span><h1>{item.name}<em>.</em></h1>{(item.description ?? item.shortDescription) && <p>{item.description ?? item.shortDescription}</p>}<div className="detail-price">Personalised quotation</div>{availability && <div className={`detail-availability ${unavailable ? "unavailable" : ""}`}>{availability}</div>}<p className="detail-disclaimer">Choose your favourite gifts and submit your order request. We’ll contact you with a personalised quotation based on current availability and pricing.</p>
      {variants.length > 0 && <label className="field-label">Choose an available option<select value={selectedVariantId} onChange={(event) => setSelectedVariantId(event.target.value)}><option value="">Choose an option</option>{variants.map((variant) => <option key={variant.id} value={variant.id} disabled={!variant.available}>{variant.name}{variant.leadTimeDays == null ? "" : ` · ${variant.leadTimeDays} day lead time`}{variant.available ? "" : " · unavailable"}</option>)}</select></label>}
      {personalizationFields.map((field) => <label className="field-label" key={field.key}>{field.label}{field.required && <span> *</span>}{field.type === "MESSAGE" ? <textarea required={field.required} maxLength={2000} rows={3} value={personalization[field.key] ?? ""} onChange={(event) => updatePersonalization(field, event.target.value)} /> : ["PHOTO", "IMAGE", "IMAGE_UPLOAD"].includes(field.type) ? <span className="photo-upload-control">{personalization[field.key] ? <><span>Photo attached</span><button type="button" className="text-link" onClick={() => updatePersonalization(field, "")}>Remove photo</button></> : <input type="file" accept="image/jpeg,image/png,image/webp" required={field.required} disabled={uploadingField !== null} onChange={(event) => void uploadPersonalizationPhoto(field, event.target.files?.[0])} />}{uploadingField === field.key && <span aria-live="polite">Uploading photo… {uploadProgress}%</span>}</span> : (field.type === "COLOR" || field.type === "OTHER") && field.options.length > 0 ? <select required={field.required} value={personalization[field.key] ?? ""} onChange={(event) => updatePersonalization(field, event.target.value)}><option value="">Choose an option</option>{field.options.map((option) => <option key={option} value={option}>{option}</option>)}</select> : <input required={field.required} maxLength={500} value={personalization[field.key] ?? ""} onChange={(event) => updatePersonalization(field, event.target.value)} />}</label>)}
      {formError && <p className="form-error" role="alert">{formError}</p>}{formNotice && <p className="form-success" role="status">{formNotice}</p>}
      <label className="detail-quantity">Quantity<input type="number" min={1} max={99} step={1} value={quantity} onChange={(event) => { const value = Number(event.target.value); if (Number.isSafeInteger(value) && value >= 1 && value <= 99) setQuantity(value); }} /></label><button className="button button-dark" onClick={() => { if (!variantRequired || selectedVariant) add(item, "PRODUCT", quantity, selectedVariant, personalization); setQuantity(1); }} disabled={addDisabled || uploadingField !== null}>Add to order request <Plus size={17} /></button><div className="detail-note" role="status">{count > 0 ? `${count} item${count === 1 ? "" : "s"} in your order list.` : "No payment needed · just tell us what you have in mind."}</div><Link className="text-link" href="/enquiry">Continue to order request <ArrowUpRight size={16} /></Link></div></div>
    {relatedError && <p className="catalog-feedback" role="alert">Related gifts: {relatedError}</p>}
    {categoryError && <p className="catalog-feedback" role="alert">Category labels: {categoryError}</p>}
    {related.length > 0 && <section className="related-products" aria-labelledby="related-products-title"><div className="section-heading"><div><span className="eyebrow">From the same category</span><h2 id="related-products-title">You might also like</h2></div></div><div className="catalog-grid">{related.map((product, index) => <CatalogCard key={product.id} item={product} kind="products" index={index} categories={categories} />)}</div></section>}
  </section>;
}
