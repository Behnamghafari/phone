function decodeHtml(value = "") {
  return value
    .replace(/&amp;/g, "&").replace(/&quot;/g, '"')
    .replace(/&#x27;|&#39;/g, "'").replace(/&lt;/g, "<")
    .replace(/&gt;/g, ">").replace(/&nbsp;/g, " ");
}
function stripTags(value = "") {
  return decodeHtml(value.replace(/<[^>]*>/g, " ").replace(/\s+/g, " ").trim());
}
function decodeRedirect(href) {
  try {
    const url = new URL(decodeHtml(href), "https://html.duckduckgo.com");
    return url.searchParams.get("uddg") ? decodeURIComponent(url.searchParams.get("uddg")) : url.href;
  } catch { return ""; }
}
function normalizePhone(value) {
  return value.replace(/[۰-۹٠-٩]/g, digit => {
    const code = digit.charCodeAt(0);
    return String(code >= 0x06F0 && code <= 0x06F9 ? code - 0x06F0 : code - 0x0660);
  }).replace(/\D/g, "");
}
function enrichResult(title, description, url) {
  const searchable = title + " " + description;
  const phonePattern = /(?:\+?98|0098|0)?9[0-9۰-۹٠-٩]{9}|(?:\+?98|0098|0)?[1-8][0-9۰-۹٠-٩]{8,10}/g;
  const emailPattern = /[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}/gi;
  return {
    title: stripTags(title).slice(0, 240) || "بدون عنوان",
    description: stripTags(description).slice(0, 900),
    url,
    phones: [...new Set(searchable.match(phonePattern) || [])].slice(0, 4),
    emails: [...new Set(searchable.match(emailPattern) || [])].slice(0, 3)
  };
}
async function searchDuckDuckGo(terms) {
  const response = await fetch("https://html.duckduckgo.com/html/?q=" + encodeURIComponent(terms), {
    headers: { "User-Agent": "Mozilla/5.0 (compatible; PhoneDiscovery/1.2)", "Accept": "text/html,application/xhtml+xml" },
    signal: AbortSignal.timeout(9000)
  });
  if (!response.ok) throw new Error("DDG_HTTP_" + response.status);
  const html = await response.text();
  if (/anomaly-modal|bots use duckduckgo|select all squares/i.test(html)) throw new Error("DDG_RATE_LIMIT");
  const results = [];
  const blocks = html.split(/<div[^>]+class="[^"]*result[^"]*results_links[^"]*"[^>]*>/i).slice(1);
  for (const block of blocks.slice(0, 12)) {
    const link = block.match(/<a[^>]+class="[^"]*result__a[^"]*"[^>]+href="([^"]+)"[^>]*>([\s\S]*?)<\/a>/i);
    if (!link) continue;
    const url = decodeRedirect(link[1]);
    if (!/^https?:\/\//i.test(url)) continue;
    const snippet = block.match(/<a[^>]+class="[^"]*result__snippet[^"]*"[^>]*>([\s\S]*?)<\/a>|<td[^>]+class="[^"]*result__snippet[^"]*"[^>]*>([\s\S]*?)<\/td>/i);
    results.push(enrichResult(link[2], snippet?.[1] || snippet?.[2] || "", url));
  }
  if (!results.length) throw new Error("DDG_EMPTY");
  return results;
}
function decodeXml(value = "") {
  return decodeHtml(value.replace(/<!\[CDATA\[([\s\S]*?)\]\]>/g, "$1"))
    .replace(/&#(\d+);/g, (_, n) => String.fromCodePoint(Number(n)))
    .replace(/&#x([0-9a-f]+);/gi, (_, n) => String.fromCodePoint(parseInt(n, 16)));
}
async function searchBingRss(terms) {
  const endpoint = "https://www.bing.com/search?format=rss&mkt=fa-IR&setlang=fa-IR&q=" + encodeURIComponent(terms);
  const response = await fetch(endpoint, {
    headers: { "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131 Safari/537.36", "Accept": "application/rss+xml, application/xml, text/xml" },
    signal: AbortSignal.timeout(9000)
  });
  if (!response.ok) throw new Error("BING_HTTP_" + response.status);
  const xml = await response.text();
  if (!/<rss[\s>]/i.test(xml)) throw new Error("BING_INVALID_FEED");
  const results = [];
  for (const match of xml.matchAll(/<item>([\s\S]*?)<\/item>/gi)) {
    const item = match[1];
    const titleMatch = item.match(/<title>([\s\S]*?)<\/title>/i);
    const descriptionMatch = item.match(/<description>([\s\S]*?)<\/description>/i);
    const linkTag = item.match(/<link>([\s\S]*?)<\/link>/i);
    // Bing RSS commonly places the URL as plain text between </title> and <description>,
    // rather than wrapping it in a <link> element.
    const afterTitle = titleMatch ? item.slice(titleMatch.index + titleMatch[0].length) : item;
    const inlineLink = afterTitle.match(/https?:\/\/[^\s<]+/i);
    const rawUrl = linkTag?.[1] || inlineLink?.[0] || "";
    const url = decodeXml(rawUrl).trim().replace(/[)>,"']+$/, "");
    if (!/^https?:\/\//i.test(url)) continue;
    results.push(enrichResult(
      decodeXml(titleMatch?.[1] || ""),
      decodeXml(descriptionMatch?.[1] || ""),
      url
    ));
    if (results.length >= 12) break;
  }
  if (!results.length) throw new Error("BING_EMPTY");
  return results;
}
export default {
  async fetch(request) {
    const headers = {
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "POST, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type",
      "Content-Type": "application/json; charset=utf-8",
      "Cache-Control": "no-store"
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
      const normalizedPhone = normalizePhone(query);
      if (kind === "phone" && (normalizedPhone.length < 7 || normalizedPhone.length > 15))
        return new Response(JSON.stringify({ error: "شماره تلفن معتبر نیست." }), { status: 400, headers });
      const terms = kind === "businesses"
        ? query + " اطلاعات تماس تلفن آدرس وب‌سایت"
        : kind === "people"
          ? query + " پروفایل حرفه‌ای اطلاعات تماس عمومی ایمیل شرکت"
          : kind === "phone"
            ? '"' + normalizedPhone + '" (شماره تماس OR کسب‌وکار OR مزاحم OR spam OR scam)'
            : query;
      let results;
      let provider;
      let ddgError = null;
      let bingError = null;
      try {
        results = await searchDuckDuckGo(terms);
        provider = "duckduckgo";
      } catch (error) {
        ddgError = error instanceof Error ? error.message : "DDG_UNKNOWN";
        try {
          results = await searchBingRss(terms);
          provider = "bing-rss";
        } catch (fallbackError) {
          bingError = fallbackError instanceof Error ? fallbackError.message : "BING_UNKNOWN";
          return new Response(JSON.stringify({
            error: "در حال حاضر موتورهای جست‌وجو پاسخ‌گو نیستند. چند دقیقه دیگر دوباره تلاش کن.",
            code: "SEARCH_PROVIDERS_UNAVAILABLE",
            providerErrors: { duckduckgo: ddgError, bing: bingError }
          }), { status: 503, headers });
        }
      }
      return new Response(JSON.stringify({
        results,
        provider,
        ...(ddgError ? { providerErrors: { duckduckgo: ddgError } } : {})
      }), { headers });
    } catch {
      return new Response(JSON.stringify({ error: "درخواست جست‌وجو نامعتبر بود." }), { status: 400, headers });
    }
  }
};
