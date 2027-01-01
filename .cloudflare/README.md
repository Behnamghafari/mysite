# Custom APK Builder Worker

This Worker is the private bridge between the WebSaz Android app and GitHub Actions.
GitHub credentials are stored only as Worker secrets; never place them in the APK.

## Cloudflare setup
1. Create a Worker named `mysite-apk-builder` and deploy `src/index.js`.
2. Create a KV namespace and bind it as `BUILDS`.
3. Create an R2 bucket named `mysite-apks` and bind it as `APK_BUCKET`.
4. Set Worker secrets:
   - `GITHUB_TOKEN`: fine-grained token restricted to this repository, with Actions: write and Contents: read.
   - `UPLOAD_SECRET`: a long random secret shared with the GitHub Actions repository secret.
5. Set Worker variables:
   - `GITHUB_REPOSITORY=Behnamghafari/mysite`
   - `GITHUB_REF=feature/custom-apk-builder-backend`
6. Replace the KV namespace ID in `wrangler.toml` if deploying with Wrangler.

The app must use the deployed HTTPS Worker URL. Add Cloudflare rate limiting before public release.
Build artifacts are private-by-random-id URLs and are retained for 24 hours in KV; configure an R2 lifecycle rule to delete APK objects after one day.
