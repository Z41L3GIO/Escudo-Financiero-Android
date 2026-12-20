/**
 * EscudoCreditoCalc — Lógica pura de cálculo financiero y evaluación legal (sin DOM)
 * Metodología Circular 21/2009 Banxico, Saldos Insolutos + IVA Art. 15 LIVA y SCJN.
 * 100% offline / client-side.
 */
(function (global) {
  'use strict';

  function computeIncomeProfile(pago, frecuencia) {
    const pagoMensual = pago * (frecuencia / 12);
    const minIngreso = pagoMensual / 0.30;
    const idealIngreso = pagoMensual / 0.20;

    let perfil = 'Perfil Base / Vulnerable';
    let badgeCls = 'px-2 py-0.5 rounded-full text-[0.8125rem] font-bold bg-emerald-500/10 text-legal-emerald border border-emerald-500/20';

    if (minIngreso >= 70000) {
      perfil = 'Perfil Muy Alto';
      badgeCls = 'px-2 py-0.5 rounded-full text-[0.8125rem] font-bold bg-rose-500/10 text-rose-500 border border-rose-500/20';
    } else if (minIngreso >= 35000) {
      perfil = 'Perfil Alto';
      badgeCls = 'px-2 py-0.5 rounded-full text-[0.8125rem] font-bold bg-orange-500/10 text-orange-500 border border-orange-500/20';
    } else if (minIngreso >= 18000) {
      perfil = 'Perfil Medio-Alto';
      badgeCls = 'px-2 py-0.5 rounded-full text-[0.8125rem] font-bold bg-amber-500/10 text-legal-gold border border-amber-500/20';
    } else if (minIngreso >= 9000) {
      perfil = 'Perfil Medio';
      badgeCls = 'px-2 py-0.5 rounded-full text-[0.8125rem] font-bold bg-sky-500/10 text-sky-500 border border-sky-500/20';
    }
    return { pagoMensual, minIngreso, idealIngreso, perfil, badgeCls };
  }

  function solvePeriodicIRR(neto, pago, plazo) {
    if (neto <= 0 || pago <= 0 || plazo <= 0) return 0;
    if (pago * plazo <= neto) return 0;
    let low = 0;
    let high = 10.0;
    for (let i = 0; i < 80; i++) {
      const mid = (low + high) / 2;
      let pv = 0;
      if (mid === 0) {
        pv = pago * plazo;
      } else {
        pv = pago * (1 - Math.pow(1 + mid, -plazo)) / mid;
      }
      if (pv > neto) low = mid;
      else high = mid;
    }
    return (low + high) / 2;
  }

  function calcAnnuityPayment(principal, annualPct, frec, plazo) {
    const r = (annualPct / 100) / frec;
    if (r <= 0) return principal / Math.max(1, plazo);
    return (principal * r) / (1 - Math.pow(1 + r, -plazo));
  }

  function computeCreditoMetricsPure(input, helpers = {}) {
    const lenderRaw = String(input.lenderRaw || '').trim();
    const verificada = input.verificada || 'SI';
    const monto = Math.max(100, Number(input.monto) || 0);
    const frecuencia = Number(input.frecuencia) || 12;
    const plazo = Math.max(1, Math.round(Number(input.plazo) || 1));
    const pago = Math.max(1, Number(input.pago) || 0);
    const comisionRaw = Math.max(0, Number(input.comisionRaw) || 0);
    const comisionEfectiva = Math.min(comisionRaw, monto * 0.92);
    const catPrometido = (input.catPrometidoRaw !== '' && input.catPrometidoRaw !== null && input.catPrometidoRaw !== undefined)
      ? Number(input.catPrometidoRaw)
      : NaN;
    const anticipoFlag = input.anticipoFlag || 'NO';
    const anticipoMonto = anticipoFlag === 'SI' ? Math.max(0, Number(input.anticipoMonto) || 0) : 0;

    const mesesEquiv = (plazo * 12) / frecuencia;
    const frecLabel = frecuencia === 52 ? 'semanal' : (frecuencia === 24 ? 'quincenal' : 'mensual');
    const frecPlural = frecuencia === 52 ? 'semanales' : (frecuencia === 24 ? 'quincenales' : 'mensuales');

    const netoRecibido = Math.max(1, monto - comisionEfectiva);
    const totalCuotas = pago * plazo;
    const totalPagar = totalCuotas + anticipoMonto;
    const costoFinanciero = Math.max(0, totalPagar - netoRecibido);
    const multiplo = totalPagar / netoRecibido;
    const pctRetenido = monto > 0 ? ((comisionEfectiva / monto) * 100) : 0;

    const irrFn = typeof helpers.solvePeriodicIRR === 'function' ? helpers.solvePeriodicIRR : solvePeriodicIRR;
    const annuityFn = typeof helpers.calcAnnuityPayment === 'function' ? helpers.calcAnnuityPayment : calcAnnuityPayment;

    const rEffPeriodica = irrFn(netoRecibido, pago, plazo);
    const catReal = (Math.pow(1 + rEffPeriodica, frecuencia) - 1) * 100;
    const catDisplay = (!isFinite(catReal) || catReal > 99999) ? '>99,999%' : `${catReal.toFixed(1)}%`;
    const tasaPeriodicaPct = (rEffPeriodica * 100).toFixed(2);
    const discrepanciaCat = (!isNaN(catPrometido) && catPrometido >= 0) ? (catReal - catPrometido) : 0;

    const productoKey = input.productoKey || 'credito_personal';
    const ivaRegimen = input.ivaRegimen || 'gravado_16';
    const usuryEval = (global.EscudoFinanceSCJN && typeof global.EscudoFinanceSCJN.evaluateUsurySCJN === 'function')
      ? global.EscudoFinanceSCJN.evaluateUsurySCJN(catReal, catReal, productoKey)
      : {
          level: catReal > 150 ? 'HIGH_USURY_RISK' : (catReal > 65 ? 'ELEVATED' : 'ORDINARY'),
          summary: `CAT evaluado: ${catDisplay}.`,
          benchmark: { label: 'Crédito Personal', teppRef: 36, catUmbralAlto: 75, catUmbralUsura: 105 }
        };

    let nivel = 'VERDE';
    if (anticipoFlag === 'SI') {
      nivel = 'FRAUDE';
    } else if (verificada === 'NO_MONTADEUDAS' || usuryEval.level === 'HIGH_USURY_RISK' || (verificada === 'NO' && catReal > 85)) {
      nivel = 'ROJO';
    } else if (verificada === 'NO' || usuryEval.level === 'ELEVATED' || discrepanciaCat > 15 || pctRetenido >= 5) {
      nivel = 'AMARILLO';
    }

    const cuotaBanco = annuityFn(netoRecibido, 38, frecuencia, plazo);
    const totalBanco = cuotaBanco * plazo;
    const cuotaSofipo = annuityFn(netoRecibido, 90, frecuencia, plazo);
    const totalSofipo = cuotaSofipo * plazo;
    const cuotaUsura = annuityFn(netoRecibido, 260, frecuencia, plazo);
    const totalUsura = cuotaUsura * plazo;

    return {
      lenderRaw,
      verificada,
      monto,
      frecuencia,
      plazo,
      pago,
      comisionEfectiva,
      pctRetenido,
      catPrometido,
      anticipoMonto,
      mesesEquiv,
      frecLabel,
      frecPlural,
      netoRecibido,
      totalCuotas,
      totalPagar,
      costoFinanciero,
      multiplo,
      catReal,
      catDisplay,
      tasaPeriodicaPct,
      discrepanciaCat,
      ivaRegimen,
      usuryEval,
      nivel,
      cuotaBanco,
      totalBanco,
      cuotaSofipo,
      totalSofipo,
      cuotaUsura,
      totalUsura
    };
  }

  function buildCreditoLegalFindingsHtml(m, ctx = {}, helpers = {}) {
    const fmt = typeof helpers.formatMoney === 'function'
      ? helpers.formatMoney
      : (v) => `$${Number(v || 0).toLocaleString('es-MX', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
    const esc = typeof helpers.escapeHtml === 'function'
      ? helpers.escapeHtml
      : (s) => String(s || '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');

    const findings = [];
    if (ctx.creditoAnticipo === 'SI') {
      findings.push(`<li class="flex items-start gap-2 text-red-600 dark:text-red-400 font-medium"><i class="fa-solid fa-gavel mt-1 shrink-0"></i><span><strong>Fraude por Falso Gestor (Art. 386 Código Penal Federal):</strong> Exigir depósitos previos (${fmt(m.anticipoMonto)}) por concepto de seguro, fianza o comisión antes de liberar el crédito constituye el modus operandi clásico de estafa financiera.</span></li>`);
    }
    if (m.verificada === 'NO_MONTADEUDAS') {
      const repTxt = ctx.creditoMatchedApp ? ` (${ctx.creditoMatchedApp.reportes.toLocaleString('es-MX')} reportes ciudadanos en Radar CONDUSEF)` : '';
      findings.push(`<li class="flex items-start gap-2 text-red-600 dark:text-red-400 font-medium"><i class="fa-solid fa-mobile-screen-button mt-1 shrink-0"></i><span><strong>App No Regulada / Esquema Montadeudas${repTxt}:</strong> Opera fuera de la supervisión de CNBV y CONDUSEF (Art. 103 LIC). No instales archivos APK ni concedas permisos a contactos o galería.</span></li>`);
    } else if (m.verificada === 'NO') {
      findings.push(`<li class="flex items-start gap-2 text-amber-700 dark:text-legal-gold"><i class="fa-solid fa-triangle-exclamation mt-1 shrink-0"></i><span><strong>Oferente sin Registro SIPRES Verificado:</strong> Al no ser entidad financiera supervisada, CONDUSEF carece de competencia conciliatoria directa en caso de incumplimiento contractual.</span></li>`);
    } else if (ctx.creditoMatchedSipres) {
      findings.push(`<li class="flex items-start gap-2 text-legal-emerald"><i class="fa-solid fa-circle-check mt-1 shrink-0"></i><span><strong>Entidad Supervisada en SIPRES (Folio #${esc(ctx.creditoMatchedSipres.f)}):</strong> Sujeta a inspección regulatoria y procedimiento conciliatorio gratuito ante CONDUSEF (Art. 68 LPDUSF).</span></li>`);
    }

    if (m.comisionEfectiva > 0) {
      findings.push(`<li class="flex items-start gap-2 text-amber-700 dark:text-legal-gold"><i class="fa-solid fa-scissors mt-1 shrink-0"></i><span><strong>Retención Previa al Desembolso (${fmt(m.comisionEfectiva)}):</strong> Recibes menos capital en mano (${fmt(m.netoRecibido)}), lo que eleva exponencialmente el CAT real conforme a la Circular 21/2009 de Banxico.</span></li>`);
    }

    if (!isNaN(m.catPrometido) && m.discrepanciaCat > 15) {
      findings.push(`<li class="flex items-start gap-2 text-red-600 dark:text-red-400"><i class="fa-solid fa-eye-slash mt-1 shrink-0"></i><span><strong>Posible Publicidad Engañosa (Art. 43 LTOSF):</strong> El CAT real auditado (${m.catDisplay}) excede sustancialmente el CAT informado (${m.catPrometido.toFixed(1)}%), vulnerando el deber legal de transparencia financiera.</span></li>`);
    }

    if (m.usuryEval.level === 'HIGH_USURY_RISK') {
      findings.push(`<li class="flex items-start gap-2 text-red-600 dark:text-red-400"><i class="fa-solid fa-scale-unbalanced mt-1 shrink-0"></i><span><strong>Indicio Objetivo de Usura (Tesis 1a./J. 46/2014 y 1a./J. 47/2014 SCJN):</strong> ${esc(m.usuryEval.summary)}</span></li>`);
    } else if (m.usuryEval.level === 'ELEVATED') {
      findings.push(`<li class="flex items-start gap-2 text-amber-700 dark:text-legal-gold"><i class="fa-solid fa-chart-line mt-1 shrink-0"></i><span><strong>Costo Financiero Elevado (${m.catDisplay} CAT):</strong> ${esc(m.usuryEval.summary)}</span></li>`);
    } else if (m.nivel === 'VERDE') {
      findings.push(`<li class="flex items-start gap-2 text-slate-600 dark:text-slate-300"><i class="fa-solid fa-circle-check text-legal-emerald mt-1 shrink-0"></i><span><strong>Equilibrio Actuarial Sano:</strong> ${esc(m.usuryEval.summary)}</span></li>`);
    }

    if (m.ivaRegimen === 'exento_hipotecario') {
      findings.push(`<li class="flex items-start gap-2 text-sky-700 dark:text-sky-300"><i class="fa-solid fa-house-chimney-crack mt-1 shrink-0"></i><span><strong>Exención Fiscal Art. 15 fracc. X inc. b) LIVA:</strong> Los intereses reales de crédito hipotecario destinado a casa habitación están exentos de IVA (0%).</span></li>`);
    }

    return findings;
  }

  global.EscudoCreditoCalc = {
    computeIncomeProfile,
    solvePeriodicIRR,
    calcAnnuityPayment,
    computeCreditoMetricsPure,
    buildCreditoLegalFindingsHtml
  };
})(window);
