"use client";

import Link from "next/link";
import { ArrowLeft, ArrowUpRight } from "lucide-react";
import { FormEvent, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { ApiError, adminApi } from "@/lib/api";
import { getAdminToken, saveAdminToken } from "@/components/admin-ui";

export default function AdminLoginPage() {
  const router = useRouter();
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  useEffect(() => { if (getAdminToken()) router.replace("/admin"); }, [router]);
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    setLoading(true);
    const form = new FormData(event.currentTarget);
    try {
      const result = await adminApi.login(String(form.get("email")), String(form.get("password")));
      saveAdminToken(result.accessToken);
      router.replace("/admin");
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "We couldn’t sign you in. Please try again.");
    } finally {
      setLoading(false);
    }
  }
  return <main className="admin-login" id="main-content" tabIndex={-1}>
    <div className="admin-login-art"><Link className="wordmark" href="/">crafttory<span>®</span></Link><div><span className="eyebrow">A thoughtful little studio</span><h1>Good things<br />are <em>happening.</em></h1><p>The place where lovely things come together.</p></div><Link className="quiet-link" href="/"><ArrowLeft size={15} /> Back to the storefront</Link></div>
    <section className="login-panel"><span className="eyebrow">Studio desk</span><h2>Welcome back.</h2><p>Sign in to see what’s happening at Crafttory.</p><form onSubmit={submit}><label className="field-label">Email address<input name="email" type="email" required autoComplete="username" /></label><label className="field-label">Password<input name="password" type="password" required autoComplete="current-password" /></label>{error && <div role="alert" className="form-error">{error}</div>}<button className="button button-dark" disabled={loading}>{loading ? "Signing in…" : "Sign in"} <ArrowUpRight size={16} /></button></form><small>Protected admin access · Customer accounts are not available.</small></section>
  </main>;
}
