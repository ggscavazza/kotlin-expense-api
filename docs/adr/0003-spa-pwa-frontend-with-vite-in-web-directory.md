# Installable SPA PWA Frontend in `web/` with Vite and Nginx

**Status**: accepted

We decided to build the installable PWA frontend in `web/` using React, TypeScript, Vite, Tailwind CSS, and `vite-plugin-pwa`, served by Nginx in `docker-compose.yml` with `/api` proxied to the Spring Boot API. This keeps the Kotlin API as the repository centerpiece while delivering an installable mobile-first web app without redundant SSR server complexity.
