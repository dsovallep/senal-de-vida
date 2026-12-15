// Build the slides as a PowerPoint file, ready to import into Canva.
// Run: python docs/presentacion/figuras.py, then node docs/presentacion/diapositivas.js
// Needs the npm packages pptxgenjs, react, react-dom, react-icons and sharp.
// The speaker notes are the script in docs/exposicion/guion-y-preguntas.md, so they never differ.
const fs = require("fs");
const path = require("path");
const pptxgen = require("pptxgenjs");
const React = require("react");
const { renderToStaticMarkup } = require("react-dom/server");
const sharp = require("sharp");
const fa = require("react-icons/fa");

const FIG = path.join(__dirname, "fig");
const SCRIPT = path.join(__dirname, "../exposicion/guion-y-preguntas.md");
const NAVY = "04204B", CARD = "0D3166", BLUE = "2A80E2", ORANGE = "E86A12", WHITE = "FFFFFF";
const MIST = "EEF3FA", GREY = "4A5B78", ICE = "BFD0E8";
const W = 13.333, M = 0.6;
// Full project name, the same as the title of the article.
const PROJECT = "Detección de una persona que manipula un teléfono Android mediante la correlación entre el acelerómetro y la pantalla táctil";

const pres = new pptxgen();
pres.layout = "LAYOUT_WIDE";
pres.title = PROJECT;
pres.author = "David Sneider Ovalle Pineda";
pres.theme = { headFontFace: "Arial", bodyFontFace: "Arial" };

const title = (color, place = { y: 0.45, w: W - 2 * M, h: 0.9, fontSize: 38, valign: "middle" }) => ({
  placeholder: { options: { name: "title", type: "title", x: M, bold: true, color, align: "left", margin: 0, ...place }, text: "" },
});
const number = (color) => ({ x: W - 1.0, y: 7.0, w: 0.5, h: 0.3, fontSize: 12, color, align: "right" });
pres.defineSlideMaster({ title: "CLARA", background: { color: WHITE }, objects: [title(NAVY)], slideNumber: number(GREY) });
pres.defineSlideMaster({ title: "OSCURA", background: { color: NAVY }, objects: [title(WHITE)], slideNumber: number(ICE) });

pres.defineSlideMaster({ title: "PORTADA", background: { color: NAVY }, objects: [title(WHITE, { y: 0.9, w: 8.2, h: 2.75, fontSize: 32, valign: "bottom" })] });
pres.defineSlideMaster({ title: "CIERRE", background: { color: NAVY }, objects: [title(WHITE, { y: 1.5, w: 8.0, h: 2.2, fontSize: 56, valign: "bottom" })] });

const script = fs.readFileSync(SCRIPT, "utf8").split(/^## Guion/m)[1].split(/^## /m)[0];
function notes(n) {
  const part = script.split(new RegExp(`^### ${n}\\. `, "m"))[1].split(/^### /m)[0];
  return part.split("\n").slice(1).filter((l) => !l.startsWith("*[")).join("\n").replace(/\*\*/g, "").trim();
}

let count = 0;
function slide(masterName, heading) {
  const s = pres.addSlide({ masterName });
  if (heading) s.addText(heading, { placeholder: "title" });
  s.addNotes(notes(++count));
  return s;
}
const text = (s, t, o) => s.addText(t, { isTextBox: true, margin: 0, fontFace: "Arial", color: NAVY, fontSize: 18, valign: "top", ...o });
const card = (s, x, y, w, h, color = MIST, radius = 0.15) =>
  s.addShape(pres.ShapeType.roundRect, { x, y, w, h, fill: { color }, line: { color, width: 0 }, rectRadius: radius });
const circle = (s, x, y, d, color) => s.addShape(pres.ShapeType.ellipse, { x, y, w: d, h: d, fill: { color }, line: { color, width: 0 } });
const image = (s, name, x, y, w, ratio, altText) => s.addImage({ path: path.join(FIG, name + ".png"), x, y, w, h: w * ratio, altText });
const PHONE = 2184 / 1080;

async function icon(s, Icon, x, y, d, back, front = WHITE) {
  const svg = renderToStaticMarkup(React.createElement(Icon, { color: "#" + front, size: 256 }));
  const png = await sharp(Buffer.from(svg)).resize(256, 256, { fit: "contain", background: { r: 0, g: 0, b: 0, alpha: 0 } }).png().toBuffer();
  circle(s, x, y, d, back);
  const p = d * 0.25;
  s.addImage({ data: "image/png;base64," + png.toString("base64"), x: x + p, y: y + p, w: d - 2 * p, h: d - 2 * p });
}

async function main() {
  let s;

  // 1. Cover
  s = slide("PORTADA", PROJECT);
  text(s, [{ text: "Aplicación: ", options: { color: ICE } }, { text: "Señal de vida", options: { color: WHITE, bold: true } }], { x: M, y: 3.9, w: 7.6, h: 0.55, fontSize: 26 });
  text(s, "¿Hay alguna persona manipulando el teléfono?", { x: M, y: 4.55, w: 8.2, h: 0.55, fontSize: 24, color: "FF9A52", bold: true });
  text(s, "David Sneider Ovalle Pineda\nTeoría de la Información · Universidad Nacional de Colombia\n16 de diciembre de 2026", { x: M, y: 5.65, w: 7.6, h: 1.2, fontSize: 16, color: ICE });
  image(s, "app_persona_mano", 9.25, 0.45, 3.27, PHONE, "La app diciendo PERSONA");

  // 2. The problem
  s = slide("CLARA", "Tras un terremoto, ¿dónde hay alguien vivo?");
  const steps = [
    [fa.FaHouseDamage, BLUE, "Hay escombros", "No se puede ver quién está debajo"],
    [fa.FaMobileAlt, BLUE, "Hay un teléfono", "Casi todos llevamos uno encima"],
    [fa.FaHandPointer, ORANGE, "Alguien lo manipula", "Muy probablemente, una persona con vida"],
  ];
  for (const [i, [Icon, color, head, body]] of steps.entries()) {
    const x = M + i * 4.12;
    card(s, x, 1.85, 3.88, 3.3);
    await icon(s, Icon, x + 1.34, 2.15, 1.2, color);
    text(s, head, { x: x + 0.2, y: 3.6, w: 3.48, h: 0.5, fontSize: 24, bold: true, align: "center" });
    text(s, body, { x: x + 0.3, y: 4.15, w: 3.28, h: 0.8, fontSize: 17, color: GREY, align: "center" });
  }
  text(s, "Buscamos que el mismo teléfono nos lo indique", { x: M, y: 5.65, w: W - 2 * M, h: 0.8, fontSize: 28, bold: true, color: ORANGE, align: "center", valign: "middle" });

  // 3. The idea
  s = slide("CLARA", "La idea: un toque real sacude el teléfono");
  const sensors = [
    [fa.FaHandPointer, ORANGE, "La pantalla", "Siente los toques, pero el agua o un escombro la engañan"],
    [fa.FaArrowsAlt, BLUE, "El acelerómetro", "Siente las sacudidas, pero no sabe si es una mano o una máquina"],
  ];
  for (const [i, [Icon, color, head, body]] of sensors.entries()) {
    const y = 1.75 + i * 1.65;
    await icon(s, Icon, M, y, 0.9, color);
    text(s, head, { x: M + 1.15, y: y - 0.02, w: 3.6, h: 0.4, fontSize: 22, bold: true });
    text(s, body, { x: M + 1.15, y: y + 0.42, w: 3.6, h: 1.0, fontSize: 16, color: GREY });
  }
  card(s, M, 5.15, 4.75, 1.45, ORANGE);
  text(s, "Si los dos avisan al mismo tiempo, es muy difícil que sea casualidad", { x: M + 0.25, y: 5.15, w: 4.25, h: 1.45, fontSize: 20, bold: true, color: WHITE, valign: "middle" });
  image(s, "toque", 5.75, 1.7, 6.95, 5 / 8.6, "Movimiento alrededor del instante del toque: sube justo en el toque");
  text(s, "90 toques reales en la mesa: la línea es el toque típico y la franja, la mitad del centro", { x: 5.75, y: 5.95, w: 6.95, h: 0.6, fontSize: 14, color: GREY, align: "center" });

  // 4. How it was tested
  s = slide("CLARA", "Cómo probé la idea: 70 grabaciones");
  const groups = [
    [ORANGE, "Con persona", M, [[fa.FaHandPointer, "En la mano, tocando"], [fa.FaHandHolding, "En la mano, sin tocar"], [fa.FaHandPointDown, "En la mesa, tocando"], [fa.FaWalking, "En el bolsillo, caminando"]]],
    [BLUE, "Sin persona", 4.95, [[fa.FaBed, "Quieto en la mesa"], [fa.FaMobileAlt, "Junto a un celular que vibra"], [fa.FaVolumeUp, "Sobre un parlante"]]],
  ];
  for (const [color, head, x, items] of groups) {
    card(s, x, 1.75, 4.1, 4.85);
    text(s, head, { x: x + 0.3, y: 1.95, w: 3.5, h: 0.5, fontSize: 24, bold: true, color });
    for (const [i, [Icon, label]] of items.entries()) {
      const y = 2.7 + i * 0.95;
      await icon(s, Icon, x + 0.3, y, 0.7, color);
      text(s, label, { x: x + 1.2, y, w: 2.75, h: 0.7, fontSize: 17, valign: "middle" });
    }
  }
  for (const [y, n, head, body, color] of [[1.75, "35", "para diseñar", "Con estas elegí las reglas", CARD], [4.275, "35", "para el examen", "Estas no las miré antes", NAVY]]) {
    card(s, 9.3, y, 3.43, 2.325, color);
    text(s, n, { x: 9.55, y: y + 0.2, w: 1.3, h: 0.95, fontSize: 54, bold: true, color: WHITE, valign: "middle" });
    text(s, head, { x: 10.85, y: y + 0.2, w: 1.75, h: 0.95, fontSize: 18, bold: true, color: "FF9A52", valign: "middle" });
    text(s, body, { x: 9.55, y: y + 1.35, w: 3.0, h: 0.7, fontSize: 16, color: ICE });
  }

  // 5. What is measured
  s = slide("CLARA", "Cada 2 segundos se miden 3 cosas");
  const measures = [
    ["fuerza", "1. La fuerza", "¿Qué tan fuerte se mueve?", "Potencia"],
    ["rapidez", "2. La rapidez", "¿Qué tan rápido se repite?", "Frecuencia: la torre más alta"],
    ["golpe", "3. La sacudida", "¿Saltó justo al tocarlo?", "Comparada con la calma"],
  ];
  measures.forEach(([fig, head, question, name], i) => {
    const x = M + i * 4.12;
    s.addShape(pres.ShapeType.roundRect, { x, y: 1.75, w: 3.88, h: 4.85, fill: { color: WHITE }, line: { color: "C9D6E8", width: 1.5 }, rectRadius: 0.15 });
    text(s, head, { x: x + 0.3, y: 2.0, w: 3.4, h: 0.5, fontSize: 24, bold: true });
    text(s, question, { x: x + 0.3, y: 2.5, w: 3.4, h: 0.4, fontSize: 17, color: GREY });
    image(s, fig, x + 0.2, 3.2, 3.48, 2.5 / 4.6, head);
    card(s, x + 0.3, 5.75, 3.28, 0.55, MIST, 0.12);
    text(s, name, { x: x + 0.3, y: 5.75, w: 3.28, h: 0.55, fontSize: 15, bold: true, align: "center", valign: "middle" });
  });

  // 6. The rules
  s = slide("CLARA", "4 preguntas: la primera que diga sí, decide");
  const rules = [["¿Toque con sacudida?", true, "Sacudida: 5,8 veces la calma o más"], ["¿Está casi quieto?", false, "Fuerza: menos de 0,0065"], ["¿Se mueve lento?", true, "Rapidez: menos de 36 por segundo"], ["¿Vibra rápido?", false, "Rapidez: 36 por segundo o más"]];
  rules.forEach(([question, human, limit], i) => {
    const y = 1.75 + i * 1.23;
    card(s, M, y, 5.85, 1.08);
    circle(s, M + 0.2, y + 0.24, 0.6, NAVY);
    text(s, String(i + 1), { x: M + 0.2, y: y + 0.24, w: 0.6, h: 0.6, fontSize: 20, bold: true, color: WHITE, align: "center", valign: "middle" });
    text(s, question, { x: M + 1.0, y: y + 0.17, w: 3.3, h: 0.4, fontSize: 16, bold: true, valign: "middle" });
    text(s, limit, { x: M + 1.0, y: y + 0.57, w: 3.3, h: 0.35, fontSize: 14, color: GREY, valign: "middle" });
    card(s, M + 4.3, y + 0.27, 1.45, 0.54, human ? ORANGE : BLUE, 0.27);
    text(s, human ? "PERSONA" : "NADIE", { x: M + 4.3, y: y + 0.27, w: 1.45, h: 0.54, fontSize: 14, bold: true, color: WHITE, align: "center", valign: "middle" });
  });
  image(s, "mapa", 6.65, 1.85, 6.2, 6 / 8.2, "Mapa de fuerza y rapidez con los límites de las reglas");

  // 7. The detector live (the video goes here)
  s = slide("OSCURA", "El detector en vivo");
  const answers = [["app_nadie", "Quieto en la mesa", "Nadie: casi no se mueve", "6DB1FF"], ["app_persona_toque", "Lo toco", "Persona: toque y sacudida coinciden", "FF9A52"], ["app_persona_mano", "Lo sostengo sin tocar", "Persona: se mueve lento", "FF9A52"]];
  answers.forEach(([shot, head, body, color], i) => {
    const x = M + i * 4.12;
    image(s, shot, x + 0.75, 1.4, 2.38, PHONE, "Captura de la app. " + body);
    text(s, head, { x, y: 6.3, w: 3.88, h: 0.4, fontSize: 20, bold: true, color: WHITE, align: "center" });
    text(s, body, { x, y: 6.7, w: 3.88, h: 0.4, fontSize: 16, color, align: "center" });
  });

  // 8. Results: one dot per recording (docs/resultados-eval.md)
  s = slide("CLARA", "Resultado: acertó 32 de 35 grabaciones nuevas");
  const scenarios = [["En la mano, tocando", true, 5], ["En la mano, sin tocar", true, 5], ["En la mesa, tocando", true, 5], ["En el bolsillo, caminando", true, 5], ["Quieto en la mesa", false, 5], ["Sobre un parlante", false, 5], ["Junto a un celular que vibra", false, 2]];
  scenarios.forEach(([label, human, right], i) => {
    const y = 1.75 + i * 0.64 + (human ? 0 : 0.25);
    text(s, label, { x: M, y, w: 3.7, h: 0.46, fontSize: 18, valign: "middle" });
    for (let d = 0; d < 5; d++) {
      const ok = d < right;
      circle(s, 4.5 + d * 0.62, y, 0.46, ok === human ? ORANGE : BLUE);
      if (!ok) text(s, "✕", { x: 4.5 + d * 0.62, y, w: 0.46, h: 0.46, fontSize: 18, bold: true, color: WHITE, align: "center", valign: "middle" });
    }
  });
  circle(s, M, 6.72, 0.22, ORANGE);
  text(s, "dijo persona", { x: M + 0.32, y: 6.63, w: 1.5, h: 0.4, fontSize: 14, color: GREY, valign: "middle" });
  circle(s, M + 1.9, 6.72, 0.22, BLUE);
  text(s, "dijo nadie", { x: M + 2.22, y: 6.63, w: 1.2, h: 0.4, fontSize: 14, color: GREY, valign: "middle" });
  text(s, "✕ se equivocó", { x: M + 3.5, y: 6.63, w: 1.8, h: 0.4, fontSize: 14, color: GREY, valign: "middle" });
  [[1.75, "20 de 20", "con persona: la encontró siempre", ORANGE], [4.275, "12 de 15", "sin persona: falló con el celular que vibra", BLUE]].forEach(([y, big, small, color]) => {
    card(s, 8.3, y, 4.43, 2.325, color);
    text(s, big, { x: 8.6, y: y + 0.3, w: 3.9, h: 0.95, fontSize: 50, bold: true, color: WHITE, valign: "middle" });
    text(s, small, { x: 8.6, y: y + 1.3, w: 3.9, h: 0.75, fontSize: 18, bold: true, color: WHITE });
  });

  // 9. Is it luck? Counts from analysis/steps_data.py, percentages from docs/resultados-eval.md
  s = slide("CLARA", "¿Es casualidad? No: 81 contra 15");
  text(s, "De 95 toques en la mesa, ¿cuántos vinieron con su sacudida?", { x: M, y: 1.4, w: W - 2 * M, h: 0.45, fontSize: 20, color: GREY });
  [["Lo real", "", 81, ORANGE], ["Por suerte, lo normal", "toques corridos al azar", 15, "8FA3C0"], ["Por suerte, lo máximo", "en 1000 intentos", 29, "8FA3C0"]].forEach(([label, detail, value, color], i) => {
    const y = 2.1 + i * 0.92, x = 4.2, full = 7.4;
    text(s, label, { x: M, y: detail ? y : y + 0.16, w: 3.5, h: 0.38, fontSize: 20, bold: true, valign: "middle" });
    if (detail) text(s, detail, { x: M, y: y + 0.38, w: 3.5, h: 0.3, fontSize: 14, color: GREY, valign: "middle" });
    s.addShape(pres.ShapeType.rect, { x, y, w: full, h: 0.7, fill: { color: MIST }, line: { color: MIST, width: 0 } });
    s.addShape(pres.ShapeType.rect, { x, y, w: full * value / 95, h: 0.7, fill: { color }, line: { color, width: 0 } });
    text(s, String(value), { x: 11.8, y, w: 0.95, h: 0.7, fontSize: 32, bold: true, color: i ? GREY : ORANGE, valign: "middle" });
  });
  card(s, M, 5.05, W - 2 * M, 1.7, NAVY);
  text(s, "¿Cuánta duda sobre el toque quita mirar el acelerómetro?", { x: M + 0.35, y: 5.2, w: 4.3, h: 0.75, fontSize: 18, bold: true, color: WHITE, valign: "middle" });
  text(s, "Información mutua: I(T;A) / H(T)", { x: M + 0.35, y: 6.05, w: 4.3, h: 0.45, fontSize: 16, color: "FF9A52", valign: "middle" });
  [["52 %", "en la mesa"], ["24 %", "en la mano"], ["2 % o menos", "con toques al azar"]].forEach(([big, small], i) => {
    const x = 5.6 + i * 2.2, w = i < 2 ? 2.0 : 2.6;
    text(s, big, { x, y: 5.3, w, h: 0.75, fontSize: i < 2 ? 40 : 26, bold: true, color: i < 2 ? "FF9A52" : ICE, valign: "middle" });
    text(s, small, { x, y: 6.1, w, h: 0.4, fontSize: 16, color: WHITE, valign: "middle" });
  });

  // 10. Limits and conclusion
  s = slide("CLARA", "Límites y conclusión");
  const limits = [[fa.FaHouseDamage, "Un sismo o una lavadora se mueven lento: parecen una persona"], [fa.FaHandPointer, "Un toque muy suave en la mesa casi no sacude el teléfono"], [fa.FaBed, "Una persona inmóvil no se detecta"], [fa.FaMobileAlt, "Solo probé un teléfono: Samsung A14"]];
  for (const [i, [Icon, label]] of limits.entries()) {
    const y = 1.85 + i * 1.22;
    await icon(s, Icon, M, y, 0.85, BLUE);
    text(s, label, { x: M + 1.1, y, w: 4.9, h: 0.85, fontSize: 18, valign: "middle" });
  }
  card(s, 7.2, 1.75, 5.53, 4.85, NAVY);
  text(s, "Dos sensores juntos dicen más que cada uno por separado", { x: 7.6, y: 2.15, w: 4.75, h: 2.1, fontSize: 30, bold: true, color: WHITE });
  text(s, "Con 4 preguntas sencillas, el teléfono reconoció a la persona en las 20 grabaciones en que estaba", { x: 7.6, y: 4.65, w: 4.75, h: 1.5, fontSize: 19, color: ICE });

  // 11. Thanks
  s = slide("CIERRE", "Gracias");
  text(s, "¿Preguntas?", { x: M, y: 3.95, w: 7.6, h: 0.7, fontSize: 30, bold: true, color: "FF9A52" });
  image(s, "app_persona_toque", 9.25, 0.45, 3.27, PHONE, "La app diciendo PERSONA");

  await pres.writeFile({ fileName: path.join(__dirname, "diapositivas.pptx") });
}
main();
