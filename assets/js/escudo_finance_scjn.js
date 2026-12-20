/**
 * EscudoFinanceSCJN — Motor de Auditoría Financiera, Usura SCJN,
 * Moratorios Base 360d, Anatocismo e IVA Art. 15 LIVA (100% Local)
 */
(function (global) {
  'use strict';

  const PRODUCT_BENCHMARKS = {
    tdc_clasica: {
      label: 'Tarjeta de Crédito Clásica',
      teppRef: 38.5,
      catUmbralAlto: 85,
      catUmbralUsura: 115,
      plazoTipico: 'Revolvente'
    },
    tdc_nomina_basica: {
      label: 'Tarjeta de Crédito Básica / Nómina',
      teppRef: 28.0,
      catUmbralAlto: 65,
      catUmbralUsura: 95,
      plazoTipico: 'Revolvente'
    },
    credito_personal: {
      label: 'Crédito Personal Bancario / Nómina',
      teppRef: 36.0,
      catUmbralAlto: 75,
      catUmbralUsura: 105,
      plazoTipico: '12–48 meses'
    },
    microcredito_sofipo: {
      label: 'Microcrédito / SOFIPO / Fintech',
      teppRef: 68.0,
      catUmbralAlto: 115,
      catUmbralUsura: 155,
      plazoTipico: 'Corto plazo'
    },
    automotriz: {
      label: 'Crédito Automotriz',
      teppRef: 16.5,
      catUmbralAlto: 32,
      catUmbralUsura: 50,
      plazoTipico: '24–60 meses'
    },
    hipotecario: {
      label: 'Crédito Hipotecario (Vivienda)',
      teppRef: 10.8,
      catUmbralAlto: 17,
      catUmbralUsura: 26,
      plazoTipico: '10–20 años'
    }
  };

  function evaluateUsurySCJN(catPct, tasaAnualPct, productoKey = 'credito_personal') {
    const bench = PRODUCT_BENCHMARKS[productoKey] || PRODUCT_BENCHMARKS.credito_personal;
    const cat = Number(catPct) || 0;
    const tasa = Number(tasaAnualPct) || 0;
    const metric = Math.max(cat, tasa);

    let level = 'ORDINARY';
    let label = 'Dentro de parámetros ordinarios de mercado';
    let summary = `Para "${bench.label}" (referencia de mercado ~${bench.teppRef.toFixed(1)}% TEPP/CAT), un costo de ${cat.toFixed(1)}% no muestra indicios notorios de desproporción.`;

    if (metric >= bench.catUmbralUsura) {
      level = 'HIGH_USURY_RISK';
      label = 'Indicio de Usura Notoriamente Excesiva (SCJN)';
      summary = `El CAT calculado (${cat.toFixed(1)}%) supera sensiblemente el umbral de referencia para "${bench.label}" (${bench.catUmbralUsura}% vs. TEPP ~${bench.teppRef}%). Conforme a las jurisprudencias 1a./J. 46/2014 (10a.) y 1a./J. 47/2014 (10a.) de la SCJN, un interés notoriamente excesivo puede ser reducido prudencialmente por un órgano jurisdiccional considerando las circunstancias del caso (la valoración final queda a discreción judicial).`;
    } else if (metric >= bench.catUmbralAlto) {
      level = 'ELEVATED';
      label = 'Costo Financiero Elevado respecto al Segmento';
      summary = `El CAT (${cat.toFixed(1)}%) rebasa el promedio competitivo para "${bench.label}" (${bench.catUmbralAlto}%), aunque requiere análisis integral de garantías y riesgo conforme a la tesis 1a./J. 47/2014 (10a.).`;
    }

    return {
      level,
      label,
      summary,
      benchmark: bench,
      metricPct: metric,
      jurisprudencia: ['1a./J. 46/2014 (10a.)', '1a./J. 47/2014 (10a.)']
    };
  }

  function splitInteresIva(interesTotal, regimen = 'gravado_16') {
    const total = Math.max(0, Number(interesTotal) || 0);
    let rate = 0.16;
    let tasaLabel = '16% IVA General';
    let fundamento = 'Art. 15 fracc. X LIVA (crédito al consumo / comercial)';

    if (regimen === 'exento_hipotecario') {
      rate = 0;
      tasaLabel = '0% Exento (Hipotecario)';
      fundamento = 'Art. 15 fracc. X inc. b) Ley del IVA: intereses de crédito hipotecario para casa habitación exentos de IVA';
    } else if (regimen === 'frontera_8') {
      rate = 0.08;
      tasaLabel = '8% IVA Estímulo Fronterizo';
      fundamento = 'Decreto de Estímulos Fiscales Región Fronteriza (8% IVA)';
    }

    const interesOrdinario = rate > 0 ? total / (1 + rate) : total;
    const iva = Math.max(0, total - interesOrdinario);

    return {
      regimen,
      rate,
      tasaLabel,
      fundamento,
      interesOrdinario,
      iva,
      total
    };
  }

  function calcMoratoriosYAnatocismo(params = {}) {
    const capitalVencido = Math.max(0, Number(params.capitalVencido) || 0);
    const tasaOrdinariaAnual = Math.max(0, Number(params.tasaOrdinariaAnual) || 0);
    const tasaMoratoriaAnual = Math.max(0, Number(params.tasaMoratoriaAnual) || 0);
    const diasMora = Math.max(0, Math.floor(Number(params.diasMora) || 0));
    const capitalizaIntereses = Boolean(params.capitalizaIntereses);
    const freqRaw = String(params.frecuenciaCapitalizacion || 'mensual').toLowerCase();
    const frecuenciaCapitalizacion = ['diaria', 'semanal', 'mensual'].includes(freqRaw) ? freqRaw : 'mensual';
    const regimenIva = params.regimenIva || 'gravado_16';

    // Base comercial bancaria de 360 días (uso mercantil mexicano)
    const moratorioSimple = capitalVencido * (tasaMoratoriaAnual / 100) * (diasMora / 360);
    const ordinarioDevengado = capitalVencido * (tasaOrdinariaAnual / 100) * (diasMora / 360);

    // Detector de anatocismo (interés sobre interés vencido): mensual, semanal o diaria
    let montoAnatocismoEstimado = 0;
    const minDias = frecuenciaCapitalizacion === 'diaria' ? 1 : (frecuenciaCapitalizacion === 'semanal' ? 7 : 30);
    if (capitalizaIntereses && capitalVencido > 0 && tasaMoratoriaAnual > 0 && diasMora > minDias) {
      const periodsPerYear = frecuenciaCapitalizacion === 'diaria' ? 360 : (frecuenciaCapitalizacion === 'semanal' ? 52 : 12);
      const periodsElapsed = diasMora / (360 / periodsPerYear);
      const compuesto = capitalVencido * (Math.pow(1 + (tasaMoratoriaAnual / 100) / periodsPerYear, periodsElapsed) - 1);
      montoAnatocismoEstimado = Math.max(0, compuesto - moratorioSimple);
    }

    const ivaRate = regimenIva === 'exento_hipotecario' ? 0 : (regimenIva === 'frontera_8' ? 0.08 : 0.16);
    const moratorioTotalSinIva = moratorioSimple + montoAnatocismoEstimado;
    const ivaMoratorio = moratorioTotalSinIva * ivaRate;
    const moratorioConIva = moratorioTotalSinIva + ivaMoratorio;

    const ratio = tasaOrdinariaAnual > 0 ? tasaMoratoriaAnual / tasaOrdinariaAnual : 0;
    const alertaUsuraMoratoria = ratio > 2.0 || tasaMoratoriaAnual > 120;

    return {
      capitalVencido,
      tasaOrdinariaAnual,
      tasaMoratoriaAnual,
      diasMora,
      capitalizaIntereses,
      frecuenciaCapitalizacion,
      regimenIva,
      ordinarioDevengado,
      moratorioSimple,
      montoAnatocismoEstimado,
      ivaMoratorio,
      moratorioConIva,
      ratioMoratorioVsOrdinario: ratio,
      alertaUsuraMoratoria,
      fundamentos: [
        'Art. 363 del Código de Comercio (prohibición de capitalización anticipada de intereses / anatocismo)',
        'Art. 2397 del Código Civil Federal (nulidad de convenio previo de intereses sobre intereses)',
        'Tesis 1a./J. 54/2016 (10a.) y 1a./J. 55/2016 (10a.) SCJN (control de usura en intereses moratorios)'
      ]
    };
  }

  global.EscudoFinanceSCJN = {
    PRODUCT_BENCHMARKS,
    evaluateUsurySCJN,
    splitInteresIva,
    calcMoratoriosYAnatocismo
  };
})(window);
