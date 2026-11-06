# Gotenberg with Calibri/Cambria-compatible fonts (Carlito/Caladea), so PDFs keep the
# template's layout. Without them, text is wider and wraps.
FROM gotenberg/gotenberg:8

USER root
RUN apt-get update \
    && apt-get install -y --no-install-recommends fonts-crosextra-carlito fonts-crosextra-caladea \
    && rm -rf /var/lib/apt/lists/* \
    && fc-cache -f
USER gotenberg

COPY fonts.conf /etc/fonts/conf.d/30-sop-template-fonts.conf
