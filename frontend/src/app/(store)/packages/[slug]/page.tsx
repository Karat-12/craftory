"use client";

import Link from "next/link";
import Image from "next/image";
import { ArrowLeft, ArrowUpRight, Plus } from "lucide-react";
import { useParams } from "next/navigation";
import { Suspense, useEffect, useState } from "react";
import { ApiError, catalogApi } from "@/lib/api";
import type { CatalogueItem } from "@/lib/contracts";
import { catalogueAvailability, isCatalogueAvailable, isCatalogueUnavailable } from "@/lib/catalogue-display";
import { useCart } from "@/components/cart-provider";

export default function PackageDetailPage() {
  return <Suspense fallback={<section className="detail-state"><span className="eyebrow">Finding the details…</span></section>}><PackageDetail /></Suspense>;
}

function PackageDetail() {
  const { slug } = useParams<{ slug: string }>();
  const [item, setItem] = useState<CatalogueItem | null>(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  const { add } = useCart();
  useEffect(() => {
    let active = true;
    catalogApi.package(slug).then((value) => { if (active) setItem(value); })
      .catch((cause: unknown) => { if (active) setError(cause instanceof ApiError ? cause.message : "This gift hamper is not available right now."); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [slug]);
  if (loading) return <section className="detail-state"><div className="skeleton-detail" /><span className="eyebrow">Finding the details…</span></section>;
  if (!item || error) return <section className="detail-state"><span className="eyebrow">A small pause</span><h1>We couldn’t find this gift hamper.</h1><p>{error}</p><Link className="text-link" href="/packages">Back to gift hampers <ArrowLeft size={16} /></Link></section>;
  const image = item.imageUrl ?? item.image;
  const components = item.contents ?? item.components ?? item.packageItems ?? item.items ?? [];
  const availability = catalogueAvailability(item);
  const unavailable = isCatalogueUnavailable(item) || components.length === 0 || !isCatalogueAvailable(item);
  return <section className="detail-page">
    <Link className="back-link" href="/packages"><ArrowLeft size={15} /> Gift hampers</Link>
    <div className="detail-layout"><div className={`detail-image ${image ? "has-image" : "no-image"}`}>{image ? <Image src={image} alt={item.imageAlt || item.name} fill sizes="(max-width: 600px) 100vw, 55vw" unoptimized /> : <span className="catalog-art-fallback" aria-hidden="true"><span>A gift, gathered with care</span></span>}</div><div className="detail-copy"><span className="eyebrow">{components.length ? "A configured gift hamper" : "A hamper in preparation"}</span><h1>{item.name}<em>.</em></h1>{(item.description ?? item.shortDescription) && <p>{item.description ?? item.shortDescription}</p>}<div className="detail-price">Personalised quotation</div>{availability && <div className={`detail-availability ${unavailable ? "unavailable" : ""}`}>{availability}</div>}{components.length > 0 ? <div className="contents-list"><span className="eyebrow">Configured contents</span>{components.map((component, index) => { const quantity = component.quantityPerPackage ?? component.quantity ?? 1; return <p key={component.id ?? `${component.name}-${index}`}><span>✳</span><span>{component.name}{quantity > 1 ? ` · ${quantity}` : ""}{component.optional && <small>Optional component</small>}{component.description && <small>{component.description}</small>}{component.customizationDetails && <small>Personalisation: {component.customizationDetails}</small>}</span></p>; })}</div> : <p className="detail-note">The contents have not been configured yet, so this hamper is not currently available to enquire about.</p>}{components.length > 0 && !isCatalogueAvailable(item) && !isCatalogueUnavailable(item) && <p className="detail-note">The studio has not marked this hamper available for enquiries yet.</p>}<p className="detail-disclaimer">Choose your favourite gifts and submit your order request. We’ll contact you with a personalised quotation based on current availability and pricing.</p><button className="button button-dark" onClick={() => add(item, "PACKAGE")} disabled={unavailable}>Add to order request <Plus size={17} /></button><div className="detail-note">No payment needed · just tell us what you have in mind.</div><Link className="text-link" href="/enquiry">Continue to order request <ArrowUpRight size={16} /></Link></div></div>
  </section>;
}
