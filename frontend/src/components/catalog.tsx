"use client";

import Link from "next/link";
import Image from "next/image";
import { ArrowUpRight, Gift, Plus } from "lucide-react";
import { useEffect, useState } from "react";
import { catalogApi, ApiError } from "@/lib/api";
import type { CatalogueItem, Category, PageResponse } from "@/lib/contracts";
import { catalogueAvailability, isCatalogueAvailable, isCatalogueUnavailable } from "@/lib/catalogue-display";
import { useCart } from "@/components/cart-provider";
import { Reveal } from "@/components/motion";

type Kind = "products" | "packages";
const PAGE_SIZE = 12;

function hrefFor(kind: Kind, item: CatalogueItem) {
  return `/${kind}/${encodeURIComponent(item.slug ?? item.id)}`;
}

function categoryLabel(item: CatalogueItem, kind: Kind, categories: Category[]) {
  if (typeof item.category === "string") return item.category;
  return item.category?.name
    ?? item.categoryName
    ?? categories.find((category) => category.id === item.categoryId)?.name
    ?? (kind === "packages" ? "Gift hamper" : "Individual gift");
}

export function CatalogCard({
  item,
  kind,
  index = 0,
  categories = [],
}: {
  item: CatalogueItem;
  kind: Kind;
  index?: number;
  categories?: Category[];
}) {
  const { add } = useCart();
  const image = item.imageUrl ?? item.image;
  const href = hrefFor(kind, item);
  const description = item.shortDescription ?? item.description;
  const unavailable = isCatalogueUnavailable(item);
  const components = item.components ?? item.contents ?? item.packageItems ?? item.items ?? [];
  const needsVariantSelection = kind === "products" && (item.variants?.length ?? 0) > 0;
  const cannotEnquire = unavailable || needsVariantSelection
    || (kind === "packages" && (components.length === 0 || !isCatalogueAvailable(item)));

  return <Reveal delay={(index % 4) * 0.07} className={`catalog-card-wrap catalog-card-wrap-${index % 4}`}>
    <article className={`catalog-card ${kind === "packages" ? "package-card" : "product-card"}`}>
      <Link href={href} className={`catalog-image ${image ? "has-image" : "no-image"}`} aria-label={`View ${item.name}`}>
        {image
          ? <Image src={image} alt={item.imageAlt || item.name} fill sizes="(max-width: 600px) 48vw, (max-width: 1000px) 30vw, 25vw" unoptimized />
          : <span className="catalog-art-fallback" aria-hidden="true"><Gift size={36} strokeWidth={1} /><span>A gift, gathered with care</span></span>}
        {item.featured && <span className="catalog-featured-badge">Featured</span>}
        <span className="image-arrow"><ArrowUpRight size={17} /></span>
      </Link>
      <div className="catalog-card-copy">
        <div>
          <span className="eyebrow">{categoryLabel(item, kind, categories)}</span>
          <Link href={href}><h3>{item.name}</h3></Link>
        </div>
        <button
          className="add-button"
          onClick={() => add(item, kind === "products" ? "PRODUCT" : "PACKAGE")}
          aria-label={needsVariantSelection ? `Choose options for ${item.name}` : `Add ${item.name} to order request`}
          disabled={cannotEnquire}
        ><Plus size={17} /></button>
      </div>
      {description && <p className="card-description">{description}</p>}
      {kind === "packages" && components.length > 0 && <ul className="catalog-card-contents" aria-label="Package contents">
        {components.slice(0, 5).map((component, componentIndex) => {
          const quantity = component.quantityPerPackage ?? component.quantity ?? 1;
          return <li key={component.id ?? `${component.name}-${componentIndex}`}>
            {component.name}{quantity > 1 ? ` · ${quantity}` : ""}
          </li>;
        })}
        {components.length > 5 && <li>And {components.length - 5} more</li>}
      </ul>}
      {kind === "packages" && components.length === 0 && <p className="package-contents-pending">Contents are being configured; this hamper is not yet available to enquire about.</p>}
      {needsVariantSelection && <p className="availability-note">Choose an option from the product details to add this gift.</p>}
      <div className="card-price">Personalised quotation</div>
      {catalogueAvailability(item) && <div className={`availability-note ${unavailable ? "unavailable" : ""}`}>
        {catalogueAvailability(item)}
      </div>}
      {kind === "packages" && cannotEnquire && !unavailable && <div className="availability-note unavailable">Not available to enquire yet</div>}
      {kind === "packages" && <Link className="catalog-card-explore" href={href}>
        Explore gift hamper <ArrowUpRight size={14} />
      </Link>}
    </article>
  </Reveal>;
}

export function CatalogGrid({ kind, limit, title, intro }: {
  kind: Kind;
  limit?: number;
  title?: string;
  intro?: string;
}) {
  const [items, setItems] = useState<CatalogueItem[]>([]);
  const [pageInfo, setPageInfo] = useState<PageResponse<CatalogueItem> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [categories, setCategories] = useState<Category[]>([]);
  const [categoryError, setCategoryError] = useState("");
  const [categoryId, setCategoryId] = useState("");
  const [pageIndex, setPageIndex] = useState(0);
  const [retry, setRetry] = useState(0);
  const [categoryRetry, setCategoryRetry] = useState(0);

  function startLoading() {
    setLoading(true);
    setError("");
  }

  useEffect(() => {
    let active = true;
    catalogApi.categories()
      .then(async (result) => {
        const activeCategories = result.filter((category) => category.active !== false);
        if (kind !== "products") {
          if (active) setCategories(activeCategories);
          return;
        }
        const categoriesWithProducts = await Promise.all(activeCategories.map(async (category) => {
          const page = await catalogApi.products({ page: 0, size: 1, categoryId: category.id });
          return page.totalElements > 0 ? category : null;
        }));
        if (active) setCategories(categoriesWithProducts.filter((category): category is Category => category !== null));
      })
      .catch((cause: unknown) => {
        if (active) setCategoryError(cause instanceof ApiError
          ? cause.message
          : "Product categories could not be loaded.");
      });
    return () => { active = false; };
  }, [kind, categoryRetry]);

  useEffect(() => {
    let active = true;
    const page = limit ? 0 : pageIndex;
    const size = limit ?? PAGE_SIZE;
    const request = kind === "products"
      ? catalogApi.products({ page, size, categoryId: categoryId || undefined })
      : catalogApi.packages({ page, size });
    request
      .then((result) => {
        if (!active) return;
        setItems(result.content);
        setPageInfo(result);
      })
      .catch((cause: unknown) => {
        if (active) setError(cause instanceof ApiError
          ? cause.message
          : "The catalogue could not be loaded.");
      })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [kind, limit, categoryId, pageIndex, retry]);

  const firstItem = pageInfo && items.length > 0 ? pageInfo.page * pageInfo.size + 1 : 0;
  const lastItem = pageInfo ? Math.min((pageInfo.page + 1) * pageInfo.size, pageInfo.totalElements) : 0;

  return <section className="catalog-section">
    {title && <div className="section-heading"><div>
      <span className="eyebrow">{kind === "packages" ? "Considered combinations" : "Objects with a little more meaning"}</span>
      <h2>{title}</h2>
      {intro && <p>{intro}</p>}
    </div>{limit && <Link className="text-link" href={kind === "products" ? "/collections" : "/packages"}>
      Explore all <ArrowUpRight size={16} />
    </Link>}</div>}

    {!limit && <div className="catalog-controls">
      {kind === "products" && <nav className="catalog-categories" aria-label="Filter products by category">
        <button type="button" className={!categoryId ? "active" : ""} aria-pressed={!categoryId}
          onClick={() => { startLoading(); setCategoryId(""); setPageIndex(0); }}>All pieces</button>
        {categories.map((category) => <button type="button" key={category.id}
          className={categoryId === category.id ? "active" : ""}
          aria-pressed={categoryId === category.id}
          onClick={() => { startLoading(); setCategoryId(category.id); setPageIndex(0); }}>
          {category.name}
        </button>)}
      </nav>}
    </div>}

    {categoryError && <p className="catalog-feedback" role="alert">
      Category labels are unavailable: {categoryError}{" "}
      <button type="button" className="text-link" onClick={() => {
        setCategoryError("");
        setCategoryRetry((value) => value + 1);
      }}>Try categories again</button>
    </p>}

    {loading ? <div className="catalog-grid">{[1, 2, 3].map((n) =>
      <div key={n} className="skeleton-card" aria-label="Loading catalogue"><div /><span /></div>)}</div> :
      error ? <div className="state-panel error-panel" role="alert">
        <span className="eyebrow">A small pause</span>
        <h3>We couldn’t bring the catalogue through.</h3>
        <p>{error}</p>
        <button className="button button-quiet" onClick={() => { startLoading(); setRetry((value) => value + 1); }}>Try again</button>
      </div> :
      items.length ? <>
        <div className="catalog-grid">{items.map((item, index) =>
          <CatalogCard key={item.id} item={item} kind={kind} index={index} categories={categories} />)}</div>
        {!limit && pageInfo && pageInfo.totalPages > 1 && <div className="catalog-pagination">
          <span aria-live="polite">Showing {firstItem}–{lastItem} of {pageInfo.totalElements}</span>
          <div>
            <button type="button" className="button button-quiet" disabled={pageIndex === 0}
              onClick={() => { startLoading(); setPageIndex((value) => Math.max(0, value - 1)); }}>Previous</button>
            <span>Page {pageIndex + 1} of {pageInfo.totalPages}</span>
            <button type="button" className="button button-quiet" disabled={pageIndex + 1 >= pageInfo.totalPages}
              onClick={() => { startLoading(); setPageIndex((value) => value + 1); }}>Next</button>
          </div>
        </div>}
      </> :
      kind === "packages" ? <div className="catalogue-empty-state">
        <span className="catalog-empty-art" aria-hidden="true"><Gift size={42} strokeWidth={1} /></span>
        <span className="eyebrow">Gift hampers · curated with care</span>
        <h3>Our hampers are being thoughtfully put together.</h3>
        <p>As soon as the studio has configured a hamper, its contents, photography and availability will appear here.</p>
        <div className="catalogue-empty-actions">
          <Link className="text-link" href="/collections">Browse individual pieces <ArrowUpRight size={16} /></Link>
          <Link className="text-link" href="/enquiry">Request custom gifting <ArrowUpRight size={16} /></Link>
        </div>
      </div> :
      categoryId ? <div className="catalogue-empty-state">
        <span className="eyebrow">Shop gifts</span>
        <h3>No available pieces in this category.</h3>
        <button type="button" className="text-link" onClick={() => { startLoading(); setCategoryId(""); setPageIndex(0); }}>
          View all pieces <ArrowUpRight size={16} />
        </button>
      </div> :
      <div className="catalogue-empty-state">
        <span className="catalog-empty-art" aria-hidden="true"><Gift size={42} strokeWidth={1} /></span>
        <span className="eyebrow">A little something, made personal</span>
        <h3>We’re getting the individual gifts ready.</h3>
        <p>There aren’t any individual gifts to browse just yet. Tell us about the person and occasion, and we can help you plan something thoughtful in the meantime.</p>
        <div className="catalogue-empty-actions">
          <Link className="text-link" href="/enquiry">Plan a custom gift <ArrowUpRight size={16} /></Link>
          <Link className="text-link" href="/contact">Contact the studio <ArrowUpRight size={16} /></Link>
        </div>
      </div>}
  </section>;
}
