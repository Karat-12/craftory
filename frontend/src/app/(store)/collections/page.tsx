import { CatalogGrid } from "@/components/catalog";

export const metadata = { title: "The collection | Crafttory" };

export default function CollectionsPage() {
  return <section className="page-wrap">
    <div className="page-intro"><span className="eyebrow">Objects with a little more meaning</span><h1>The <em>collection.</em></h1><p>Thoughtful pieces for all the ways we show up for one another. Each one is selected and described by our team.</p></div>
    <CatalogGrid kind="products" />
  </section>;
}
