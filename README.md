# Escudo Financiero Pro (Android)

Aplicación cívica mexicana nativa en **Kotlin y Jetpack Compose** (100% offline y local) para la validación de entidades en el registro **SIPRES**, consulta del **Radar de Apps de Préstamo**, auditoría de crédito (CAT real, usura SCJN y moratorios/anatocismo), cálculo de plazos legales **CNBV (2026–2028)**, diagnóstico forense offline (**EscudoBot**) y generación nativa de escritos legales en **PDF**.

## Módulos principales

- **Directorio SIPRES (409 entidades)**: Búsqueda y filtrado por sector, folio SIPRES, estado operativo, garantía IPAB y datos UNE.
- **Radar de Apps de Préstamo (399 apps)**: Incidencia ciudadana, estatus ante CONDUSEF, Google Play y APK, más protocolo anti-montadeudas.
- **Auditor de Crédito y CAT Real**: Cálculo de TIR periódica y CAT anual (Circular 21/2009 Banxico), evaluación de usura (Tesis 1a./J. 46/2014 y 47/2014 SCJN), régimen de IVA (Art. 15 LIVA) y calculadora de moratorios/anatocismo base 360 días.
- **Calendario Legal CNBV (2026–2028)**: Cómputo de plazos hábiles y naturales (48 h LTOSF, 5d REDECO, 20d CONDUSEF, 30d UNE, 45d naturales) descontando inhábiles oficiales del DOF.
- **Generador de Escritos PDF + CURP RENAPO**: 6 plantillas legales, validador CURP offline de 6 capas, exportación PDF vectorial nativa y **Bóveda Local Cifrada (AES-256-GCM + PBKDF2-SHA256)** con expiración de 7 días y borrado de emergencia.
- **Laboratorio Heurístico v3.5 & EscudoBot v4**: Motor híbrido 100% offline con catálogo mexicano de **3,132 mensajes** (24 tipologías, 144 arquetipos, clasificador Naive Bayes + similitud coseno IDF), escáner **OCR + QRishing/CoDi** con ML Kit en dispositivo (sin permiso `CAMERA` ni `INTERNET`), analizador RFC 2822 / MIME `.eml` (SPF/DKIM/DMARC, enlaces HTML disfrazados y adjuntos peligrosos) e integración con el **Share Sheet** de Android (`ACTION_SEND` / `ACTION_VIEW`).

> **Privacidad Zero-Knowledge (LFPDPPP)**: El manifiesto fusionado elimina explícitamente `android.permission.INTERNET` y desactiva los servicios de telemetría de `datatransport`. Todo el procesamiento ocurre exclusivamente en tu dispositivo.
>
> **Deslinde**: Herramienta cívica independiente sin afiliación oficial con CONDUSEF, CNBV ni autoridades gubernamentales. No sustituye asesoría legal profesional.
