"use client";

import Link from "next/link";
import Image from "next/image";
import { ArrowUpRight, Plus } from "lucide-react";
import { useEffect, useState } from "react";
import { catalogApi, ApiError } from "@/lib/api";
import type { CatalogueItem, Category } from "@/lib/contracts";
import { useCart } from "@/components/cart-provider";
import { Reveal } from "@/components/motion";

type Kind = "products" | "packages";
function isQuote(item: CatalogueItem) {
  return ["QUOTE", "QUOTE_ONLY"].includes(item.pricingType ?? item.pricingMode ?? "");
}
function priceText(item: CatalogueItem) {
  if (isQuote(item)) return "Made to order · enquire";
  if (item.price === null || item.price === undefined) return "Price on request";
  return new Intl.NumberFormat("en-IN", { style: "currency", currency: item.currencyCode || "INR", maximumFractionDigits: 0 }).format(Number(item.price));
}
function availabilityText(item: CatalogueItem) {
  const state = item.availability ?? item.availabilityStatus;
  if (state) return state.replaceAll("_", " ").toLowerCase().replace(/^\w/, (letter) => letter.toUpperCase());
  if (item.available === true || item.isAvailable === true) return "Available";
  if (item.available === false || item.isAvailable === false) return "Currently unavailable";
  return "";
}
function hrefFor(kind: Kind, item: CatalogueItem) {
  return `/${kind}/${encodeURIComponent(item.slug ?? item.id)}`;
}

export function CatalogCard({ item, kind, index = 0 }: { item: CatalogueItem; kind: Kind; index?: number }) {
  const { add } = useCart();
  const image = item.imageUrl ?? item.image;
  const href = hrefFor(kind, item);
  const description = item.shortDescription ?? item.description;
  return <Reveal delay={(index % 4) * 0.07}>
    <article className="catalog-card">
      <Link href={href} className={`catalog-image ${image ? "has-image" : ""}`} aria-label={`View ${item.name}`}>
        {image ? <Image src={image} alt="" fill sizes="(max-width: 600px) 48vw, (max-width: 1000px) 30vw, 25vw" unoptimized /> : <span aria-hidden="true" className="image-monogram">{item.name.slice(0, 1)}</span>}
        <span className="image-arrow"><ArrowUpRight size={17} /></span>
      </Link>
      <div className="catalog-card-copy">
        <div><span className="eyebrow">{typeof item.category === "string" ? item.category : item.category?.name ?? item.categoryName ?? (kind === "packages" ? "The gift edit" : "Thoughtful things")}</span><Link href={href}><h3>{item.name}</h3></Link></div>
        <button className="add-button" onClick={() => add(item, kind === "products" ? "PRODUCT" : "PACKAGE")} aria-label={`Add ${item.name} to enquiry`}><Plus size={17} /></button>
      </div>
      {description && <p className="card-description">{description}</p>}
      <div className="card-price">{priceText(item)}</div>
      {availabilityText(item) && <div className={`availability-note ${item.available === false || item.isAvailable === false ? "unavailable" : ""}`}>{availabilityText(item)}</div>}
    </article>
  </Reveal>;
}

export function CatalogGrid({ kind, limit, title, intro }: { kind: Kind; limit?: number; title?: string; intro?: string }) {
  const [items, setItems] = useState<CatalogueItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [categories, setCategories] = useState<Category[]>([]);
  const [categoryId, setCategoryId] = useState("");
  useEffect(() => {
    if (kind === "products") catalogApi.categories().then(setCategories).catch(() => setCategories([]));
  }, [kind]);
  useEffect(() => {
    let active = true;
    (kind === "products" ? catalogApi.products() : catalogApi.packages())
      .then((data) => { if (active) setItems(limit ? data.slice(0, limit) : data); })
      .catch((cause: unknown) => { if (active) setError(cause instanceof ApiError ? cause.message : "The collection could not be loaded."); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [kind, limit]);
  const filteredItems = categoryId ? items.filter((item) =>
    item.categoryId === categoryId ||
    (typeof item.category === "object" && item.category?.id === categoryId) ||
    (typeof item.category === "string" && categories.find((category) => category.id === categoryId)?.name === item.category) ||
    item.categoryName === categories.find((category) => category.id === categoryId)?.name,
  ) : items;

  return <section className="catalog-section">
    {title && <div className="section-heading"><div><span className="eyebrow">{kind === "packages" ? "Considered combinations" : "Objects with a little more meaning"}</span><h2>{title}</h2>{intro && <p>{intro}</p>}</div>{limit && <Link className="text-link" href={kind === "products" ? "/collections" : "/packages"}>Explore all <ArrowUpRight size={16} /></Link>}</div>}
    {kind === "products" && !limit && categories.length > 0 && <div className="catalog-filter"><label htmlFor="category-filter">Browse by category</label><select id="category-filter" value={categoryId} onChange={(event) => setCategoryId(event.target.value)}><option value="">All pieces</option>{categories.filter((category) => category.active !== false).map((category) => <option value={category.id} key={category.id}>{category.name}</option>)}</select></div>}
    {loading ? <div className="catalog-grid">{[1, 2, 3].map((n) => <div key={n} className="skeleton-card" aria-label="Loading catalogue"><div /><span /></div>)}</div> :
      error ? <div className="state-panel error-panel"><span className="eyebrow">A small pause</span><h3>We couldn’t bring the collection through.</h3><p>{error}</p><button className="button button-quiet" onClick={() => location.reload()}>Try again</button></div> :
      filteredItems.length ? <div className="catalog-grid">{filteredItems.map((item, index) => <CatalogCard key={item.id} item={item} kind={kind} index={index} />)}</div> :
      <div className="state-panel"><span className="eyebrow">A considered collection</span><h3>Something lovely is on its way.</h3><p>There are no available {kind === "products" ? "pieces" : "gift edits"} to show just yet. Please check back soon.</p></div>}
  </section>;
}
