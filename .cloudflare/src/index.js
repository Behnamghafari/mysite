const cors = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, POST, PUT, OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type, Authorization",
  "Content-Type": "application/json; charset=utf-8",
};

function reply(data, status = 200) {
  return new Response(JSON.stringify(data), { status, headers: cors });
}

function slugify(value) {
  const s = value.normalize("NFKD").toLowerCase()
    .replace(/[^a-z0-9]+/g, "_").replace(/^_+|_+$/g, "").slice(0, 24);
  return /^[a-z]/.test(s) ? s : "app_" + s;
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (request.method === "OPTIONS") return new Response(null, { headers: cors });

    if (request.method === "POST" && url.pathname === "/api/build") {
      let body;
      try { body = await request.json(); } catch { return reply({ error: "Invalid JSON" }, 400); }
      const name = String(body.name || "").trim();
      const siteUrl = String(body.url || "").trim();
      const icon = String(body.icon || "general");
      if (name.length < 2 || name.length > 40) return reply({ error: "نام برنامه باید بین ۲ تا ۴۰ نویسه باشد." }, 400);
      let parsed;
      try { parsed = new URL(siteUrl); } catch { return reply({ error: "آدرس سایت معتبر نیست." }, 400); }
      if (parsed.protocol !== "https:" || parsed.username || parsed.password) return reply({ error: "فقط آدرس HTTPS مجاز است." }, 400);
      const icons = ["general","shop","cafe","fashion","beauty","medical","home","education","auto","business","tech","travel","sports"];
      if (!icons.includes(icon)) return reply({ error: "آیکون نامعتبر است." }, 400);

      const ip = request.headers.get("CF-Connecting-IP") || "unknown";
      const ipKey = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(ip));
      const ipHash = [...new Uint8Array(ipKey)].map(x => x.toString(16).padStart(2,"0")).join("");
      if (await env.BUILDS.get("rate:" + ipHash)) return reply({ error: "برای جلوگیری از استفادهٔ بی‌رویه، کمی بعد دوباره تلاش کن." }, 429);

      const buildId = crypto.randomUUID();
      await env.BUILDS.put("build:" + buildId, JSON.stringify({ status: "queued", createdAt: Date.now() }), { expirationTtl: 86400 });
      const packageSuffix = slugify(name) + "_" + buildId.replace(/-/g, "").slice(0, 6);
      const inputs = {
        build_id: buildId,
        app_name: name,
        site_url: parsed.toString(),
        icon_id: icon,
        package_suffix: packageSuffix
      };
      const dispatch = await fetch(
        "https://api.github.com/repos/" + env.GITHUB_REPOSITORY + "/actions/workflows/build-custom-apk.yml/dispatches",
        {
          method: "POST",
          headers: {
            "Authorization": "Bearer " + env.GITHUB_TOKEN,
            "Accept": "application/vnd.github+json",
            "X-GitHub-Api-Version": "2022-11-28",
            "User-Agent": "mysite-apk-builder",
            "Content-Type": "application/json"
          },
          body: JSON.stringify({ ref: env.GITHUB_REF || "feature/custom-apk-builder-backend", inputs })
        }
      );
      if (!dispatch.ok) {
        await env.BUILDS.put("build:" + buildId, JSON.stringify({ status: "failed", error: "GitHub Actions dispatch failed" }), { expirationTtl: 86400 });
        return reply({ error: "شروع فرایند ساخت ناموفق بود." }, 502);
      }
      await env.BUILDS.put("rate:" + ipHash, "1", { expirationTtl: 600 });
      return reply({ buildId, status: "queued" }, 202);
    }

    const match = url.pathname.match(/^\/api\/build\/([a-f0-9-]{36})$/);
    if (request.method === "GET" && match) {
      const id = match[1];
      const record = await env.BUILDS.get("build:" + id, "json");
      if (!record) return reply({ error: "درخواست ساخت پیدا نشد." }, 404);
      if (record.status === "failed") return reply({ status: "failed", error: record.error || "ساخت APK ناموفق بود." });
      const apk = await env.APK_BUCKET.head(id + ".apk");
      if (apk) return reply({ status: "complete", downloadUrl: url.origin + "/api/apk/" + id });
      return reply({ status: record.status || "queued" });
    }

    const apkMatch = url.pathname.match(/^\/api\/apk\/([a-f0-9-]{36})$/);
    if (request.method === "GET" && apkMatch) {
      const object = await env.APK_BUCKET.get(apkMatch[1] + ".apk");
      if (!object) return reply({ error: "فایل هنوز آماده نیست." }, 404);
      return new Response(object.body, {
        headers: {
          ...cors,
          "Content-Type": "application/vnd.android.package-archive",
          "Content-Disposition": 'attachment; filename="custom-app.apk"',
          "Cache-Control": "private, no-store"
        }
      });
    }


    if (request.method === "PUT" && url.pathname.startsWith("/internal/fail/")) {
      if (request.headers.get("Authorization") !== "Bearer " + env.UPLOAD_SECRET) return reply({ error: "Unauthorized" }, 401);
      const id = url.pathname.split("/").pop();
      if (!/^[a-f0-9-]{36}$/.test(id)) return reply({ error: "Invalid build id" }, 400);
      const record = await env.BUILDS.get("build:" + id, "json");
      if (record) {
        record.status = "failed";
        record.error = "Build failed. Please try again later.";
        await env.BUILDS.put("build:" + id, JSON.stringify(record), { expirationTtl: 86400 });
      }
      return reply({ ok: true });
    }

    if (request.method === "PUT" && url.pathname.startsWith("/internal/apk/")) {
      if (request.headers.get("Authorization") !== "Bearer " + env.UPLOAD_SECRET) return reply({ error: "Unauthorized" }, 401);
      const id = url.pathname.split("/").pop();
      if (!/^[a-f0-9-]{36}$/.test(id)) return reply({ error: "Invalid build id" }, 400);
      const bytes = await request.arrayBuffer();
      if (bytes.byteLength < 100_000 || bytes.byteLength > 100_000_000) return reply({ error: "Invalid APK size" }, 400);
      await env.APK_BUCKET.put(id + ".apk", bytes, { httpMetadata: { contentType: "application/vnd.android.package-archive" } });
      const record = await env.BUILDS.get("build:" + id, "json") || {};
      record.status = "complete";
      await env.BUILDS.put("build:" + id, JSON.stringify(record), { expirationTtl: 86400 });
      return reply({ ok: true });
    }

    return reply({ error: "Not found" }, 404);
  }
};
