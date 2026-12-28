function decodeHtml(value) {
  return value.replace(/&amp;/g, "&").replace(/&quot;/g, '"').replace(/&#x27;|&#39;/g, "'").replace(/&lt;/g, "<").replace(/&gt;/g, ">").replace(/&nbsp;/g, " ");
}
function stripTags(value) { return decodeHtml(value.replace(/<[^>]*>/g, " ").replace(/\s+/g, " ").trim()); }
function decodeRedirect(href) {
  try {
    const url = new URL(decodeHtml(href), "https://html.duckduckgo.com");
    return url.searchParams.get("uddg") ? decodeURIComponent(url.searchParams.get("uddg")) : url.href;
  } catch { return ""; }
}
export default {
  async fetch(request) {
    const headers = {
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "POST, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type",
      "Content-Type": "application/json; charset=utf-8"
    };
    if (request.method === "OPTIONS") return new Response(null, { headers });
    if (new URL(request.url).pathname !== "/search" || request.method !== "POST")
      return new Response(JSON.stringify({ error: "Not found" }), { status: 404, headers });
    try {
      const body = await request.json();
      const query = String(body.query || "").trim().slice(0, 400);
      const allowedKinds = new Set(["phone", "people", "businesses", "web"]);
      const kind = allowedKinds.has(body.kind) ? body.kind : "web";
      if (!query) return new Response(JSON.stringify({ error: "عبارت جست‌وجو خالی است." }), { status: 400, headers });
      const normalizedPhone = query.replace(/[۰-۹٠-٩]/g, digit => {
        const code = digit.charCodeAt(0);
        return String(code >= 0x06F0 && code <= 0x06F9 ? code - 0x06F0 : code - 0x0660);
      }).replace(/\D/g, "");
      if (kind === "phone" && (normalizedPhone.length < 7 || normalizedPhone.length > 15))
        return new Response(JSON.stringify({ error: "شماره تلفن معتبر نیست." }), { status: 400, headers });
      const terms = kind === "businesses"
        ? query + " اطلاعات تماس تلفن آدرس وب‌سایت"
        : kind === "people"
          ? query + " پروفایل حرفه‌ای اطلاعات تماس عمومی ایمیل شرکت"
          : kind === "phone"
            ? '"' + normalizedPhone + '" (شماره تماس OR کسب‌وکار OR مزاحم OR spam OR scam)'
            : query;
      const target = "https://html.duckduckgo.com/html/?q=" + encodeURIComponent(terms);
      const upstream = await fetch(target, {
        headers: {
          "User-Agent": "Mozilla/5.0 (compatible; PhoneDiscovery/1.0)",
          "Accept": "text/html,application/xhtml+xml"
        }
      });
      if (!upstream.ok) return new Response(JSON.stringify({ error: "موتور جست‌وجو موقتاً پاسخ‌گو نیست." }), { status: 502, headers });
      const html = await upstream.text();
      if (/anomaly-modal|bots use duckduckgo|select all squares/i.test(html))
        return new Response(JSON.stringify({ error: "محدودیت موقت موتور جست‌وجو فعال شده؛ کمی بعد دوباره تلاش کن." }), { status: 429, headers });
      const results = [];
      const blocks = html.split(/<div[^>]+class="[^"]*result[^"]*results_links[^"]*"[^>]*>/i).slice(1);
      const phonePattern = /(?:\+?98|0098|0)?9[0-9۰-۹٠-٩]{9}|(?:\+?98|0098|0)?[1-8][0-9۰-۹٠-٩]{8,10}/g;
      const emailPattern = /[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}/gi;
      for (const block of blocks.slice(0, 12)) {
        const linkMatch = block.match(/<a[^>]+class="[^"]*result__a[^"]*"[^>]+href="([^"]+)"[^>]*>([\s\S]*?)<\/a>/i);
        if (!linkMatch) continue;
        const url = decodeRedirect(linkMatch[1]);
        if (!/^https?:\/\//i.test(url)) continue;
        const snippetMatch = block.match(/<a[^>]+class="[^"]*result__snippet[^"]*"[^>]*>([\s\S]*?)<\/a>|<td[^>]+class="[^"]*result__snippet[^"]*"[^>]*>([\s\S]*?)<\/td>/i);
        const title = stripTags(linkMatch[2]).slice(0, 240);
        const description = stripTags(snippetMatch?.[1] || snippetMatch?.[2] || "").slice(0, 900);
        const searchable = title + " " + description;
        results.push({
          title, description, url,
          phones: [...new Set(searchable.match(phonePattern) || [])].slice(0, 4),
          emails: [...new Set(searchable.match(emailPattern) || [])].slice(0, 3)
        });
      }
      return new Response(JSON.stringify({ results }), { headers });
    } catch {
      return new Response(JSON.stringify({ error: "درخواست جست‌وجو نامعتبر بود." }), { status: 400, headers });
    }
  }
};
