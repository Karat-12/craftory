import { CatalogGrid } from "@/components/catalog";

export const metadata = { title: "Shop gifts" };

export default function CollectionsPage() {
  return <section className="page-wrap">
    <div className="collection-hero"><div className="collection-hero-copy"><span className="eyebrow">Individual gifts · chosen with care</span><h1>Shop <em>gifts.</em></h1><p>Browse individual gifts added by the studio, from keepsakes to personal touches. Choose your favourites and gather them in one order request. We’ll contact you with a personalised quotation based on current availability and pricing.</p></div><div className="collection-hero-mark" aria-hidden="true"><span>chosen</span><strong>with care</strong></div></div>
    <CatalogGrid kind="products" />
  </section>;
}
