const MESSAGES = {
    upload: ["Reading the PDF", "Extracting obligations and exceptions", "Looking for unclear wording",
             "Scoring clarity and monitorability", "Storing the clauses in ChromaDB"],
    accuse: ["Finding the closest clauses", "Comparing them with the accusation", "Writing the assessment"]
};

document.querySelectorAll("form[data-busy]").forEach(form => {
    form.addEventListener("submit", () => {
        const busy = document.getElementById("busy");
        const text = document.getElementById("busy-text");
        const messages = MESSAGES[form.dataset.busy];
        let i = 0;
        text.textContent = messages[0];
        busy.classList.add("on");
        setInterval(() => { i = Math.min(i + 1, messages.length - 1); text.textContent = messages[i]; }, 4500);
    });
});

document.querySelectorAll(".gauge-num span, .tiles b, .stats b").forEach(el => {
    const target = parseInt(el.textContent, 10);
    if (isNaN(target) || window.matchMedia("(prefers-reduced-motion: reduce)").matches) return;
    const start = performance.now();
    function tick(now) {
        const t = Math.min((now - start) / 900, 1);
        el.textContent = Math.round(target * (1 - Math.pow(1 - t, 3)));
        if (t < 1) requestAnimationFrame(tick);
    }
    requestAnimationFrame(tick);
});

//graficul radar pentru cele patru criterii (citeste data-name si data-score)
const radar = document.getElementById("radar");
if (radar) {
    const items = [...document.querySelectorAll(".criterion[data-score]")];
    const NS = "http://www.w3.org/2000/svg";
    const cx = 100, cy = 100, r = 70;
    const point = (i, value) => {
        const angle = -Math.PI / 2 + (2 * Math.PI * i) / items.length;
        return [cx + Math.cos(angle) * r * value, cy + Math.sin(angle) * r * value];
    };
    const add = (tag, attrs, text) => {
        const el = document.createElementNS(NS, tag);
        for (const k in attrs) el.setAttribute(k, attrs[k]);
        if (text) el.textContent = text;
        radar.appendChild(el);
        return el;
    };
    const pts = (value) => items.map((_, i) => point(i, value).join(",")).join(" ");

    [0.25, 0.5, 0.75, 1].forEach(v => add("polygon", { points: pts(v), fill: "none", stroke: "rgba(0,40,10,.25)", "stroke-width": 1 }));
    items.forEach((_, i) => { const [x, y] = point(i, 1); add("line", { x1: cx, y1: cy, x2: x, y2: y, stroke: "rgba(0,40,10,.2)" }); });

    const values = items.map(el => Number(el.dataset.score) / 100);
    add("polygon", {
        points: values.map((v, i) => point(i, v).join(",")).join(" "),
        fill: "rgba(8,60,25,.28)", stroke: "#0b3d1c", "stroke-width": 2, "stroke-linejoin": "round"
    });
    values.forEach((v, i) => { const [x, y] = point(i, v); add("circle", { cx: x, cy: y, r: 3.5, fill: "#0b3d1c" }); });

    items.forEach((el, i) => {
        const [x, y] = point(i, 1.2);
        const name = el.dataset.name === "Violation conditions" ? "Violations" : el.dataset.name;
        const anchor = Math.abs(x - cx) < 5 ? "middle" : (x > cx ? "start" : "end");
        add("text", { x: x, y: y + 4, "text-anchor": anchor, "font-size": 11, "font-weight": 600, fill: "#0b3d1c" }, name);
    });
}

// cardul din mijloc de pe prima pagina: trei slide-uri, se schimba la 9 secunde sau la click pe tab
const showcase = document.getElementById("showcase");
if (showcase) {
    const tabs = [...showcase.querySelectorAll(".mode button")];
    const slides = [...showcase.querySelectorAll(".slide")];
    let current = 0;
    let timer = null;

    function show(i) {
        current = i;
        tabs.forEach((t, n) => t.classList.toggle("on", n === i));
        slides.forEach((s, n) => s.classList.toggle("on", n === i));
    }
    function start() {
        if (slides.length < 2 || window.matchMedia("(prefers-reduced-motion: reduce)").matches) return;
        timer = setInterval(() => show((current + 1) % slides.length), 9000);
    }
    function stop() { clearInterval(timer); }

    tabs.forEach((t, n) => t.addEventListener("click", () => { stop(); show(n); start(); }));
    showcase.addEventListener("mouseenter", stop);
    showcase.addEventListener("mouseleave", () => { stop(); start(); });
    start();
}
