import { test } from 'node:test';
import assert from 'node:assert/strict';
import {
  createWorld, step, arrowsToDir, KEEPER_SPEED, KEEPER_REACH, KEEPER_MIN_Y, KEEPER_MAX_Y, KEEPER_X, GOAL,
} from '../js/world.js';
import { setupRound } from '../js/levels.js';
import { run, types, seeded } from './helpers.mjs';

const DT = 1 / 120;

// One level 3 round played by a scripted player: run straight to (sx, sy) with the ball, optionally
// settle for a second, kick holding `keys`, then watch 3 s. Returns 'goal', 'save', 'post' or 'wide'.
function play(rand, sx, sy, keys = [], settle = false) {
  const w = createWorld(setupRound(3, rand));
  for (let i = 0; i < 4000; i++) {
    const dx = sx - w.player.x, dy = sy - w.player.y, d = Math.hypot(dx, dy);
    if (d < 0.08) break;
    step(w, DT, { dir: { x: dx / d, y: dy / d } });
  }
  if (settle) run(w, 1);
  step(w, DT, { kick: true, dir: arrowsToDir(keys) });
  const t = types(run(w, 3));
  return t.includes('goal') ? 'goal' : t.includes('save') ? 'save' : t.includes('post') ? 'post' : 'wide';
}

// The outcome of n rounds with a random start (setupRound) and a shooting spot picked by spot(rand).
function outcomes(n, seed, spot, keys, settle) {
  const rand = seeded(seed), seen = new Set();
  for (let i = 0; i < n; i++) { const [x, y] = spot(rand); seen.add(play(rand, x, y, keys(y), settle)); }
  return [...seen];
}
const between = (rand, a, b) => a + rand() * (b - a);

test('keeper tuning: slow, short reach, no random error', () => {
  assert.ok(KEEPER_SPEED >= 1.2 && KEEPER_SPEED <= 1.4);
  assert.ok(KEEPER_REACH >= 0.6 && KEEPER_REACH <= 0.7);
  const s = setupRound(3, seeded(1));
  assert.equal(s.keeper, true);
  assert.equal(s.keeperBias, undefined);
  assert.equal(createWorld(s).keeper.bias, undefined);
});

test('head-on: a straight centred shot from 8 to 12 m is always saved', () => {
  for (const settle of [false, true]) {
    assert.deepEqual(outcomes(200, 11, (r) => [between(r, 48, 52), GOAL.y], () => [], settle), ['save'], `settled ${settle}`);
  }
});

test('stand slightly off to one side and hold that arrow: always a goal from 10 m', () => {
  // y 13.5 to 14.5, 10 m out, Right: the 15 degree line crosses at 16.2 to 17.2 and aim help pulls it inside the post
  for (const settle of [false, true]) {
    assert.deepEqual(outcomes(200, 12, (r) => [50, between(r, 13.5, 14.5)], () => ['ArrowRight'], settle), ['goal']);
    assert.deepEqual(outcomes(200, 13, (r) => [50, between(r, 15.5, 16.5)], () => ['ArrowLeft'], settle), ['goal']);
  }
});

// A player settled at (x, y) with the ball on y, the keeper already on it; kick holding `keys`.
function settled(x, y, keys) {
  const w = createWorld({ player: { x: x - 0.5, y }, ball: { x, y }, hasBall: true, keeper: true });
  run(w, 3);
  step(w, DT, { kick: true, dir: arrowsToDir(keys) });
  const t = types(run(w, 3));
  return t.includes('goal') ? 'goal' : t.includes('save') ? 'save' : 'wide';
}

test('from the centre, Left scores from 11 to 12 m but goes wide from 12.5 m out to 15 m', () => {
  for (const x of [49, 48.5, 48]) assert.equal(settled(x, GOAL.y, ['ArrowLeft']), 'goal', `x ${x}`);
  for (const x of [47.5, 47, 46, 45]) assert.equal(settled(x, GOAL.y, ['ArrowLeft']), 'wide', `x ${x}`);
  for (const x of [49, 48]) assert.equal(settled(x, GOAL.y, ['ArrowRight']), 'goal', `x ${x}`);
  for (const x of [47, 45]) assert.equal(settled(x, GOAL.y, ['ArrowRight']), 'wide', `x ${x}`);
});

test('the keeper follows the ball at KEEPER_SPEED and stays inside the band', () => {
  const w = createWorld({ player: { x: 50, y: 2 }, ball: { x: 50.4, y: 2 }, keeper: true });
  assert.equal(w.keeper.x, KEEPER_X);
  run(w, 1);
  assert.ok(Math.abs(w.keeper.y - (GOAL.y - KEEPER_SPEED)) < 0.05, `after 1 s ${w.keeper.y}`);
  run(w, 4);
  assert.equal(w.keeper.y, KEEPER_MIN_Y);
  w.ball.y = GOAL.y; w.ball.vx = 0; w.ball.vy = 0;
  run(w, 4);
  assert.ok(Math.abs(w.keeper.y - GOAL.y) < 0.01, 'settles on the ball');
  w.ball.y = 29; w.ball.vx = 0; w.ball.vy = 0;
  run(w, 10);
  assert.equal(w.keeper.y, KEEPER_MAX_Y);
});

test('the keeper stops the moment a shot is kicked, shouts voy, and follows again after the save', () => {
  const w = createWorld({ player: { x: 49.5, y: 15 }, ball: { x: 50, y: 15 }, hasBall: true, keeper: true });
  w.keeper.y = 14; // not yet on the ball: he is still walking to it
  step(w, DT, { kick: true });
  const y0 = w.keeper.y;
  assert.equal(w.keeper.moving, false);
  const ev = run(w, 0.4);
  assert.equal(w.keeper.y, y0, 'he does not move while the shot is on its way');
  assert.ok(types(ev).includes('voy'));
  const rest = run(w, 2);
  assert.ok(types(rest).includes('goal'), 'a straight shot 1 m from where he stopped is a goal');
  // a save clears the shot flag, and he tracks the ball again
  const s = createWorld({ player: { x: 49.5, y: 15 }, ball: { x: 50, y: 15 }, hasBall: true, keeper: true });
  step(s, DT, { kick: true });
  assert.ok(types(run(s, 2)).includes('save'));
  assert.equal(s.ball.shot, false);
  s.ball.vx = 0; s.ball.vy = 0; s.ball.y = 13;
  run(s, 1);
  assert.ok(s.keeper.y < GOAL.y - 1, `keeper follows again: ${s.keeper.y}`);
});

test('a save pushes the ball well out, so dribbling into the keeper does not save again and again', () => {
  const w = createWorld({ player: { x: 56, y: 15 }, ball: { x: 56.5, y: 15 }, hasBall: true, keeper: true });
  const ev = run(w, 4, { dir: arrowsToDir(['ArrowUp']) });
  const saves = ev.filter((e) => e.type === 'save');
  assert.ok(saves.length >= 1 && saves.length <= 3, `saves ${saves.length}`);
});
