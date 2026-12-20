/**
 * ESCUDOBOT ENGINE v3.0 — Motor Determinista NLU 100% Local / Offline y Copiloto Procesal
 * Diseñado para Escudo Financiero Pro (México).
 * 100% Client-Side Zero-Server (0 ms, sin llamadas externas ni payloads LLM).
 */
(function (global) {
  'use strict';

  const STORAGE_KEYS = {
    CASE: 'escudo_bot_case_v2',
    HISTORY: 'escudo_bot_history_v2'
  };

  // Alias populares para mejorar la detección contra SIPRES_DATABASE (incluye Nu como Banco)
  const ENTITY_ALIASES = [
    { pattern: /\b(bancomer|bbva)\b/, keywords: ['bbva'] },
    { pattern: /\b(banamex|citibanamex|citi)\b/, keywords: ['banamex', 'citibanamex'] },
    { pattern: /\b(santander)\b/, keywords: ['santander'] },
    { pattern: /\b(banorte|ixe)\b/, keywords: ['banorte'] },
    { pattern: /\b(hsbc)\b/, keywords: ['hsbc'] },
    { pattern: /\b(scotiabank|scotia)\b/, keywords: ['scotiabank'] },
    { pattern: /\b(inbursa)\b/, keywords: ['inbursa'] },
    { pattern: /\b(banco azteca|azteca)\b/, keywords: ['azteca'] },
    { pattern: /\b(bancoppel|coppel)\b/, keywords: ['coppel', 'bancoppel'] },
    { pattern: /\b(nu mexico|nu bank|nubank|tarjeta nu|cuenta nu|banco nu|nu)\b/, keywords: ['nubank', 'nu mexico', 'nu'] },
    { pattern: /\b(mercado pago|mercadopago|mercado libre)\b/, keywords: ['mercado pago'] },
    { pattern: /\b(stori)\b/, keywords: ['stori'] },
    { pattern: /\b(kueski)\b/, keywords: ['kueski'] },
    { pattern: /\b(klar)\b/, keywords: ['klar'] },
    { pattern: /\b(uala|ualá)\b/, keywords: ['uala'] },
    { pattern: /\b(hey banco|heybanco)\b/, keywords: ['hey', 'banregio'] },
    { pattern: /\b(banregio)\b/, keywords: ['banregio'] },
    { pattern: /\b(afirme)\b/, keywords: ['afirme'] },
    { pattern: /\b(banbajio|bajio)\b/, keywords: ['bajio'] },
    { pattern: /\b(amex|american express)\b/, keywords: ['american express'] },
    { pattern: /\b(spin by oxxo|spin oxxo|oxxo)\b/, keywords: ['spin', 'compropago'] },
    { pattern: /\b(didifinanzas|didi prestamos|didi)\b/, keywords: ['didi'] },
    { pattern: /\b(rappi|rappicard)\b/, keywords: ['rappi'] },
    { pattern: /\b(bbva seguros|gnp|qualitas|axa|metlife|mapfre|chubb|zurich)\b/, keywords: ['gnp', 'qualitas', 'axa', 'metlife', 'mapfre', 'chubb', 'zurich'] },
    { pattern: /\b(infonavit)\b/, keywords: ['infonavit'] },
    { pattern: /\b(fonacot)\b/, keywords: ['fonacot'] },
    { pattern: /\b(liverpool)\b/, keywords: ['liverpool'] },
    { pattern: /\b(suburbia)\b/, keywords: ['suburbia'] },
    { pattern: /\b(invex)\b/, keywords: ['invex'] },
    { pattern: /\b(cibanco)\b/, keywords: ['cibanco'] },
    { pattern: /\b(banca mifel|mifel)\b/, keywords: ['mifel'] },
    { pattern: /\b(banco del bienestar|bienestar)\b/, keywords: ['bienestar'] },
    { pattern: /\b(compartamos)\b/, keywords: ['compartamos'] }
  ];

  const SCENARIO_TO_CAUSA = {
    spei_vishing: {
      causa: 'Transferencia SPEI no autorizada / Fraude cibernético',
      label: 'Transferencia SPEI no autorizada / Fraude cibernético'
    },
    cargo_no_reconocido: {
      causa: 'Cargos no reconocidos en cuenta o tarjeta',
      label: 'Cargos no reconocidos en cuenta o tarjeta'
    },
    cobranza_extorsion: {
      causa: 'Cobranza amenazante, ilícita o acoso a contactos',
      label: 'Cobranza amenazante o acoso (Art. 284 Bis CPF)'
    },
    app_montadeudas: {
      causa: 'Cobranza amenazante, ilícita o acoso a contactos',
      label: 'Cobranza ilegítima por app no regulada (Art. 284 Bis CPF)'
    },
    seguro_no_contratado: {
      causa: 'Negativa indebida de indemnización de seguro',
      label: 'Seguro no contratado o negativa de indemnización'
    },
    falso_prestamo_anticipo: {
      causa: 'Cobro abusivo de comisiones o intereses excesivos',
      label: 'Fraude por anticipo / cobro indebido de comisión'
    },
    retencion_bloqueo: {
      causa: 'Retención o bloqueo injustificado de fondos',
      label: 'Retención o bloqueo injustificado de fondos'
    },
    cancelacion_ignorada: {
      causa: 'Cancelación de producto no atendida',
      label: 'Solicitud de cancelación ignorada'
    },
    credito_cat: {
      causa: 'Cobro abusivo de comisiones o intereses excesivos',
      label: 'Cobro abusivo de comisiones o intereses excesivos'
    },
    moratorios_anatocismo: {
      causa: 'Cobro abusivo de comisiones o intereses excesivos',
      label: 'Intereses moratorios excesivos o anatocismo (Art. 363 C.Com.)'
    },
    reus_publicidad: {
      causa: 'Cancelación de producto no atendida',
      label: 'Bloqueo de publicidad y telemarketing financiero (REUS)'
    }
  };

  // Reglas ponderadas (13 escenarios principales incluyendo REUS y Moratorios/Anatocismo)
  const SCENARIO_RULES = [
    {
      id: 'cobranza_extorsion',
      severity: 'critica',
      patterns: [
        { re: /(amenaz|extors|hostig|acos|chantaj|difam|humill|intimid)/, w: 4 },
        { re: /(mis contactos|a mis familiares|a mi trabajo|lista de contactos|galeria|fotos intimas|boletinar|quemar en redes)/, w: 5 },
        { re: /(cobranza abusiva|cobranza ilegitima|despacho.*amenaz|me van a embargar|embargo manana|carcel|policia me va a detener|orden de aprehension|van a venir a mi casa)/, w: 4 },
        { re: /(debo y me cobran|no paro de recibir llamadas|me marcan de madrugada|insult|no me dejan en paz|me estan molestando|mandan mensajes feos)/, w: 3 }
      ]
    },
    {
      id: 'app_montadeudas',
      severity: 'critica',
      patterns: [
        { re: /(montadeudas|app de prestamo|aplicacion de prestamo|baje una app|instale una app|apk|aplicacion que presta)/, w: 4 },
        { re: /(7 dias|siete dias|intereses impagables|me depositaron sin pedirlo|prestamo automatico|renovacion|cobrando el doble)/, w: 4 },
        { re: /(acceso a mis contactos|permisos de la app|play store|bajar la app|me depositaron menos)/, w: 3 }
      ]
    },
    {
      id: 'spei_vishing',
      severity: 'critica',
      patterns: [
        { re: /(spei|transferencia.*no (autorice|reconozco|hice)|me vaciaron la cuenta|vaciaron mi cuenta|sacaron todo mi dinero|me bajaron.*dinero|desaparecio mi dinero)/, w: 5 },
        { re: /(me llamaron del banco|supuesto ejecutivo|area de fraudes|movimiento inusual|me pidieron.*token|me pidieron.*codigo|di mi nip|di mi clave|comparti.*otp|me hablaron.*banco)/, w: 5 },
        { re: /(transferi por engano|me enganaron para transferir|robo de banca|entraron a mi app del banco|me estafaron.*transferencia)/, w: 4 }
      ]
    },
    {
      id: 'phishing_suplantacion',
      severity: 'alta',
      patterns: [
        { re: /(phishing|smishing|enlace sospechoso|link raro|me llego un sms|me llego un mensaje.*banco|cuenta suspendida|cuenta bloqueada.*entra|mensaje raro)/, w: 5 },
        { re: /(suplantacion|robaron mi identidad|sacaron un credito a mi nombre|abrieron una cuenta a mi nombre|robaron mi whatsapp|hackearon|clonaron mi whatsapp)/, w: 5 },
        { re: /(https?:\/\/|www\.)\S+/i, w: 3 }
      ]
    },
    {
      id: 'falso_prestamo_anticipo',
      severity: 'alta',
      patterns: [
        { re: /(anticipo|fianza|gastos de gestion|comision por apertura|deposito previo|para liberar el prestamo|para desbloquear el credito|seguro de vida.*prestamo)/, w: 5 },
        { re: /(me piden depositar antes|depositar en oxxo|spin|stp.*para.*prestamo|gestor|sin buro.*garantizado|preaprobado.*deposita|me pidieron dinero para prestarme)/, w: 5 },
        { re: /(me estafaron con un prestamo|pague para que me prestaran|no me depositaron el prestamo|me transaron.*prestamo)/, w: 4 }
      ]
    },
    {
      id: 'cargo_no_reconocido',
      severity: 'alta',
      patterns: [
        { re: /(cargo no reconocido|cargos no reconocidos|cobro no reconocido|compra que no hice|compras que no reconozco|no reconozco.*cargo|no reconozco.*cobro)/, w: 5 },
        { re: /(clonaron mi tarjeta|tarjeta clonada|me cobraron doble|suscripcion que no pedi|descuento indebido en tarjeta|me estan cobrando algo que no)/, w: 4 },
        { re: /(quitaron.*tarjeta|descontaron.*sin permiso|no autorice ese cobro|me quitaron dinero de mi tarjeta|me cobraron de mas)/, w: 3 }
      ]
    },
    {
      id: 'retencion_bloqueo',
      severity: 'alta',
      patterns: [
        { re: /(retuvieron mi nomina|se cobraron a lo chino|bloquearon mi cuenta|congelaron mi cuenta|no me dejan sacar mi dinero|retencion de fondos|no puedo entrar a mi cuenta)/, w: 5 },
        { re: /(me descontaron todo mi sueldo|saldo retenido|cuenta inmovilizada|retiro en cajero.*no me dio el dinero|cajero no me dio)/, w: 4 }
      ]
    },
    {
      id: 'moratorios_anatocismo',
      severity: 'alta',
      patterns: [
        { re: /(anatocismo|intereses sobre intereses|interes sobre interes|capitalizando intereses)/, w: 6 },
        { re: /(interes moratorio|intereses moratorios|mora sobre el total|saldo insoluto total|vencimiento anticipado)/, w: 5 },
        { re: /(me cobran mora|dias de atraso.*intereses|penalizacion moratoria)/, w: 4 }
      ]
    },
    {
      id: 'reus_publicidad',
      severity: 'media',
      patterns: [
        { re: /\breus\b|registro publico de usuarios/, w: 6 },
        { re: /(llamadas.*publicidad|llamadas.*promocion|telemarketing|ofrecerme tarjetas|ofrecer.*prestamos|ofrecer.*seguros|no quiero publicidad|dejar de recibir publicidad)/, w: 5 },
        { re: /(me llaman.*vender|ofreciendo credito.*no pedi|mensajes promocionales|spam bancario)/, w: 4 }
      ]
    },
    {
      id: 'seguro_no_contratado',
      severity: 'media',
      patterns: [
        { re: /(seguro que no contrate|seguro no solicitado|me metieron un seguro|cobrando un seguro|poliza sin mi consentimiento)/, w: 5 },
        { re: /(aseguradora no quiere pagar|negativa de indemnizacion|siniestro|no me cubren el seguro)/, w: 5 }
      ]
    },
    {
      id: 'cancelacion_ignorada',
      severity: 'media',
      patterns: [
        { re: /(no me quieren cancelar|pedi la cancelacion|cancelar mi tarjeta|siguen cobrando anualidad|no atienden mi baja|trabas para cancelar)/, w: 5 }
      ]
    },
    {
      id: 'buro_reestructura',
      severity: 'media',
      patterns: [
        { re: /(buro de credito|circulo de credito|score crediticio|quita|reestructura|convenio de pago|carta finiquito|deuda vieja|prescripcion)/, w: 5 },
        { re: /(despacho compro mi deuda|cuanto tiempo dura.*buro|como salir de buro|no puedo pagar mi tarjeta|tengo una deuda.*no puedo pagar)/, w: 4 },
        { re: /(plazo.*condusef|cuantos dias.*reclamar|art 68|articulo 68|une del banco)/, w: 4 }
      ]
    },
    {
      id: 'credito_cat',
      severity: 'informativa',
      patterns: [
        { re: /(calcular.*credito|cat real|tasa de interes|intereses excesivos|usura|amortizacion|cuanto voy a pagar|mensualidad|es confiable.*prestamo)/, w: 4 }
      ]
    }
  ];

  function normalize(str) {
    return (str || '')
      .toString()
      .toLowerCase()
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .replace(/\s+/g, ' ')
      .trim();
  }

  function createEmptyCaseState() {
    return {
      scenario: null,
      severity: 'informativa',
      entity: null,
      entityName: null,
      apps: [],
      amount: null,
      amountNum: null,
      date: null,
      channels: [],
      hasSharedOtpOrPaid: false,
      installedApk: false,
      narrativeParts: [],
      causa: null,
      causaLabel: null,
      askedSlots: [],
      turns: 0,
      updatedAt: Date.now()
    };
  }

  function loadCaseState() {
    try {
      const raw = localStorage.getItem(STORAGE_KEYS.CASE);
      if (!raw) return createEmptyCaseState();
      const parsed = JSON.parse(raw);
      return Object.assign(createEmptyCaseState(), parsed);
    } catch (e) {
      return createEmptyCaseState();
    }
  }

  function saveCaseState(state) {
    try {
      state.updatedAt = Date.now();
      localStorage.setItem(STORAGE_KEYS.CASE, JSON.stringify(state));
    } catch (e) {}
  }

  function loadChatHistory() {
    try {
      const raw = localStorage.getItem(STORAGE_KEYS.HISTORY);
      if (!raw) return [];
      const arr = JSON.parse(raw);
      return Array.isArray(arr) ? arr : [];
    } catch (e) {
      return [];
    }
  }

  function saveChatHistory(history) {
    try {
      localStorage.setItem(STORAGE_KEYS.HISTORY, JSON.stringify((history || []).slice(-40)));
    } catch (e) {}
  }

  function clearSessionStorage() {
    try {
      localStorage.removeItem(STORAGE_KEYS.CASE);
      localStorage.removeItem(STORAGE_KEYS.HISTORY);
    } catch (e) {}
  }

  function extractEntities(text) {
    const db = global.SIPRES_DATABASE || [];
    const norm = normalize(text);
    if (!norm || !db.length) return [];

    const hits = [];
    const seenFolio = new Set();

    for (const alias of ENTITY_ALIASES) {
      if (alias.pattern.test(norm)) {
        for (const item of db) {
          if (seenFolio.has(item.f)) continue;
          const itemHaystack = (item._normSocial && item._normName)
            ? `${item._normSocial} ${item._normName}`
            : normalize(item.s + ' ' + item.n);
          if (alias.keywords.some(kw => itemHaystack.includes(kw))) {
            hits.push(item);
            seenFolio.add(item.f);
            break;
          }
        }
      }
    }

    for (const item of db) {
      if (seenFolio.has(item.f)) continue;
      const nNorm = item._normName || normalize(item.n);
      const sNorm = item._normSocial || normalize(item.s);
      const matchS = sNorm.length >= 4 && new RegExp(`\\b${escapeRegex(sNorm)}\\b`).test(norm);
      const matchN = nNorm.length >= 6 && norm.includes(nNorm);
      if (matchS || matchN) {
        hits.push(item);
        seenFolio.add(item.f);
      }
      if (hits.length >= 3) break;
    }

    return hits.slice(0, 3);
  }

  function extractApps(text) {
    const catalog = global.APPS_PRESTAMO_DB || [];
    const norm = normalize(text);
    if (!norm || !catalog.length) return [];

    const hits = [];
    for (const item of catalog) {
      const appNorm = item._normApp || normalize(item.app);
      if (appNorm.length < 3) continue;
      const matched = appNorm.length <= 4
        ? new RegExp(`\\b${escapeRegex(appNorm)}\\b`).test(norm)
        : norm.includes(appNorm);
      if (matched) hits.push(item);
      if (hits.length >= 3) break;
    }
    return hits;
  }

  function extractAmount(text) {
    if (!text) return null;
    const norm = normalize(text);

    const milMatch = norm.match(/\b([0-9]+(?:\.[0-9]+)?)\s*(?:mil|k)\s*(?:pesos|mxn)?\b/);
    if (milMatch) {
      const val = parseFloat(milMatch[1]) * 1000;
      if (!isNaN(val) && val >= 50 && val <= 10000000) {
        return {
          num: val,
          formatted: val.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
        };
      }
    }

    const directMatch =
      text.match(/\$\s*([0-9]{1,3}(?:,[0-9]{3})*(?:\.[0-9]{1,2})?|[0-9]+(?:\.[0-9]{1,2})?)/) ||
      norm.match(/\b([0-9]{1,3}(?:,[0-9]{3})*(?:\.[0-9]{1,2})?|[0-9]{3,}(?:\.[0-9]{1,2})?)\s*(?:pesos|mxn|varos|lana)\b/);
    if (directMatch) {
      const val = parseFloat(directMatch[1].replace(/,/g, ''));
      if (!isNaN(val) && val >= 20 && val <= 10000000) {
        return {
          num: val,
          formatted: val.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
        };
      }
    }
    return null;
  }

  function extractDate(text) {
    if (!text) return null;
    const norm = normalize(text);
    const now = new Date();

    if (/\bhoy\b|\bahorita\b|\bace unos minutos\b|\bhace un rato\b/.test(norm)) {
      return now.toISOString().split('T')[0];
    }
    if (/\bayer\b/.test(norm)) {
      const d = new Date(now.getTime() - 86400000);
      return d.toISOString().split('T')[0];
    }
    if (/\bantier\b|\banteayer\b/.test(norm)) {
      const d = new Date(now.getTime() - 2 * 86400000);
      return d.toISOString().split('T')[0];
    }
    const daysAgo = norm.match(/\bhace\s+(\d{1,2})\s+dias?\b/);
    if (daysAgo) {
      const d = new Date(now.getTime() - parseInt(daysAgo[1], 10) * 86400000);
      return d.toISOString().split('T')[0];
    }

    const iso = text.match(/\b(202\d)-(0[1-9]|1[0-2])-(0[1-9]|[12]\d|3[01])\b/);
    if (iso) return iso[0];

    const dmy = text.match(/\b(0?[1-9]|[12]\d|3[01])[\/\-](0?[1-9]|1[0-2])[\/\-](202\d)\b/);
    if (dmy) {
      return `${dmy[3]}-${dmy[2].padStart(2, '0')}-${dmy[1].padStart(2, '0')}`;
    }

    const esDate = norm.match(/\b(\d{1,2})\s+de\s+(enero|febrero|marzo|abril|mayo|junio|julio|agosto|septiembre|octubre|noviembre|diciembre)(?:\s+de\s+(\d{4}))?\b/);
    if (esDate) {
      const meses = {
        enero: '01', febrero: '02', marzo: '03', abril: '04', mayo: '05', junio: '06',
        julio: '07', agosto: '08', septiembre: '09', octubre: '10', noviembre: '11', diciembre: '12'
      };
      const dia = esDate[1].padStart(2, '0');
      const mes = meses[esDate[2]];
      const anio = esDate[3] || String(now.getFullYear());
      return `${anio}-${mes}-${dia}`;
    }
    return null;
  }

  function extractSignals(text) {
    const norm = normalize(text);
    const channels = [];
    if (/(llamada|me llamaron|telefono|celular|voz)/.test(norm)) channels.push('llamada');
    if (/(whatsapp|whats|wsp)/.test(norm)) channels.push('whatsapp');
    if (/(sms|mensaje de texto)/.test(norm)) channels.push('sms');
    if (/(correo|email|mail)/.test(norm)) channels.push('correo');
    if (/(spei|transferencia|clabe)/.test(norm)) channels.push('spei');
    if (/(tarjeta|plastico|cajero|atm|terminal|tpv)/.test(norm)) channels.push('tarjeta');
    if (/(app|aplicacion|banca movil|apk)/.test(norm)) channels.push('app');
    if (/(sucursal|ventanilla)/.test(norm)) channels.push('sucursal');

    const hasSharedOtpOrPaid = /(ya deposite|ya transferi|ya pague|di el codigo|di mi nip|di mi token|comparti.*clave|le di acceso|ingrese mis datos en el link)/.test(norm);
    const installedApk = /(instale.*apk|descargue.*apk|baje la app.*fuera|di permiso.*contactos)/.test(norm);
    const urlMatch = text.match(/((?:https?:\/\/|www\.)\S+)/i);

    return {
      channels,
      hasSharedOtpOrPaid,
      installedApk,
      url: urlMatch ? urlMatch[1] : null
    };
  }

  function isNegatedMatch(normText, matchIndex) {
    if (matchIndex < 0) return false;
    const prefix = normText.slice(Math.max(0, matchIndex - 28), matchIndex);
    return /\b(?:no|nunca|ningun|ninguna|sin)\s+(?:me\s+han\s+|hubo\s+|hay\s+|fue\s+|es\s+|tengo\s+|he\s+|hemos\s+|recibi\s+)?$/.test(prefix);
  }

  function classifyScenario(text, signals, caseState) {
    const norm = normalize(text);
    const scores = {};

    for (const rule of SCENARIO_RULES) {
      let score = 0;
      for (const p of rule.patterns) {
        const m = p.re.exec(norm);
        if (m && !isNegatedMatch(norm, m.index)) {
          score += p.w;
        }
      }
      if (score > 0) scores[rule.id] = score;
    }

    if (caseState.apps && caseState.apps.length > 0) {
      scores.app_montadeudas = (scores.app_montadeudas || 0) + 3;
      if (scores.cobranza_extorsion) scores.cobranza_extorsion += 2;
    }

    if (signals.url) {
      scores.phishing_suplantacion = (scores.phishing_suplantacion || 0) + 3;
    }

    let bestId = null;
    let bestScore = 0;
    for (const [id, sc] of Object.entries(scores)) {
      if (sc > bestScore) {
        bestScore = sc;
        bestId = id;
      }
    }

    if (!bestId && caseState.scenario && (norm.length < 140 || extractAmount(text) || extractDate(text) || extractEntities(text).length > 0)) {
      bestId = caseState.scenario;
    }

    const matchedRule = SCENARIO_RULES.find(r => r.id === bestId);
    return {
      scenario: bestId,
      score: bestScore,
      severity: matchedRule ? matchedRule.severity : (caseState.severity || 'informativa')
    };
  }

  function updateCaseFromMessage(caseState, msg) {
    const entities = extractEntities(msg);
    const apps = extractApps(msg);
    const amount = extractAmount(msg);
    const date = extractDate(msg);
    const signals = extractSignals(msg);

    if (entities.length > 0) {
      caseState.entity = entities[0];
      caseState.entityName = entities[0].s || entities[0].n;
    }
    if (apps.length > 0) {
      const existingNums = new Set((caseState.apps || []).map(a => a.num));
      for (const a of apps) {
        if (!existingNums.has(a.num)) caseState.apps.push(a);
      }
    }
    if (amount) {
      caseState.amount = amount.formatted;
      caseState.amountNum = amount.num;
    }
    if (date) {
      caseState.date = date;
    }
    for (const ch of signals.channels) {
      if (!caseState.channels.includes(ch)) caseState.channels.push(ch);
    }
    if (signals.hasSharedOtpOrPaid) caseState.hasSharedOtpOrPaid = true;
    if (signals.installedApk) caseState.installedApk = true;

    const classification = classifyScenario(msg, signals, caseState);
    if (classification.scenario) {
      caseState.scenario = classification.scenario;
      caseState.severity = classification.severity;
      const mapped = SCENARIO_TO_CAUSA[classification.scenario];
      if (mapped) {
        caseState.causa = mapped.causa;
        caseState.causaLabel = mapped.label;
      }
    }

    if (msg && msg.trim().length > 4) {
      caseState.narrativeParts.push(msg.trim());
      if (caseState.narrativeParts.length > 6) {
        caseState.narrativeParts = caseState.narrativeParts.slice(-6);
      }
    }
    caseState.turns = (caseState.turns || 0) + 1;

    return { entities, apps, amount, date, signals, classification };
  }

  function buildCopilotoDraft(caseState) {
    if (!caseState || !caseState.scenario) return null;
    const complaintScenarios = new Set([
      'spei_vishing', 'cargo_no_reconocido', 'cobranza_extorsion',
      'app_montadeudas', 'seguro_no_contratado', 'falso_prestamo_anticipo',
      'retencion_bloqueo', 'cancelacion_ignorada', 'credito_cat',
      'moratorios_anatocismo', 'reus_publicidad'
    ]);
    if (!complaintScenarios.has(caseState.scenario)) return null;
    if (!caseState.entity && !caseState.amount && caseState.apps.length === 0 && caseState.scenario !== 'reus_publicidad') return null;

    const entityLabel = caseState.entityName ||
      (caseState.apps[0] ? `${caseState.apps[0].app} (App no regulada)` : 'Entidad por confirmar');
    const causaInfo = SCENARIO_TO_CAUSA[caseState.scenario] || {
      causa: 'Cargos no reconocidos en cuenta o tarjeta',
      label: 'Controversia financiera'
    };

    return {
      entity: caseState.entity || null,
      entityName: entityLabel,
      amount: caseState.amount || 'Por determinar',
      date: caseState.date || new Date().toISOString().split('T')[0],
      causa: caseState.causa || causaInfo.causa,
      causaLabel: caseState.causaLabel || causaInfo.label,
      scenario: caseState.scenario,
      rawText: (caseState.narrativeParts || []).join(' | ')
    };
  }

  function getMissingFollowUpQuestions(caseState) {
    const missing = [];
    const sc = caseState.scenario;
    const asked = new Set(caseState.askedSlots || []);

    const needsEntity = ['spei_vishing', 'cargo_no_reconocido', 'seguro_no_contratado', 'retencion_bloqueo', 'cancelacion_ignorada', 'buro_reestructura', 'moratorios_anatocismo'].includes(sc);
    const needsAmount = ['spei_vishing', 'cargo_no_reconocido', 'falso_prestamo_anticipo', 'retencion_bloqueo', 'seguro_no_contratado', 'moratorios_anatocismo'].includes(sc);

    if (needsEntity && !caseState.entity && !asked.has('entity')) {
      missing.push({ slot: 'entity', text: '¿Qué banco, fintech o aseguradora está involucrada?' });
    }
    if (needsAmount && !caseState.amount && !asked.has('amount')) {
      missing.push({ slot: 'amount', text: '¿De cuánto fue el monto afectado aproximadamente (en pesos)?' });
    }
    if (!caseState.date && !asked.has('date') && ['spei_vishing', 'cargo_no_reconocido', 'retencion_bloqueo'].includes(sc)) {
      missing.push({ slot: 'date', text: '¿En qué fecha ocurrió el incidente?' });
    }
    if ((sc === 'cobranza_extorsion' || sc === 'app_montadeudas') && caseState.apps.length === 0 && !caseState.entity && !asked.has('app_or_entity')) {
      missing.push({ slot: 'app_or_entity', text: '¿Cuál es el nombre exacto de la app o despacho que te está cobrando?' });
    }

    const picked = missing.slice(0, 2);
    for (const p of picked) {
      if (!caseState.askedSlots.includes(p.slot)) caseState.askedSlots.push(p.slot);
    }
    return picked;
  }

  function simplifyForSenior(text) {
    return (text || '')
      .replace(/\bSPEI\b/g, 'transferencia bancaria')
      .replace(/\bVishing\b/gi, 'llamada engañosa')
      .replace(/\bPhishing\b/gi, 'mensaje o enlace falso')
      .replace(/\bSmishing\b/gi, 'mensaje de texto falso')
      .replace(/\bOTP\b/g, 'código de seguridad')
      .replace(/\bNIP\b/g, 'número secreto')
      .replace(/\bCEP de Banxico\b/g, 'comprobante oficial de la transferencia')
      .replace(/\bAPK\b/g, 'aplicación fuera de la tienda oficial')
      .replace(/\bCAT \(Costo Anual Total\)/g, 'costo total anual del préstamo')
      .replace(/\bCAT\b/g, 'costo total anual')
      .replace(/\bUNE\b/g, 'área de atención a clientes del banco')
      .replace(/\bLPDUSF\b/g, 'Ley de Protección al Usuario')
      .replace(/\bCPF\b/g, 'Código Penal')
      .replace(/\bREDECO\b/g, 'Registro de Despachos de Cobranza')
      .replace(/\bREUS\b/g, 'Registro Público para bloquear publicidad')
      .replace(/\bAnatocismo\b/gi, 'cobro de intereses sobre otros intereses');
  }

  function formatEntityHeader(ent, senior) {
    if (!ent) return '';
    const guarantee = ent.garantia_depositos && ent.garantia_depositos.fondo_alterno
      ? ` • Respaldo: ${ent.garantia_depositos.fondo_alterno}`
      : '';
    const statusNote = ent.activa === false
      ? ` ⚠️ (Entidad ${ent.e}; verificar sucesora vigente antes de reclamar)`
      : '';
    return senior
      ? `🏛️ **Institución identificada:** ${ent.s || ent.n} (registrada ante CONDUSEF con folio #${ent.f}).${statusNote}`
      : `🏛️ **Entidad identificada en SIPRES:** ${ent.s || ent.n} (Folio #${ent.f} • ${ent.t} • Estatus: ${ent.e}${guarantee}).${statusNote}`;
  }

  function generateLocalResponse(caseState, turnInfo, options = {}) {
    const senior = Boolean(options && options.seniorMode);
    const sc = caseState.scenario;
    const ent = caseState.entity;
    const apps = caseState.apps || [];
    const actions = [];
    const lines = [];

    const contextHeader = [];
    if (ent) contextHeader.push(formatEntityHeader(ent, senior));
    if (apps.length > 0) {
      const a = apps[0];
      contextHeader.push(
        senior
          ? `📱 **Aplicación identificada:** ${a.app} (tiene ${Number(a.reportes).toLocaleString('es-MX')} quejas de otras personas).`
          : `📱 **App en Radar Comunitario:** ${a.app} (N° ${a.num} • ${Number(a.reportes).toLocaleString('es-MX')} reportes • CONDUSEF: ${a.condusef}).`
      );
    }

    switch (sc) {
      case 'cobranza_extorsion':
      case 'app_montadeudas': {
        const isUnregulatedApp = (apps[0] && apps[0].condusef === 'NO') || sc === 'app_montadeudas';
        lines.push('🚨 **Respira, estás a salvo: lo que describes es cobranza ilegítima / extorsión, no una deuda exigible por la fuerza.**');
        if (contextHeader.length) lines.push(contextHeader.join('\n'));
        lines.push('\n**Qué hacer HOY (pasos inmediatos):**');
        lines.push('1. **NO pagues ni negocies bajo amenaza:** los montadeudas suelen exigir "renovaciones" infinitas aunque pagues.');
        if (caseState.installedApk || sc === 'app_montadeudas') {
          lines.push('2. **Revoca permisos y desconecta:** entra a Ajustes > Aplicaciones, quítale permisos de **Contactos, Teléfono, Almacenamiento y Cámara**, y luego desinstálala.');
        } else {
          lines.push('2. **Bloquea y registra horario:** recuerda que el horario legal de cobranza permitida (REDECO) es únicamente de **8:00 a 21:00 horas** (hora del deudor).');
        }
        lines.push('3. **Preserva evidencia:** toma capturas de chats, números, audios y comprobantes antes de bloquear.');
        lines.push('4. **Avisa a tus contactos:** usa el botón inferior para copiar un aviso preventivo en tus grupos de WhatsApp.');
        if (isUnregulatedApp) {
          lines.push('\n⚖️ **Ruta legal correcta (App no regulada):** Al no estar inscrita en SIPRES, **CONDUSEF/REDECO carecen de competencia** (Art. 2.° IV LPDUSF). Procede denuncia penal por **Art. 284 Bis y 386 del CPF**, **Policía Cibernética (088)** y **PROFECO**.');
          actions.push({ label: '🚓 Generar Denuncia MP / 088', cmd: 'goto', arg: 'quejas' });
        } else {
          lines.push('\n⚖️ **Fundamento legal:** El **Art. 284 Bis del Código Penal Federal** castiga hasta con 4 años de prisión la cobranza extrajudicial ilícita y las Disposiciones **REDECO** prohíben amenazas, contacto a terceros y llamadas fuera de 8:00–21:00 h.');
          actions.push({ label: '⚖️ Queja REDECO (5 días)', cmd: 'queja' });
        }
        actions.push({ label: '🚓 Formato Denuncia 088', cmd: 'police', arg: (caseState.narrativeParts || []).join(' ').slice(0, 300) });
        actions.push({ label: '📋 Copiar Aviso para Contactos', cmd: 'shield', arg: apps[0]?.app || caseState.entityName || 'App de préstamo' });
        if (apps[0]) actions.push({ label: `Ver ficha ${apps[0].app}`, cmd: 'ficha', arg: String(apps[0].num) });
        break;
      }

      case 'reus_publicidad': {
        lines.push('📵 **Bloqueo de Publicidad y Telemarketing Financiero (REUS — CONDUSEF):**');
        if (contextHeader.length) lines.push(contextHeader.join('\n'));
        lines.push('\n**Cómo funciona y qué debes hacer HOY:**');
        lines.push('1. **Distingue publicidad vs. cobranza:** El **REUS** bloquea llamadas, SMS y correos con ofertas de tarjetas, seguros o préstamos por **2 años**. *(Nota: si tienes una deuda vigente, las llamadas de cobro no se bloquean con REUS, sino con REDECO si hay abusos o llamadas fuera de 8:00–21:00 h).*');
        lines.push('2. **Prepara tu registro local:** Puedes registrar hasta **2 teléfonos (fijo y móvil)** y **1 correo electrónico** sin compartir tus datos en servidores externos.');
        lines.push('3. **Activa el alta oficial:** Llama a CONDUSEF (`55 53 400 999`) o acude a una UAU con tu Guía Preparatoria REUS y descarga tu recordatorio de renovación a 23 meses.');
        actions.push({ label: '📵 Abrir Asistente REUS', cmd: 'goto', arg: 'directorio' });
        actions.push({ label: '📄 Generar Acuse REUS en PDF', cmd: 'goto', arg: 'quejas' });
        break;
      }

      case 'moratorios_anatocismo': {
        lines.push('⚖️ **Auditoría de Intereses Moratorios, Capital Vencido y Anatocismo:**');
        if (contextHeader.length) lines.push(contextHeader.join('\n'));
        lines.push('\n**Criterios jurídicos vigentes en México:**');
        lines.push('1. **Solo sobre capital vencido exigible:** Los intereses moratorios diarios (`base 360 días`) deben calcularse únicamente sobre las mensualidades vencidas e impagas, **nunca** sobre el saldo insoluto total no vencido ni acumulando ordinario + moratorio sobre el mismo periodo.');
        lines.push('2. **Prohibición de anatocismo (intereses sobre intereses):** El **Art. 363 del Código de Comercio** y el **Art. 2397 del CCF** prohíben capitalizar intereses vencidos para generar nuevos intereses salvo convenio expreso posterior.');
        lines.push('3. **Límite constitucional de Usura:** Conforme a las **Jurisprudencias 1a./J. 46/2014 y 1a./J. 47/2014 de la SCJN**, un juez puede reducir de oficio tasas notoriamente excesivas comparadas con el CAT/TEPP de Banxico.');
        actions.push({ label: '🧮 Abrir Auditoría Moratoria', cmd: 'goto', arg: 'credito' });
        actions.push({ label: '⚖️ Iniciar Reclamación UNE / CONDUSEF', cmd: 'queja' });
        break;
      }

      case 'spei_vishing': {
        lines.push('🚨 **Alerta Crítica (Fraude SPEI / Vishing Bancario): el tiempo es clave para reclamar el monto.**');
        if (contextHeader.length) lines.push(contextHeader.join('\n'));
        lines.push('\n**Qué hacer EN ESTE MOMENTO:**');
        lines.push('1. **Cuelga y llama tú al número oficial** del reverso de tu tarjeta (nunca devuelvas llamadas ni uses enlaces de SMS).');
        lines.push('2. **Bloquea tu app bancaria, token y tarjetas** desde la banca o con el asesor oficial y exige un **Folio de Aclaración**.');
        lines.push('3. **Descarga el CEP de Banxico:** con la clave de rastreo SPEI identifica la cuenta receptora; guarda capturas y solicita las bitácoras IP y de autenticación.');
        lines.push('4. **NO instales apps de soporte remoto** (AnyDesk/TeamViewer) ni entregues nuevos códigos OTP.');
        lines.push('\n⚖️ **Fundamento legal:** Invoca la **Jurisprudencia SCJN 1a./J. 17/2021 (10a.)** y la **Circular Única de Bancos (CNBV)**: corresponde al banco demostrar que siguió los procedimientos normativos y factores de autenticación para acreditar la fiabilidad de la transferencia.');

        actions.push({ label: '🚓 Denuncia 088', cmd: 'police', arg: (caseState.narrativeParts || []).join(' ').slice(0, 300) });
        actions.push({ label: '🔍 Ver Teléfono UNE en SIPRES', cmd: 'goto', arg: 'directorio' });
        actions.push({ label: '⚖️ Generar Queja SPEI (SCJN)', cmd: 'queja' });
        break;
      }

      case 'cargo_no_reconocido': {
        lines.push('⚠️ **Cargo No Reconocido en Tarjeta (Art. 23 LTOSF / Circular 14/2018): actúa hoy para proteger tu saldo.**');
        if (contextHeader.length) lines.push(contextHeader.join('\n'));
        lines.push('\n**Qué hacer HOY:**');
        lines.push('1. **Apaga o bloquea temporalmente tu tarjeta** desde la app oficial del banco para frenar nuevos cobros.');
        lines.push('2. **Levanta el reporte de cargo no reconocido** ante tu banco (UNE) dentro de las primeras **48 horas** (o hasta **90 días naturales** nacionales / **180 días** extranjero) y guarda tu folio.');
        lines.push('3. **Exige el abono provisional al 2.º día hábil bancario** si avisaste dentro de las 48 h y la prohibición de reporte negativo a Buró mientras se resuelve (máximo **45 días naturales** para dictamen).');
        lines.push('4. **NO pagues el monto objetado mientras está en aclaración** en tarjeta de crédito.');

        actions.push({ label: '📄 Solicitud Art. 23 LTOSF', cmd: 'queja' });
        actions.push({ label: '🔍 Buscar UNE en SIPRES', cmd: 'goto', arg: 'directorio' });
        actions.push({ label: '📊 Evaluar Impacto en Crédito', cmd: 'goto', arg: 'credito' });
        break;
      }

      case 'phishing_suplantacion': {
        lines.push('⚠️ **Alerta de Phishing / Suplantación de Identidad: no interactúes con el enlace ni entregues datos.**');
        if (contextHeader.length) lines.push(contextHeader.join('\n'));
        lines.push('\n**Qué hacer HOY:**');
        lines.push('1. **NO hagas clic en enlaces** ni respondas mensajes de "cuenta suspendida" o "movimiento urgente".');
        if (caseState.hasSharedOtpOrPaid) {
          lines.push('2. **Cambia de inmediato tus contraseñas** (banca, correo y WhatsApp), activa **verificación en dos pasos** y avisa a tu banco para bloquear accesos.');
        } else {
          lines.push('2. **Verifica siempre entrando directo** a tu app oficial o llamando al teléfono de tu tarjeta.');
        }
        lines.push('3. **Si suplantaron tu identidad o sacaron créditos a tu nombre:** solicita un **Reporte de Crédito Especial** en Buró/Círculo de Crédito y levanta denuncia por usurpación de identidad.');
        lines.push('\n⚖️ **Fundamento legal:** La usurpación de identidad y el acceso ilícito a sistemas informáticos están sancionados en el **Código Penal Federal (Arts. 211 Bis 1 y 386)**.');

        actions.push({ label: '🧠 Analizar en Lab. Heurístico', cmd: 'goto', arg: 'forense' });
        actions.push({ label: '🚓 Denuncia 088', cmd: 'police', arg: (caseState.narrativeParts || []).join(' ').slice(0, 300) });
        actions.push({ label: '⚖️ Iniciar Queja CONDUSEF', cmd: 'queja' });
        break;
      }

      case 'falso_prestamo_anticipo': {
        lines.push('🚨 **Alerta de Fraude (Falso Préstamo por Anticipo): ninguna financiera regulada pide dinero por adelantado.**');
        if (contextHeader.length) lines.push(contextHeader.join('\n'));
        lines.push('\n**Qué hacer HOY:**');
        lines.push('1. **NO deposites ni un peso más** (ni por "fianza", "seguro", "gastos de gestión", "OXXO", "Spin" o "liberación").');
        lines.push('2. **Corta comunicación** y guarda comprobantes de transferencia, conversaciones, nombres de supuestos asesores y cuentas CLABE.');
        lines.push('3. **Si enviaste INE o selfies:** mantente alerta por posible suplantación de identidad y activa alertas en Buró de Crédito.');
        lines.push('\n⚖️ **Fundamento legal:** Exigir anticipos simulando un crédito configura delito de **Fraude (Art. 386 CPF)** y captación irregular (**Art. 103 LIC**).');

        actions.push({ label: '🚓 Formato Denuncia 088', cmd: 'police', arg: (caseState.narrativeParts || []).join(' ').slice(0, 300) });
        actions.push({ label: '🔍 Verificar Entidad en SIPRES', cmd: 'goto', arg: 'directorio' });
        actions.push({ label: '📡 Reportar en Radar', cmd: 'goto', arg: 'radar' });
        break;
      }

      case 'retencion_bloqueo': {
        lines.push('⚠️ **Retención o Bloqueo Indebido de Fondos: tu salario y recursos tienen protección legal.**');
        if (contextHeader.length) lines.push(contextHeader.join('\n'));
        lines.push('\n**Qué hacer HOY:**');
        lines.push('1. **Exige por escrito el motivo del bloqueo o retención** ante la sucursal o UNE del banco con número de folio.');
        lines.push('2. **Si descontaron tu nómina sin orden judicial ("cobro a lo chino"):** solicita la devolución inmediata por afectación al mínimo vital.');
        lines.push('3. **Si no responden en 48-72 hrs:** presenta queja formal ante CONDUSEF anexando tu estado de cuenta.');
        lines.push('\n⚖️ **Fundamento legal:** Conforme a la **LPDUSF (Art. 68)** y criterios de **SCJN**, las instituciones no pueden retener arbitrariamente recursos ni disponer de tu salario fuera de mandato pactado o judicial.');

        actions.push({ label: '⚖️ Redactar Queja CONDUSEF', cmd: 'queja' });
        actions.push({ label: '🔍 Ver Ficha SIPRES', cmd: 'goto', arg: 'directorio' });
        break;
      }

      case 'seguro_no_contratado': {
        lines.push('⚠️ **Seguro No Solicitado o Negativa de Indemnización: puedes exigir cancelación y reembolso.**');
        if (contextHeader.length) lines.push(contextHeader.join('\n'));
        lines.push('\n**Qué hacer HOY:**');
        lines.push('1. **Solicita la póliza o grabación donde supuestamente aceptaste** (si no existe consentimiento expreso, deben cancelar y reembolsar).');
        lines.push('2. **En caso de negativa de pago de siniestro:** pide la carta de rechazo fundada con la cláusula exacta.');
        lines.push('3. **Presenta reclamación ante CONDUSEF** adjuntando estados de cuenta o póliza.');
        lines.push('\n⚖️ **Fundamento legal:** **Ley sobre el Contrato de Seguro (Art. 81 LSCS)** y **Art. 68 LPDUSF** obligan a acreditar tu consentimiento expreso para cualquier cargo.');

        actions.push({ label: '⚖️ Generar Queja CONDUSEF', cmd: 'queja' });
        actions.push({ label: '🔍 Verificar Aseguradora en SIPRES', cmd: 'goto', arg: 'directorio' });
        break;
      }

      case 'cancelacion_ignorada': {
        lines.push('⚠️ **Cancelación Ignorada o Trabas para Dar de Baja: tienes derecho a cancelar sin penalizaciones indebidas.**');
        if (contextHeader.length) lines.push(contextHeader.join('\n'));
        lines.push('\n**Qué hacer HOY:**');
        lines.push('1. **Asegúrate de estar en ceros** (o documenta que intentaste liquidar) y solicita la cancelación por escrito o teléfono pidiendo **folio de baja**.');
        lines.push('2. **Si siguen cobrando anualidad o comisiones tras tu solicitud:** reclama los cargos posteriores ante la UNE y CONDUSEF.');
        lines.push('\n⚖️ **Fundamento legal:** Las **Disposiciones de la Ley para la Transparencia y Ordenamiento de los Servicios Financieros (LTOSF)** prohíben obstáculos injustificados para cancelar contratos de adhesión.');

        actions.push({ label: '⚖️ Iniciar Queja CONDUSEF', cmd: 'queja' });
        actions.push({ label: '🔍 Buscar UNE en SIPRES', cmd: 'goto', arg: 'directorio' });
        break;
      }

      case 'buro_reestructura': {
        lines.push('📘 **Orientación sobre Buró de Crédito, Quitas y Reestructuras:**');
        if (contextHeader.length) lines.push(contextHeader.join('\n'));
        lines.push('\n**Lo que debes saber HOY:**');
        lines.push('1. **Nadie puede "borrarte" del Buró pagando por fuera:** es estafa. Solo se actualiza al liquidar, reestructurar o cumplir los plazos de ley (1 a 6 años según monto en UDIS).');
        lines.push('2. **Si negocias una "quita" o convenio:** exige **primero la carta convenio por escrito** con membrete y fecha antes de depositar, y luego tu **carta finiquito**.');
        lines.push('3. **Si hay un error en tu historial:** puedes meter una reclamación gratuita directa en Buró de Crédito / Círculo de Crédito o vía CONDUSEF.');
        lines.push('\n⚖️ **Fundamento legal:** **Ley para Regular las Sociedades de Información Crediticia** (Art. 23 sobre plazos de eliminación y Art. 42 sobre reclamaciones gratuitas).');

        actions.push({ label: '📊 Simular Crédito / Pagos', cmd: 'goto', arg: 'credito' });
        actions.push({ label: '⚖️ Queja por Error en Buró', cmd: 'queja' });
        break;
      }

      case 'credito_cat': {
        lines.push('📊 **Evaluación de Crédito, Tasas y CAT Real:**');
        if (contextHeader.length) lines.push(contextHeader.join('\n'));
        lines.push('\n1. Verifica siempre el **CAT (Costo Anual Total)** y no solo la tasa mensual aparente.');
        lines.push('2. Usa nuestro **Medidor de Crédito** para comparar contra referencias TEPP/Banxico y criterios de **usura de la SCJN**.');
        actions.push({ label: '📊 Abrir Medidor de Crédito', cmd: 'goto', arg: 'credito' });
        actions.push({ label: '🔍 Verificar Financiera en SIPRES', cmd: 'goto', arg: 'directorio' });
        break;
      }

      default: {
        if (ent) {
          lines.push(`🏛️ **${ent.n}** (Razón Social: **${ent.s}**)`);
          lines.push(`• **Folio SIPRES:** ${ent.f} | **Sector:** ${ent.t} | **Estatus:** ${ent.e}`);
          lines.push(`• **Sede:** ${ent.d}${ent.garantia_depositos ? ` | **Garantía:** ${ent.garantia_depositos.fondo_alterno}` : ''}`);
          if (ent.nota_regulatoria) lines.push(`• ℹ️ ${ent.nota_regulatoria}`);
          lines.push('\nEs una entidad registrada en SIPRES. **Elige qué te ocurrió con esta institución** para darte los pasos exactos:');
          actions.push({ label: '💸 Cargo o SPEI no reconocido', cmd: 'command', arg: `Tengo un cargo no reconocido con ${ent.s}` });
          actions.push({ label: '🔒 Bloqueo o retención', cmd: 'command', arg: `Me retuvieron dinero en ${ent.s}` });
          actions.push({ label: '📵 Bloquear llamadas de ofertas (REUS)', cmd: 'command', arg: `Quiero bloquear llamadas de publicidad con REUS de ${ent.n}` });
          actions.push({ label: `Ver en SIPRES (#${ent.f})`, cmd: 'goto', arg: 'directorio' });
        } else if (apps.length > 0) {
          const a = apps[0];
          lines.push(`📱 **${a.app}** (N° ${a.num} en Radar Comunitario)`);
          lines.push(`• **Reportes ciudadanos:** ${Number(a.reportes).toLocaleString('es-MX')} | **CONDUSEF:** ${a.condusef}`);
          lines.push(`• **Google Play:** ${a.googlePlay} | **APK externo:** ${a.apk}`);
          lines.push('\n**¿En qué etapa estás con esta app?** Selecciona una opción para guiarte paso a paso:');
          actions.push({ label: '🚨 Me están amenazando', cmd: 'command', arg: `Me están amenazando los de ${a.app}` });
          actions.push({ label: '📲 Ya la instalé / di permisos', cmd: 'command', arg: `Instalé la app ${a.app} y tiene mis contactos` });
          actions.push({ label: `Ver ficha de ${a.app}`, cmd: 'ficha', arg: String(a.num) });
        } else {
          lines.push('Estoy aquí para guiarte paso a paso (100% local y privado en tu navegador). **Dime o selecciona qué situación estás viviendo** para activar el protocolo exacto:');
          lines.push('• Puedes contarme libremente qué pasó (ej. *"me llamaron del banco y transferí"*, *"me cobran moratorios sobre el total"*, *"me llaman para ofrecer tarjetas"* o *"me amenazan de una app"*), o tocar una opción:');
          actions.push({ label: '🚨 Me amenazan / cobranza agresiva', cmd: 'command', arg: 'Me están amenazando y hostigando por una deuda' });
          actions.push({ label: '💸 Transferencia SPEI o cargo falso', cmd: 'command', arg: 'Me hicieron un cargo o transferencia que no reconozco' });
          actions.push({ label: '📵 Bloquear llamadas publicitarias (REUS)', cmd: 'command', arg: 'Me llaman diario para ofrecer tarjetas y publicidad financiera REUS' });
          actions.push({ label: '🧮 Moratorios o intereses sobre intereses', cmd: 'command', arg: 'Me cobran intereses moratorios sobre el saldo total y anatocismo' });
          actions.push({ label: '📱 App de préstamo / montadeudas', cmd: 'command', arg: 'Bajé una app de préstamo y me cobran intereses impagables' });
          actions.push({ label: '⚠️ Me piden anticipo por préstamo', cmd: 'command', arg: 'Me piden depositar un anticipo para liberar un préstamo' });
        }
        break;
      }
    }

    const caseChips = [];
    if (caseState.entityName) caseChips.push(caseState.entityName);
    else if (apps[0]) caseChips.push(apps[0].app);
    if (caseState.amount) caseChips.push(`$${caseState.amount} MXN`);
    if (caseState.date) caseChips.push(caseState.date);
    if (sc && caseChips.length > 0) {
      lines.push(`\n🗂️ **Expediente en curso:** ${caseChips.join(' • ')}`);
    }

    if (sc && sc !== 'credito_cat' && sc !== 'reus_publicidad') {
      const followUps = getMissingFollowUpQuestions(caseState);
      if (followUps.length > 0) {
        lines.push('\n📋 **Siguiente paso — respóndeme esto para completar tu expediente:**');
        followUps.forEach(q => lines.push(`• ${q.text}`));
      }
    }

    const copilotoDraft = buildCopilotoDraft(caseState);
    let finalText = lines.join('\n');
    if (senior) {
      finalText = simplifyForSenior(finalText) + '\n\n🤝 **Consejo:** si se siente nervioso(a), no tome ninguna decisión con prisa y pida a un familiar de confianza que revise esto con usted.';
    }

    return {
      text: finalText,
      actions,
      copilotoDraft
    };
  }

  function escapeRegex(str) {
    return str.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  }

  global.EscudoBotEngine = {
    createEmptyCaseState,
    loadCaseState,
    saveCaseState,
    loadChatHistory,
    saveChatHistory,
    clearSessionStorage,
    extractEntities,
    extractApps,
    extractAmount,
    extractDate,
    updateCaseFromMessage,
    buildCopilotoDraft,
    generateLocalResponse
  };
})(window);
