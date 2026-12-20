# Escudo Financiero Pro

Plataforma cívica mexicana (PWA 100% client-side y offline) para la validación en el registro **SIPRES**, detección de aplicaciones de préstamo no reguladas, generación de quejas **CONDUSEF** en PDF y herramientas de defensa antifraude.

## Estructura del proyecto

- `index.html`: Aplicación principal (antes `preview.html`).
- `terminos.html`, `deslinde.html`, `privacidad.html`: Documentación legal.
- `sipres_db.js` y `apps_prestamo_db.js`: Bases de datos locales.
- `pdf-lib.min.js` y `pdf_engine.js`: Generación de documentos PDF en el navegador.
- `manifest.json` y `sw.js`: Configuración PWA y soporte offline.
- `assets/`: Estilos (`tailwind.built.css`, `a11y.css`, `fonts.css`), fuentes locales, FontAwesome, íconos y módulos JS (`escudobot_engine_v3.js`, calculadora de crédito, calendario CNBV, CURP/RENAPO, finanzas SCJN y bóveda local).

## Uso

Es un sitio estático puro: abre `index.html` con cualquier servidor HTTP local o impórtalo directamente en **Google AI Studio (Build)**.
