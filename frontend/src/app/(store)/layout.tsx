import { CartProvider } from "@/components/cart-provider";
import { SiteShell } from "@/components/site-shell";
import type { ReactNode } from "react";

export default function StoreLayout({ children }: { children: ReactNode }) {
  return <CartProvider><SiteShell>{children}</SiteShell></CartProvider>;
}
