"use client";

import Link from "next/link";
import Image from "next/image";
import { ArrowLeft, ArrowUpRight, Plus } from "lucide-react";
import { useParams } from "next/navigation";
import { Suspense, useEffect, useState } from "react";
import { ApiError, catalogApi } from "@/lib/api";
import type { CatalogueItem } from "@/lib/contracts";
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
      .catch((cause: unknown) => { if (active) setError(cause instanceof ApiError ? cause.message : "This gift edit is not available right now."); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [slug]);
  if (loading) return <section className="detail-state"><div className="skeleton-detail" /><span className="eyebrow">Finding the details…</span></section>;
  if (!item || error) return <section className="detail-state"><span className="eyebrow">A small pause</span><h1>We couldn’t find this gift edit.</h1><p>{error}</p><Link className="text-link" href="/packages">Back to gift edits <ArrowLeft size={16} /></Link></section>;
  const quote = ["QUOTE", "QUOTE_ONLY"].includes(item.pricingType ?? item.pricingMode ?? "");
  const price = item.price == null ? "Price on request" : new Intl.NumberFormat("en-IN", { style: "currency", currency: item.currencyCode || "INR", maximumFractionDigits: 0 }).format(Number(item.price));
  const image = item.imageUrl ?? item.image;
  const components = item.contents ?? item.components ?? item.packageItems ?? item.items ?? [];
  const availability = item.availability ?? item.availabilityStatus ?? (item.available === true || item.isAvailable === true ? "Available" : item.available === false || item.isAvailable === false ? "Currently unavailable" : "");
  return <section className="detail-page">
    <Link className="back-link" href="/packages"><ArrowLeft size={15} /> Gift edits</Link>
    <div className="detail-layout"><div className={`detail-image ${image ? "has-image" : ""}`}>{image ? <Image src={image} alt={item.name} fill sizes="(max-width: 600px) 100vw, 55vw" unoptimized /> : <span>{item.name.slice(0, 1)}</span>}</div><div className="detail-copy"><span className="eyebrow">A considered gift edit</span><h1>{item.name}<em>.</em></h1><p>{item.description ?? "A thoughtful combination, gathered with care. Each detail can be discussed and made personal."}</p><div className="detail-price">{quote ? "Made to order · enquire" : price}</div>{availability && <div className="detail-availability">{availability}</div>}{components.length > 0 && <div className="contents-list"><span className="eyebrow">A little of what’s inside</span>{components.map((component, index) => <p key={component.id ?? `${component.name}-${index}`}><span>✳</span>{component.name}{component.quantityPerPackage && component.quantityPerPackage > 1 ? ` · ${component.quantityPerPackage}` : ""}</p>)}</div>}<p className="detail-disclaimer">{quote ? "We’ll be delighted to help with a personal quote." : "Price shown is indicative. We’ll confirm availability and details with you before anything is final."}</p><button className="button button-dark" onClick={() => add(item, "PACKAGE")}>Add to enquiry <Plus size={17} /></button><div className="detail-note">No payment needed · just tell us what you have in mind.</div><Link className="text-link" href="/enquiry">Continue to enquiry <ArrowUpRight size={16} /></Link></div></div>
  </section>;
}
