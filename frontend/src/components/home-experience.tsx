"use client";

import Image from "next/image";
import Link from "next/link";
import { ArrowDown, ArrowUpRight, Gift, Sparkles } from "lucide-react";
import { motion, useReducedMotion } from "framer-motion";
import { Fragment } from "react";
import { useEffect, useState } from "react";
import { CatalogCard } from "@/components/catalog";
import { ApiError, catalogApi } from "@/lib/api";
import type { CatalogueItem, Category } from "@/lib/contracts";

function Hero() {
  const reducedMotion = useReducedMotion();
  const words = ["Make", "their", "moment", "feel", "like", "them."];
  return <section className="home-hero">
    <motion.div
      className="home-hero-copy"
      initial={{ opacity: 0, y: 22 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: reducedMotion ? 0 : 0.75, ease: [0.22, 1, 0.36, 1] }}
    >
      <span className="eyebrow"><Sparkles size={13} /> Thoughtfully considered. Lovingly put together.</span>
      <h1 aria-label="Make their moment feel like them.">
        {words.map((word, index) => <Fragment key={word}><motion.span
          aria-hidden="true"
          initial={{ opacity: 0, y: 24 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: reducedMotion ? 0 : 0.7, delay: reducedMotion ? 0 : 0.12 + index * 0.09, ease: [0.22, 1, 0.36, 1] }}
        >{word}</motion.span>{index === 1 || index === 4 ? <br /> : index < words.length - 1 ? " " : null}</Fragment>)}
      </h1>
      <p>Thoughtful gifts, thoughtfully considered and lovingly put together for the people who matter most.</p>
      <div className="hero-cta">
        <Link className="button button-dark" href="/packages">Explore gift hampers <ArrowUpRight size={17} /></Link>
        <Link className="quiet-link" href="/collections">Shop gifts</Link>
      </div>
      <span className="home-hero-scroll"><ArrowDown size={14} /> A little lovely is waiting</span>
    </motion.div>

    <motion.figure
      className="gift-motion-figure"
      aria-label="Original animated Crafttory gifting scene: a ribbon comes loose, the box opens, tissue unfolds, and flowers, chocolates and a handwritten card appear."
      initial={{ clipPath: "inset(12% 0 12% 0 round 2px)", opacity: 0.7 }}
      animate={{ clipPath: "inset(0 0 0 0 round 2px)", opacity: 1 }}
      transition={{ duration: reducedMotion ? 0 : 1.1, delay: reducedMotion ? 0 : 0.15, ease: [0.22, 1, 0.36, 1] }}
    >
      <motion.div
        className="gift-scene-stage"
        animate={reducedMotion ? undefined : {
          scale: [1, 1.018, 1.006, 1],
          rotateZ: [0, 0.25, -0.15, 0],
          y: [0, -4, 1, 0],
        }}
        transition={{ duration: 9.2, repeat: Infinity, ease: "easeInOut", times: [0, 0.28, 0.72, 1] }}
      >
        <div className="gift-scene-glow" />
        <div className="gift-scene-shadow" />
        <div className="gift-interior">
          <div className="gift-tissue gift-tissue-left" />
          <div className="gift-tissue gift-tissue-right" />
          <div className="gift-tissue gift-tissue-lift" />
          <div className="gift-reveal-card"><span>for someone</span><strong>you adore</strong><small>with love, C.</small></div>
          <div className="gift-chocolates"><i /><i /><i /></div>
          <div className="gift-flower"><i /><i /><i /><i /><i /><b /></div>
        </div>
        <div className="gift-box-base"><span className="gift-box-ribbon" /></div>
        <div className="gift-lid"><span className="gift-lid-ribbon" /><span className="gift-bow"><i /><i /><b /></span></div>
        <div className="gift-ribbon-swish" aria-hidden="true" />
        <div className="gift-film-stamp">C<span>✳</span></div>
        <div className="gift-scene-confetti" aria-hidden="true">{Array.from({ length: 8 }, (_, index) => <i key={index} />)}</div>
        <div className="gift-scene-sparkles" aria-hidden="true"><i /><i /><i /><i /></div>
        <div className="gift-film-endmark">crafttory<small>thoughtfully, always</small></div>
        <div className="gift-scene-grain" />
      </motion.div>
      <figcaption><span className="film-status-dot" /> A little drama, wrapped up in love</figcaption>
    </motion.figure>
  </section>;
}

const giftingExperiences = [
  {
    href: "/collections",
    title: "Shop gifts",
    description: "Browse individual gifts and keepsakes currently offered by the studio.",
    image: "https://images.unsplash.com/photo-1549465220-1a8b9238cd48?auto=format&fit=crop&w=1000&q=85",
    alt: "An inspiration image of a thoughtfully wrapped gift",
    link: "Explore individual gifts",
  },
  {
    href: "/packages",
    title: "Gift hampers",
    description: "Explore configured combinations, with real contents and availability.",
    image: "https://images.unsplash.com/photo-1513201099705-a9746e1e201f?auto=format&fit=crop&w=1000&q=85",
    alt: "An inspiration image of a thoughtfully wrapped gift",
    link: "Discover gift hampers",
  },
  {
    href: "/enquiry",
    title: "Custom gifting",
    description: "Bring us an occasion, an idea or a budget and make it your own.",
    image: "https://images.unsplash.com/photo-1490750967868-88aa4486c946?auto=format&fit=crop&w=1000&q=85",
    alt: "Flowers arranged as gifting inspiration",
    link: "Plan something personal",
  },
];

function HomeExperience() {
  const [products, setProducts] = useState<CatalogueItem[]>([]);
  const [packages, setPackages] = useState<CatalogueItem[]>([]);
  const [categories, setCategories] = useState<Category[]>([]);
  const [productState, setProductState] = useState<"loading" | "ready" | "error">("loading");
  const [packageState, setPackageState] = useState<"loading" | "ready" | "error">("loading");
  const [productError, setProductError] = useState("");
  const [packageError, setPackageError] = useState("");
  const [categoryError, setCategoryError] = useState("");
  useEffect(() => {
    let active = true;
    catalogApi.categories()
      .then((result) => { if (active) setCategories(result.filter((category) => category.active !== false)); })
      .catch((cause: unknown) => {
        if (active) setCategoryError(cause instanceof ApiError
          ? cause.message
          : "Category labels could not be loaded.");
      });
    catalogApi.products({ page: 0, size: 3 })
      .then((page) => { if (active) setProducts(page.content); })
      .catch((cause: unknown) => {
        if (active) {
          setProductError(cause instanceof ApiError ? cause.message : "The collection could not be loaded.");
          setProductState("error");
        }
      })
      .finally(() => { if (active) setProductState((state) => state === "loading" ? "ready" : state); });
    catalogApi.packages({ page: 0, size: 3 })
      .then((page) => { if (active) setPackages(page.content); })
      .catch((cause: unknown) => {
        if (active) {
          setPackageError(cause instanceof ApiError ? cause.message : "Gift hampers could not be loaded.");
          setPackageState("error");
        }
      })
      .finally(() => { if (active) setPackageState((state) => state === "loading" ? "ready" : state); });
    return () => { active = false; };
  }, []);

  const storyItem = packages.find((item) => item.imageUrl ?? item.image) ?? products.find((item) => item.imageUrl ?? item.image);
  const storyImage = storyItem?.imageUrl ?? storyItem?.image
    ?? "https://images.unsplash.com/photo-1513201099705-a9746e1e201f?auto=format&fit=crop&w=1400&q=85";

  return <>
    <Hero />

    <section className="home-experiences" aria-labelledby="home-experiences-title">
      <div className="home-experiences-heading">
        <div><span className="eyebrow">A thoughtful place to begin</span><h2 id="home-experiences-title">Find your way to <em>the right gift.</em></h2></div>
        <p>Choose a little something, a considered hamper or a gift made around your idea.</p>
      </div>
      <div className="home-experience-grid">
        {giftingExperiences.map((experience, index) => <Link className="home-experience-card" href={experience.href} key={experience.title}>
          <div className="home-experience-image">
            <Image src={experience.image} alt={experience.alt} fill sizes="(max-width: 700px) 100vw, 33vw" unoptimized />
            <span className="home-experience-number">0{index + 1}</span>
          </div>
          <div className="home-experience-copy"><div><h3>{experience.title}</h3><p>{experience.description}</p></div><span className="text-link">{experience.link} <ArrowUpRight size={15} /></span></div>
        </Link>)}
      </div>
    </section>

    <section className="home-gift-edits" aria-labelledby="home-gift-edits-title">
      <div className="home-section-heading">
        <div><span className="eyebrow">Curated hampers · configured by the studio</span><h2 id="home-gift-edits-title">Gift hampers, <em>gathered with care.</em></h2></div>
        <Link className="text-link" href="/packages">Explore all gift hampers <ArrowUpRight size={16} /></Link>
      </div>
      <p className="home-section-intro">See each hamper’s contents and availability, then request a personalised quotation.</p>
      {categoryError && <p className="catalog-feedback" role="alert">Category labels are unavailable: {categoryError}</p>}
      {packageState === "loading" && <div className="catalog-grid home-package-grid" aria-label="Loading gift hampers">{[0, 1, 2].map((item) => <div className="skeleton-card" key={item}><div /><span /></div>)}</div>}
      {packageState === "error" && <div className="home-catalog-state home-catalog-state-compact" role="alert"><span className="eyebrow">A small pause</span><p>{packageError}</p><Link className="text-link" href="/packages">View gift hampers <ArrowUpRight size={15} /></Link></div>}
      {packageState === "ready" && packages.length > 0 && <div className="catalog-grid home-package-grid">
        {packages.map((item, index) => <CatalogCard key={item.id} item={item} kind="packages" index={index} categories={categories} />)}
      </div>}
      {packageState === "ready" && packages.length === 0 && <div className="home-catalog-state home-catalog-state-compact">
        <span className="eyebrow">Configured by the studio</span>
        <p>There are no gift hampers to explore just yet. Configured hampers will appear here with their real contents and current availability.</p>
        <div className="catalogue-empty-actions">
          <Link className="text-link" href="/packages">Browse gift hampers <ArrowUpRight size={15} /></Link>
          <Link className="text-link" href="/enquiry">Request custom gifting <ArrowUpRight size={15} /></Link>
        </div>
      </div>}
    </section>

    <section className="home-products" aria-labelledby="home-products-title">
      <div className="home-section-heading">
        <div><span className="eyebrow">Individual gifts · from the studio</span><h2 id="home-products-title">Little things,<br /><em>lasting meaning.</em></h2><p className="home-section-intro">Browse individual gifts currently listed by the studio.</p></div>
        <Link className="text-link" href="/collections">Shop all gifts <ArrowUpRight size={16} /></Link>
      </div>
      {productState === "loading" ? <div className="home-product-grid" aria-label="Loading collection">{[0, 1, 2].map((item) => <div className="home-product-skeleton" key={item}><span /></div>)}</div> :
        productState === "error" ? <div className="home-catalog-state home-catalog-state-compact" role="alert"><span className="eyebrow">A small pause</span><p>{productError}</p><Link className="text-link" href="/collections">Visit the collection <ArrowUpRight size={15} /></Link></div> :
        products.length ? <div className="home-product-grid">{products.map((item, index) => <CatalogCard key={item.id} item={item} kind="products" index={index} categories={categories} />)}</div> :
        <div className="home-catalog-state home-catalog-state-compact"><span className="eyebrow">Individual gifts, added by the studio</span><p>There are no individual gifts to browse yet. Ask us about something personal or check back as the catalogue grows.</p><div className="catalogue-empty-actions"><Link className="text-link" href="/collections">Visit Shop Gifts <ArrowUpRight size={15} /></Link><Link className="text-link" href="/enquiry">Plan a custom gift <ArrowUpRight size={15} /></Link></div></div>}
    </section>

    <section className="home-crafttory-touch" aria-labelledby="home-touch-title">
      <div className="home-touch-intro"><span className="eyebrow">The details that make it yours</span><h2 id="home-touch-title">A little care, <em>in every detail.</em></h2><p>Beautiful wrapping, a note in your words, and the finishing touches that make giving feel personal.</p><Link className="text-link" href="/about">Discover our approach <ArrowUpRight size={15} /></Link></div>
      <div className="home-touch-gallery">
        <figure><Image src="https://images.unsplash.com/photo-1549465220-1a8b9238cd48?auto=format&fit=crop&w=900&q=85" alt="Gift-wrapping inspiration with a ribbon and thoughtful presentation" fill sizes="(max-width: 700px) 100vw, 28vw" unoptimized /><figcaption>Beautifully wrapped</figcaption></figure>
        <figure><Image src="https://images.unsplash.com/photo-1490750967868-88aa4486c946?auto=format&fit=crop&w=900&q=85" alt="Flowers arranged as a thoughtful gifting detail" fill sizes="(max-width: 700px) 100vw, 28vw" unoptimized /><figcaption>A thoughtful extra</figcaption></figure>
        <figure><Image src="https://images.unsplash.com/photo-1513201099705-a9746e1e201f?auto=format&fit=crop&w=900&q=85" alt="A handwritten card as inspiration for a personal gift note" fill sizes="(max-width: 700px) 100vw, 28vw" unoptimized /><figcaption>A note from you</figcaption></figure>
      </div>
    </section>

    <section className="home-occasion-inspiration" aria-labelledby="home-occasion-title">
      <div><span className="eyebrow">A moment worth marking</span><h2 id="home-occasion-title">Begin with the <em>occasion.</em></h2></div>
      <nav aria-label="Choose an occasion">
        <Link href="/enquiry?occasion=Birthday">Birthday <ArrowUpRight size={15} /></Link>
        <Link href="/enquiry?occasion=Anniversary">Anniversary <ArrowUpRight size={15} /></Link>
        <Link href="/enquiry?occasion=Thank%20you">Thank you <ArrowUpRight size={15} /></Link>
        <Link href="/enquiry?occasion=New%20beginnings">New beginnings <ArrowUpRight size={15} /></Link>
        <Link href="/enquiry?occasion=Just%20because">Just because <ArrowUpRight size={15} /></Link>
      </nav>
    </section>

    <section className="home-custom-gifting">
      <div className="home-custom-gifting-visual">
        <Image src="https://images.unsplash.com/photo-1513883049090-d0b7439799bf?auto=format&fit=crop&w=1100&q=85" alt="A hand writing a personal note for a gift" fill sizes="(max-width: 700px) 100vw, 40vw" unoptimized />
        <span><Gift size={15} /> Made around your idea</span>
      </div>
      <div className="home-custom-gifting-copy">
        <span className="eyebrow">Custom gifting · made around your idea</span>
        <h2>Something that feels <em>entirely theirs.</em></h2>
        <p>Have something special in mind? Tell us your idea, and let us bring it together.</p>
      </div>
      <div className="home-custom-gifting-detail">
        <p>Share the occasion, recipient, preferred gifts, flowers, chocolates or card, plus your budget, delivery preferences and personal touches.</p>
        <Link className="button button-dark" href="/enquiry">Plan a custom gift <ArrowUpRight size={16} /></Link>
      </div>
    </section>

    <section className="home-story has-image">
      <div className="home-story-image">
        <Image src={storyImage} alt={storyItem?.imageAlt || storyItem?.name || "Gift-wrapping inspiration"} fill
          sizes="(max-width: 700px) 100vw, 55vw" unoptimized />
        <span className="home-story-caption">{storyItem?.name ?? "A gifting detail, thoughtfully arranged"}</span>
      </div>
      <div className="home-story-copy"><span className="eyebrow">A gift is a feeling, first</span><h2>It’s the little<br /><em>details</em> that stay.</h2><p>A ribbon tied just so. A note that sounds like you. A small surprise nestled beside the thing they came for.</p><Link className="button button-outline" href="/about">The Crafttory story <ArrowUpRight size={16} /></Link></div>
    </section>

    <section className="home-closing">
      <span className="eyebrow">Your next lovely moment</span>
      <h2>Someone came to mind,<br /><em>didn’t they?</em></h2>
      <Link className="button button-dark" href="/enquiry">Tell us who it’s for <ArrowUpRight size={16} /></Link>
      <span className="home-closing-flower" aria-hidden="true">✳</span>
    </section>
  </>;
}

export { HomeExperience };
