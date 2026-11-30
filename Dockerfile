FROM nginx:alpine

# The design prototype is the browser-accessible Nirva experience.
# It is self-contained: no API keys, build step, or package installation.
COPY design/ /usr/share/nginx/html/

EXPOSE 80

HEALTHCHECK --interval=30s --timeout=3s --start-period=5s --retries=3 \
  CMD wget -q --spider http://127.0.0.1/ || exit 1
