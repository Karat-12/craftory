"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { LogOut, Menu, X } from "lucide-react";
import { useEffect, useState } from "react";
import type { EnquiryStatus } from "@/lib/contracts";

const TOKEN_KEY = "crafttory-admin-token";
const links = [
  { href: "/admin", label: "Overview" },
  { href: "/admin/enquiries", label: "Enquiries" },
  { href: "/admin/financials", label: "Financials & reports" },
  { href: "/admin/categories", label: "Categories" },
  { href: "/admin/products", label: "Products" },
  { href: "/admin/packages", label: "Gift packages" },
  { href: "/admin/settings", label: "Store settings" },
];

export function getAdminToken() {
  if (typeof window === "undefined") return null;
  return sessionStorage.getItem(TOKEN_KEY);
}

export function saveAdminToken(token: string) {
  sessionStorage.setItem(TOKEN_KEY, token);
}

export function clearAdminToken() {
  sessionStorage.removeItem(TOKEN_KEY);
}

export function StatusTag({ status }: { status: EnquiryStatus }) {
  return <span className={`status-tag status-${status.toLowerCase()}`}>{status.replace("_", " ")}</span>;
}

export function AdminGuard({ children }: { children: React.ReactNode }) {
  const [ready, setReady] = useState(false);
  const router = useRouter();
  useEffect(() => {
    const timer = window.setTimeout(() => {
      if (!getAdminToken()) router.replace("/admin/login");
      else setReady(true);
    }, 0);
    return () => window.clearTimeout(timer);
  }, [router]);
  if (!ready) return <div className="admin-loading"><span className="eyebrow">Preparing your workspace…</span></div>;
  return <>{children}</>;
}

export function AdminLayout({ children }: { children: React.ReactNode }) {
  const router = useRouter();
  const [mobileOpen, setMobileOpen] = useState(false);
  return <div className="admin-shell">
    <aside className={`admin-sidebar ${mobileOpen ? "open" : ""}`}>
      <Link href="/admin" className="wordmark admin-wordmark">crafttory<span>®</span></Link>
      <span className="admin-overline">STUDIO DESK</span>
      <nav aria-label="Admin navigation">{links.map((link) => <Link href={link.href} key={link.href} onClick={() => setMobileOpen(false)}>{link.label}</Link>)}</nav>
      <button className="admin-logout" onClick={() => { clearAdminToken(); router.replace("/admin/login"); }}><LogOut size={15} /> Sign out</button>
    </aside>
    {mobileOpen && <button className="admin-scrim" aria-label="Close navigation" onClick={() => setMobileOpen(false)} />}
    <div className="admin-main">
      <header className="admin-topbar"><button className="admin-menu" onClick={() => setMobileOpen(!mobileOpen)} aria-label={mobileOpen ? "Close menu" : "Open menu"}>{mobileOpen ? <X /> : <Menu />}</button><span>Crafttory <i>/</i> Studio desk</span><span className="admin-avatar">C</span></header>
      <main id="main-content" className="admin-content" tabIndex={-1}>{children}</main>
    </div>
  </div>;
}
