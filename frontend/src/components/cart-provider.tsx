"use client";

import { createContext, useContext, useEffect, useMemo, useState } from "react";
import type { CatalogueItem } from "@/lib/contracts";

export type CartItem = {
  key: string;
  id: string;
  type: "PRODUCT" | "PACKAGE";
  name: string;
  imageUrl?: string;
  quantity: number;
  customizationDetails: string;
};

type CartContextValue = {
  items: CartItem[];
  add: (item: CatalogueItem, type: CartItem["type"]) => void;
  remove: (key: string) => void;
  quantity: (key: string, quantity: number) => void;
  customize: (key: string, customizationDetails: string) => void;
  clear: () => void;
  count: number;
};

const CartContext = createContext<CartContextValue | null>(null);
const STORAGE_KEY = "crafttory-enquiry-items";

export function CartProvider({ children }: { children: React.ReactNode }) {
  const [items, setItems] = useState<CartItem[]>([]);
  const [ready, setReady] = useState(false);

  useEffect(() => {
    const timer = window.setTimeout(() => {
      try {
        const saved = sessionStorage.getItem(STORAGE_KEY);
        if (saved) setItems(JSON.parse(saved) as CartItem[]);
      } catch {
        sessionStorage.removeItem(STORAGE_KEY);
      }
      setReady(true);
    }, 0);
    return () => window.clearTimeout(timer);
  }, []);

  useEffect(() => {
    if (ready) sessionStorage.setItem(STORAGE_KEY, JSON.stringify(items));
  }, [items, ready]);

  const value = useMemo<CartContextValue>(
    () => ({
      items,
      add(item, type) {
        const key = `${type}:${item.id}`;
        setItems((current) => {
          const exists = current.find((entry) => entry.key === key);
          if (exists) {
            return current.map((entry) =>
              entry.key === key ? { ...entry, quantity: entry.quantity + 1 } : entry,
            );
          }
          return [
            ...current,
            {
              key,
              id: item.id,
              type,
              name: item.name,
              imageUrl: item.imageUrl ?? item.image ?? undefined,
              quantity: 1,
              customizationDetails: "",
            },
          ];
        });
      },
      remove(key) {
        setItems((current) => current.filter((entry) => entry.key !== key));
      },
      quantity(key, quantity) {
        setItems((current) =>
          current.map((entry) =>
            entry.key === key ? { ...entry, quantity: Math.max(1, quantity) } : entry,
          ),
        );
      },
      customize(key, customizationDetails) {
        setItems((current) =>
          current.map((entry) =>
            entry.key === key ? { ...entry, customizationDetails } : entry,
          ),
        );
      },
      clear() {
        setItems([]);
      },
      count: items.reduce((total, item) => total + item.quantity, 0),
    }),
    [items],
  );
  return <CartContext.Provider value={value}>{children}</CartContext.Provider>;
}

export function useCart() {
  const context = useContext(CartContext);
  if (!context) throw new Error("useCart must be used within CartProvider");
  return context;
}
