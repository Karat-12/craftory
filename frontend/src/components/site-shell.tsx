"use client";

import Link from "next/link";
import { Menu, ShoppingBag, X } from "lucide-react";
import { useState } from "react";
import { useCart } from "@/components/cart-provider";

const navigation = [
  { href: "/collections", label: "Shop gifts" },
  { href: "/packages", label: "Gift hampers" },
  { href: "/enquiry", label: "Custom gifting" },
  { href: "/about", label: "Our story" },
];

export function SiteHeader() {
  const [open, setOpen] = useState(false);
  const { count } = useCart();
  return (
    <>
      <div className="announcement">Thoughtful gifts, considered with care <span>✳</span> A gifting studio in India</div>
      <header className="site-header">
        <Link className="wordmark" href="/" aria-label="Crafttory home">crafttory<span>®</span></Link>
        <nav className="desktop-nav" aria-label="Main navigation">
          {navigation.map((item) => <Link key={item.href} href={item.href}>{item.label}</Link>)}
        </nav>
        <div className="header-actions">
          <Link className="contact-link" href="/contact">Say hello</Link>
          <Link className="bag-link" href="/enquiry" aria-label={`Enquiry basket, ${count} items`}>
            <ShoppingBag size={18} strokeWidth={1.5} /><span>Enquiry</span><b>{count}</b>
          </Link>
          <button className="menu-toggle" onClick={() => setOpen(!open)} aria-expanded={open} aria-label={open ? "Close menu" : "Open menu"}>
            {open ? <X /> : <Menu />}
          </button>
        </div>
      </header>
      {open && <nav className="mobile-nav" aria-label="Mobile navigation">{navigation.map((item) => <Link key={item.href} href={item.href} onClick={() => setOpen(false)}>{item.label}</Link>)}<Link href="/contact" onClick={() => setOpen(false)}>Say hello</Link></nav>}
    </>
  );
}

export function SiteFooter() {
  return <footer className="site-footer">
    <div><Link className="wordmark footer-mark" href="/">crafttory<span>®</span></Link><p>Thoughtfully considered.<br />Lovingly put together.</p></div>
    <div className="footer-links"><Link href="/collections">Shop gifts</Link><Link href="/packages">Gift hampers</Link><Link href="/enquiry">Custom gifting</Link><Link href="/about">Our story</Link><Link href="/contact">Contact the studio</Link></div>
    <div className="footer-note">For the joy of giving<br />and being remembered.<br /><small>© Crafttory</small></div>
  </footer>;
}

export function SiteShell({ children }: { children: React.ReactNode }) {
  return <><SiteHeader /><main id="main-content" tabIndex={-1}>{children}</main><SiteFooter /></>;
}
