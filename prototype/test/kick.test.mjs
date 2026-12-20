import { test } from 'node:test';
import assert from 'node:assert/strict';
import { arrowsToDir, createWorld, step, kickDir, KICK_SPEED, KICK_ANGLE, PITCH_L } from '../js/world.js';
import { close, run, types } from './helpers.mjs';

const kickFrom = (x, y, keys = []) => {
  const w = createWorld({ player: { x: x - 0.5, y }, ball: { x, y }, hasBall: true });
  const ev = step(w, 1 / 120, { kick: true, dir: arrowsToDir(keys) });
  return { b: w.ball, ev };
};
// Where the kicked ball's line crosses the goal line.
const crossing = (b) => b.y + (b.vy / b.vx) * (PITCH_L - b.x);

test('Space kicks straight up the pitch everywhere, with no aim at the goal from the attacking third', () => {
  for (const x of [5, 15, 25, 45, 55]) {
    const { b, ev } = kickFrom(x, 4);
    assert.ok(types(ev).includes('kick'));
    close(b.vy, 0); close(b.vx, KICK_SPEED, 0.1); // one step of friction has already acted
  }
});

test('Left or Right held angles the kick 15 degrees toward that side; Up and Down are ignored', () => {
  const slope = (keys) => { const { b } = kickFrom(10, 10, keys); return b.vy / b.vx; };
  close(slope(['ArrowRight']), Math.tan(KICK_ANGLE), 1e-9);
  close(slope(['ArrowLeft']), -Math.tan(KICK_ANGLE), 1e-9);
  close(slope(['ArrowUp', 'ArrowRight']), slope(['ArrowRight']), 1e-9);
  close(slope(['ArrowDown', 'ArrowLeft']), slope(['ArrowLeft']), 1e-9);
  close(slope(['ArrowUp']), 0); close(slope(['ArrowDown']), 0);
  close(slope(['ArrowLeft', 'ArrowRight']), 0);
  const { b } = kickFrom(10, 10, ['ArrowRight']);
  close(Math.hypot(b.vx, b.vy), KICK_SPEED, 0.1);
});

test('a kick never goes backward, whatever is held and wherever the ball is', () => {
  const sets = [[], ['ArrowUp'], ['ArrowDown'], ['ArrowLeft'], ['ArrowRight'], ['ArrowDown', 'ArrowRight'], ['ArrowDown', 'ArrowLeft']];
  for (const keys of sets) {
    for (const [x, y] of [[2, 15], [20, 1], [40, 29], [58, 12], [59.5, 15]]) {
      const { b } = kickFrom(x, y, keys);
      assert.ok(b.vx > 0, `${keys} from ${x},${y}: vx ${b.vx}`);
    }
  }
});

test('aim help: a line that already crosses within the mouth +- 1 m is corrected to just inside the post', () => {
  const at = (y, x = 55) => crossing(kickFrom(x, y).b);
  close(at(15), 15, 1e-6);                          // already in the goal: untouched
  close(at(14.5), 14.5, 1e-6);
  close(at(12.25), 13.15, 1e-6);                    // wide of the post by 0.5 m: pulled in to 0.4 m inside it
  close(at(12.85), 13.15, 1e-6);                    // inside the post by 0.1 m
  close(at(11.85), 13.15, 1e-6);
  close(at(18.15), 16.85, 1e-6);
  close(at(17.05), 16.85, 1e-6);
  close(at(16.75), 16.75, 1e-6);
});

test('aim help leaves a line alone that is more than 1 m outside the mouth', () => {
  for (const y of [11.65, 9, 1, 18.35, 22, 29]) {
    const { b } = kickFrom(55, y);
    close(b.vy, 0); close(crossing(b), y, 1e-6);
  }
});

test('aim help acts on an angled line too, and an angled line far out is not corrected', () => {
  const near = kickFrom(52, 13, ['ArrowRight']).b;             // 13 + 8 tan 15 = 15.14: in the goal already
  close(crossing(near), 13 + 8 * Math.tan(KICK_ANGLE), 1e-6);
  const edge = kickFrom(52, 15.75, ['ArrowRight']).b;          // 15.75 + 2.14 = 17.89: pulled in to 16.85
  close(crossing(edge), 16.85, 1e-6);
  const far = kickFrom(40, 16, ['ArrowRight']).b;              // 16 + 5.4 = 21.4: no help, wide
  close(far.vy / far.vx, Math.tan(KICK_ANGLE), 1e-9);
});

test('kickDir is a unit vector pointing up the pitch', () => {
  for (const [y, side] of [[15, 0], [9, 1], [12.25, -1], [18.15, 1]]) {
    const d = kickDir({ x: 53, y }, { x: 0, y: side });
    close(Math.hypot(d.x, d.y), 1, 1e-9);
    assert.ok(d.x > 0);
  }
});

test('a straight shot from outside the mouth hits the end wall and is called wide', () => {
  const w = createWorld({ player: { x: 49.5, y: 9 }, ball: { x: 50, y: 9 }, hasBall: true });
  step(w, 1 / 120, { kick: true });
  const ev = run(w, 2);
  assert.ok(!types(ev).includes('goal'));
  assert.equal(ev.find((e) => e.type === 'endwall').wide, 'left');
});

test('a straight shot from centre, 14 m out, is a goal; you cannot kick a ball you do not have', () => {
  const w = createWorld({ player: { x: 45.5, y: 15 }, ball: { x: 46, y: 15 }, hasBall: true });
  step(w, 1 / 120, { kick: true });
  assert.ok(types(run(w, 5)).includes('goal'));
  const none = createWorld({ player: { x: 10, y: 10 }, ball: { x: 30, y: 10 } });
  assert.deepEqual(types(step(none, 1 / 120, { kick: true })), ['nokick']);
});
