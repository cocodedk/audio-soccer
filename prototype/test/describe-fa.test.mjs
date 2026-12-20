import { test } from 'node:test';
import assert from 'node:assert/strict';
import { clockText, clockTo, guideText, whereText, sideText, thirdName, metresText, createWorld, SHOT_RANGE, PITCH_L, GOAL } from '../js/world.js';

test('Persian clock positions and metres use Persian digits', () => {
  assert.equal(clockText(0, 3, 'fa'), 'ساعت ۳، ۳ متر');
  assert.equal(clockText(5, 0, 'fa'), 'ساعت ۱۲، ۵ متر');
  assert.equal(clockText(-4, 0, 'fa'), 'ساعت ۶، ۴ متر');
  assert.equal(clockText(0, -7, 'fa'), 'ساعت ۹، ۷ متر');
  assert.equal(clockText(2.6, 1.5, 'fa'), 'ساعت ۱، ۳ متر');
  assert.equal(clockText(0.5, 0, 'fa'), 'جلوی پایتان');
  assert.equal(clockTo({ x: 10, y: 10 }, { x: 10, y: 12 }, 'fa'), 'ساعت ۳، ۲ متر');
  assert.equal(metresText(12.4, 'fa'), '۱۲ متر');
  assert.equal(metresText(12.4), '12 metres', 'English by default');
});

test('Persian thirds and sides', () => {
  assert.deepEqual([0, 1, 2].map((i) => thirdName(i, 'fa')), ['یک‌سوم دفاعی', 'یک‌سوم میانی', 'یک‌سوم حمله']);
  assert.equal(sideText(1, 'fa'), 'کنار دیواره چپ');
  assert.equal(sideText(29, 'fa'), 'کنار دیواره راست');
  assert.equal(sideText(10, 'fa'), 'وسط');
  assert.equal(thirdName(2), 'Attacking third');
});

test('Persian guide: far, straight ahead, slightly, and metres to move', () => {
  assert.equal(guideText({ x: 30, y: 15 }, undefined, 'fa'), 'دروازه، ۳۰ متر، برای شوت زدن خیلی دور است');
  assert.equal(guideText({ x: 51, y: 15 }, undefined, 'fa'), 'دروازه، ۹ متر، درست جلو');
  assert.equal(guideText({ x: 50, y: 10 }, undefined, 'fa'), 'دروازه، ۱۱ متر، کمی به راست');
  assert.equal(guideText({ x: 50, y: 20 }, undefined, 'fa'), 'دروازه، ۱۱ متر، کمی به چپ');
  assert.equal(guideText({ x: 54, y: 7 }, undefined, 'fa'), 'دروازه، ۱۰ متر، ۵ متر به راست بروید');
  assert.equal(guideText({ x: 54, y: 23.5 }, undefined, 'fa'), 'دروازه، ۱۰ متر، ۵ متر به چپ بروید');
  assert.match(guideText({ x: PITCH_L - SHOT_RANGE - 0.1, y: GOAL.y }, undefined, 'fa'), /خیلی دور است$/);
});

test('the Persian guide says what the English one does: same branch for every spot', () => {
  const branch = (text, words) => words.findIndex((w) => w.test(text));
  const en = [/too far/, /straight ahead/, /slightly/, /move/], fa = [/خیلی دور/, /درست جلو/, /کمی/, /بروید/];
  for (const x of [30, 40, 45, 50, 55]) {
    for (let y = 1; y <= 29; y += 0.5) {
      assert.equal(branch(guideText({ x, y }, undefined, 'fa'), fa), branch(guideText({ x, y }), en), `${x},${y}`);
    }
  }
});

test('Persian where: place, ball, goal and keeper in one go', () => {
  const w = createWorld({ player: { x: 38, y: 1 }, ball: { x: 38, y: 4 }, hasBall: false, keeper: true });
  assert.equal(
    whereText(w, 'fa'),
    'یک‌سوم میانی، کنار دیواره چپ. توپ ساعت ۳، ۳ متر. دروازه، ۲۶ متر، ۱۱ متر به راست بروید. دروازه‌بان ساعت ۱، ۲۶ متر.',
  );
  assert.match(whereText(w), /^Middle third, by the left board\. Ball 3 o'clock, 3 metres\. Goal, 26 metres, move 11 metres right\. Keeper 1 o'clock, 26 metres\.$/);
  const mine = createWorld({ player: { x: 54, y: 15 }, ball: { x: 54.5, y: 15 }, hasBall: true });
  assert.equal(whereText(mine, 'fa'), 'یک‌سوم حمله، وسط. توپ جلوی پایتان. دروازه، ۶ متر، درست جلو.');
});
