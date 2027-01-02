import type { CatalogueItem } from "@/lib/contracts";

export function catalogueAvailability(item: CatalogueItem) {
  const status = item.availability ?? item.availabilityStatus;
  if (status) return status.replaceAll("_", " ").toLowerCase().replace(/^\w/, (letter) => letter.toUpperCase());
  if (item.available === true || item.isAvailable === true) return "Available";
  if (item.available === false || item.isAvailable === false) return "Currently unavailable";
  return "";
}

export function isCatalogueUnavailable(item: CatalogueItem) {
  const status = (item.availability ?? item.availabilityStatus)?.toUpperCase();
  return item.available === false || item.isAvailable === false
    || ["UNAVAILABLE", "OUT_OF_STOCK", "SOLD_OUT", "INACTIVE", "DISCONTINUED", "NOT_AVAILABLE"].includes(status ?? "");
}

export function isCatalogueAvailable(item: CatalogueItem) {
  const status = (item.availability ?? item.availabilityStatus)?.toUpperCase();
  return item.available === true || item.isAvailable === true || status === "AVAILABLE" || status === "IN_STOCK";
}
