export default {
  async fetch(request, env) {
    const headers = { "Access-Control-Allow-Origin": "*", "Access-Control-Allow-Methods": "POST, OPTIONS", "Access-Control-Allow-Headers": "Content-Type, Authorization", "Content-Type": "application/json; charset=utf-8" };
    if (request.method === "OPTIONS") return new Response(null, { headers });
    if (new URL(request.url).pathname !== "/search" || request.method !== "POST") return new Response(JSON.stringify({ error: "Not found" }), { status: 404, headers });
    if (!env.APP_ACCESS_TOKEN || request.headers.get("Authorization") !== "Bearer " + env.APP_ACCESS_TOKEN) return new Response(JSON.stringify({ error: "Unauthorized" }), { status: 401, headers });
    if (!env.BRAVE_API_KEY) return new Response(JSON.stringify({ error: "Search service is not configured" }), { status: 503, headers });
    try {
      const body = await request.json();
      const query = String(body.query || "").trim().slice(0, 500);
      const kind = body.kind === "businesses" ? "businesses" : "people";
      if (!query) return new Response(JSON.stringify({ error: "Search query is required" }), { status: 400, headers });
      const scoped = kind === "businesses" ? query + " کسب و کار شرکت اطلاعات تماس شماره تلفن" : query + " اطلاعات تماس حرفه‌ای شماره محل کار";
      const target = new URL("https://api.search.brave.com/res/v1/web/search");
      target.searchParams.set("q", scoped); target.searchParams.set("country", "IR"); target.searchParams.set("search_lang", "fa");
      target.searchParams.set("count", "12"); target.searchParams.set("safesearch", "moderate");
      const upstream = await fetch(target, { headers: { "X-Subscription-Token": env.BRAVE_API_KEY, "Accept": "application/json" } });
      if (!upstream.ok) return new Response(JSON.stringify({ error: "Search provider error: " + upstream.status }), { status: 502, headers });
      const data = await upstream.json();
      const phonePattern = /(?:\+?98|0098|0)?9[0-9۰-۹٠-٩]{9}|(?:\+?98|0098|0)?[1-8][0-9۰-۹٠-٩]{8,10}/g;
      const emailPattern = /[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}/gi;
      const results = (data.web?.results || []).map(row => {
        const text = [row.title, row.description, ...(row.extra_snippets || [])].join(" ");
        return { title: String(row.title || "").slice(0, 240), description: String(row.description || "").slice(0, 900),
          url: String(row.url || ""), phones: [...new Set(text.match(phonePattern) || [])].slice(0, 4),
          emails: [...new Set(text.match(emailPattern) || [])].slice(0, 3) };
      }).filter(row => row.url.startsWith("https://") || row.url.startsWith("http://"));
      return new Response(JSON.stringify({ results }), { headers });
    } catch { return new Response(JSON.stringify({ error: "Invalid request" }), { status: 400, headers }); }
  }
};
