import { CartProvider } from "@/components/cart-provider";
import type { ReactNode } from "react";

export default function AdminRouteLayout({ children }: { children: ReactNode }) {
  return <CartProvider>{children}</CartProvider>;
}
