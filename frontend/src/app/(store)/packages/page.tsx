import { CatalogGrid } from "@/components/catalog";

export const metadata = { title: "Gift hampers" };

export default function PackagesPage() {
  return <section className="page-wrap">
    <div className="package-hero"><div><span className="eyebrow">Curated hampers · made to feel personal</span><h1>Gift <em>hampers.</em></h1></div><p>Thoughtfully gathered combinations, with contents and availability set by the studio. Send an order request and we’ll prepare a personalised quotation.</p><div className="package-hero-seal">CURATED<br /><small>for you</small></div></div>
    <CatalogGrid kind="packages" />
  </section>;
}
