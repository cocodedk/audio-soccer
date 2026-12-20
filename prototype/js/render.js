// Top-down canvas picture of the pitch for low-vision players and a sighted friend. It shows only
// what the sound already says: the pitch, the player, the ball and the keeper. labels() gives the words
// drawn on it ({ left, right, attack, you, keeper }) in the current language. size() gives the canvas's
// size in CSS pixels: the phone test, which turns its canvas with CSS, passes the size before turning.
import { PITCH_L, PITCH_W, GOAL, GOAL_WIDTH, POST_LEFT, THIRD } from './constants.js';

const TURF = '#1E5A47', TURF2 = '#22654F', CHALK = '#F1F5EF', BOARD = '#A9C2CF', AMBER = '#F5B436';
const HOME = '#F4F7F2', NAVY = '#16233A';
const FRAME = { x0: -3.5, x1: PITCH_L + 3.5, y0: -3, y1: PITCH_W + 3 };
const STRIPES = 10; // mown bands along the pitch
const MIN_LABEL = 14; // CSS px: no label on the picture is drawn smaller

export function createRenderer(cv, labels, size = () => cv.getBoundingClientRect()) {
  const c = cv.getContext('2d');
  let s = 0, dpr = 1, last = null; // s: canvas pixels per metre (device pixels, so labels scale by dpr)
  const X = (x) => (x - FRAME.x0) * s;
  const Y = (y) => (y - FRAME.y0) * s;
  const font = (w, size) => `${w} ${Math.max(MIN_LABEL * dpr, size * s)}px "Atkinson Hyperlegible", "Segoe UI", Tahoma, system-ui, sans-serif`;
  const circle = (x, y, r) => { c.beginPath(); c.arc(X(x), Y(y), r * s, 0, Math.PI * 2); };

  function fit() {
    const r = size();
    if (!r.width) return;
    dpr = window.devicePixelRatio || 1;
    cv.width = Math.round(r.width * dpr);
    cv.height = Math.round(r.height * dpr);
    s = cv.width / (FRAME.x1 - FRAME.x0);
    draw(last);
  }

  function pitch() {
    c.direction = 'ltr'; // not the page's (resizing resets it): a Persian label is one right-to-left run either way
    c.fillStyle = TURF; c.fillRect(0, 0, cv.width, cv.height);
    c.fillStyle = TURF2;
    const band = PITCH_L / STRIPES;
    for (let i = 1; i < STRIPES; i += 2) c.fillRect(X(i * band), Y(0), band * s, PITCH_W * s);
    c.strokeStyle = CHALK; c.lineWidth = Math.max(1.5, 0.12 * s);
    c.strokeRect(X(0), Y(0), PITCH_L * s, PITCH_W * s);
    c.beginPath(); c.moveTo(X(PITCH_L / 2), Y(0)); c.lineTo(X(PITCH_L / 2), Y(PITCH_W)); c.stroke();
    circle(PITCH_L / 2, PITCH_W / 2, 3); c.stroke();
    c.beginPath(); c.arc(X(GOAL.x), Y(GOAL.y), 5 * s, Math.PI / 2, Math.PI * 1.5); c.stroke();
    c.setLineDash([0.4 * s, 0.4 * s]);
    [THIRD, 2 * THIRD].forEach((x) => { c.beginPath(); c.moveTo(X(x), Y(0)); c.lineTo(X(x), Y(PITCH_W)); c.stroke(); });
    c.setLineDash([]);
    c.strokeRect(X(PITCH_L), Y(POST_LEFT), 1.2 * s, GOAL_WIDTH * s);
    c.fillStyle = BOARD;
    c.fillRect(X(0), Y(-0.55), PITCH_L * s, 0.55 * s);
    c.fillRect(X(0), Y(PITCH_W), PITCH_L * s, 0.55 * s);
    c.fillStyle = CHALK; c.font = font(700, 0.95); c.textBaseline = 'middle';
    const { left, right, attack } = labels();
    c.textAlign = 'left';
    c.fillText(left, X(0.2), Y(-1.75));
    c.fillText(right, X(0.2), Y(PITCH_W + 1.75));
    // On a narrow picture the attack label gives way to its arrow (its last word), so it never runs into the left label.
    const row = c.measureText(left).width + c.measureText(attack).width + 12 * dpr;
    const words = attack.split(' ');
    c.textAlign = 'right';
    c.fillText(row <= X(PITCH_L - 0.2) - X(0.2) ? attack : words[words.length - 1], X(PITCH_L - 0.2), Y(-1.75));
  }

  // A label in the current font and alignment, with a dark halo, so the chalk lines and stripes behind it never
  // lower its contrast. The halo's round joins and widths are undone afterwards (save/restore keeps the font).
  function tag(text, x, y, fill) {
    if (!text) return;
    c.save();
    c.lineJoin = 'round'; c.lineWidth = 4 * dpr; c.strokeStyle = NAVY; c.strokeText(text, x, y);
    c.fillStyle = fill; c.fillText(text, x, y);
    c.restore();
  }

  function person(x, y, fill, stroke, label) {
    circle(x, y, 0.75); c.fillStyle = fill; c.fill();
    c.lineWidth = Math.max(1.5, 0.14 * s); c.strokeStyle = stroke; c.stroke();
    c.font = font(700, 0.6); c.textAlign = 'center';
    tag(label, X(x), Y(y) + 0.03 * s, stroke);
  }

  function draw(w) {
    last = w;
    if (!s || cv.hidden) return;
    pitch();
    if (!w) return;
    if (w.keeper) person(w.keeper.x, w.keeper.y, NAVY, HOME, labels().keeper);
    const p = w.player;
    person(p.x, p.y, HOME, NAVY, null);
    circle(p.x, p.y, 1.25); c.strokeStyle = AMBER; c.lineWidth = Math.max(2, 0.24 * s); c.stroke();
    // "You" sits above the player, or below when that would run into the pitch's top edge (and its board label).
    const gap = Math.max(2 * s, 1.25 * s + 0.7 * MIN_LABEL * dpr);
    const above = Y(p.y) - gap - 0.5 * MIN_LABEL * dpr >= Y(0);
    c.font = font(700, 0.9); c.textAlign = 'center';
    tag(labels().you, X(p.x), Y(p.y) + (above ? -gap : gap), CHALK);
    circle(w.ball.x, w.ball.y, 0.42); c.fillStyle = AMBER; c.fill();
    c.lineWidth = Math.max(1, 0.1 * s); c.strokeStyle = '#3A2600'; c.stroke();
  }

  new ResizeObserver(fit).observe(cv);
  if (document.fonts && document.fonts.ready) document.fonts.ready.then(() => draw(last));
  return { draw, fit };
}
