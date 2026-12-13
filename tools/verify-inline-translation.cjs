const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const vm = require("node:vm");

const source = fs.readFileSync(path.join(__dirname, "../app/src/main/assets/lw-page.js"), "utf8");

function text(data, { title = false, visible = true, top = 0, ignored = false } = {}) {
  return {
    data, isConnected: true,
    parentElement: {
      closest(selector) {
        if (selector.includes("PostsTitle-root")) return title ? this : null;
        return ignored ? this : null;
      },
      getBoundingClientRect() {
        return { width: visible ? 100 : 0, height: visible ? 30 : 0, top, bottom: top + 30 };
      }
    }
  };
}

const header = text("Site navigation");
const firstTitle = text("First useful post", { title: true });
const adjacentTitle = text("Second useful post", { title: true });
const duplicateTitle = text("First useful post", { title: true });
const offscreenTitle = text("A later post still translates", { title: true, top: 950 });
const privateField = text("Do not send private fields", { ignored: true });
const foldedReply = text("Read this after expansion", { visible: false });
const nodes = [header, firstTitle, adjacentTitle, duplicateTitle, offscreenTitle, privateField, foldedReply];
const doc = {
  documentElement: {}, body: {}, elementFromPoint() {},
  createTreeWalker(_, __, filter) {
    let index = 0;
    return { nextNode() {
      while (index < nodes.length) {
        const node = nodes[index++];
        if (filter.acceptNode(node) === 1) return node;
      }
      return null;
    } };
  }
};
let notifyMutation;
const page = vm.runInNewContext(source, {
  document: doc,
  window: { addEventListener() {}, removeEventListener() {}, scrollBy() {} },
  getComputedStyle: () => ({ display: "block", visibility: "visible" }),
  innerWidth: 1000, innerHeight: 760,
  MutationObserver: class {
    constructor(onMutation) { notifyMutation = onMutation; }
    observe() {}
    disconnect() {}
  },
  NodeFilter: { SHOW_TEXT: 4, FILTER_ACCEPT: 1, FILTER_REJECT: 2 }
});

const first = page.take(1, 101, "chinese");
assert.deepEqual(Array.from(first, item => item.text), ["First useful post", "Second useful post"]);
const next = page.take(1, 102, "chinese");
assert.deepEqual(Array.from(next, item => item.text), ["Site navigation", "A later post still translates"]);
assert.ok(page.apply(1, 102, Object.fromEntries(Array.from(next, item => [item.id, "译文 " + item.text]))));
assert.match(header.data, /^译文 /);
assert.equal(firstTitle.data, "First useful post", "A later result cannot affect the first request");
assert.ok(page.preview(1, 101, first[0].id, "第一条预览"));
assert.equal(firstTitle.data, "第一条预览");
assert.equal(duplicateTitle.data, firstTitle.data);
assert.equal(adjacentTitle.data, "Second useful post");
page.present("compare");
assert.equal(firstTitle.data, "First useful post ／ 第一条预览");
page.present("chinese");
assert.ok(page.apply(1, 101, Object.fromEntries(Array.from(first, item => [item.id, "译文 " + item.text]))));
assert.equal(duplicateTitle.data, firstTitle.data);

foldedReply.parentElement.getBoundingClientRect = () => ({ width: 100, height: 30, top: 440, bottom: 470 });
notifyMutation();
const revealed = page.take(1, 103, "chinese");
assert.deepEqual(Array.from(revealed, item => item.text), ["Read this after expansion"]);
assert.ok(page.preview(1, 103, revealed[0].id, "草稿"));
assert.ok(page.preview(1, 103, revealed[0].id, "较长的草稿"));
assert.equal(foldedReply.data, "较长的草稿");
const retry = page.take(2, 104, "chinese");
assert.equal(page.preview(1, 103, revealed[0].id, "过期草稿"), false);
assert.equal(page.apply(1, 103, { [revealed[0].id]: "过期结果" }), false);
assert.equal(foldedReply.data, "Read this after expansion");
assert.ok(page.preview(2, 104, retry[0].id, "未完成"));
assert.equal(page.apply(2, 104, {}), false);
assert.equal(foldedReply.data, "Read this after expansion");
const recovered = page.take(2, 105, "chinese");
assert.equal(recovered.length, 1);
assert.ok(page.apply(2, 105, { [recovered[0].id]: "展开后的回复" }));
assert.equal(foldedReply.data, "展开后的回复");
assert.equal(privateField.data, "Do not send private fields");

// Leaving the original site's translation restores every node. Re-entering the same page reuses
// only validated post titles, and a changed source must be translated again.
page.restore(true);
assert.equal(firstTitle.data, "First useful post");
assert.equal(header.data, "Site navigation");
adjacentTitle.data = "An updated headline";
const reopened = page.take(3, 106, "compare");
assert.equal(firstTitle.data, "First useful post ／ 译文 First useful post");
assert.equal(duplicateTitle.data, firstTitle.data);
assert.deepEqual(Array.from(reopened, item => item.text), ["An updated headline", "Site navigation"]);
assert.ok(page.preview(3, 106, reopened[0].id, "暂存预览"));
page.restore(true);
assert.equal(page.apply(3, 106, { [reopened[0].id]: "过期", [reopened[1].id]: "过期" }), false);
const interrupted = page.take(4, 107, "chinese");
assert.equal(firstTitle.data, "译文 First useful post");
assert.equal(interrupted[0].text, "An updated headline");
assert.equal(adjacentTitle.data, "An updated headline");
page.restore(true);
const differentProfile = page.take(5, 108, "chinese", 72);
assert.deepEqual(Array.from(differentProfile, item => item.text), ["First useful post", "An updated headline"]);
assert.equal(firstTitle.data, "First useful post");
assert.ok(page.apply(5, 108, Object.fromEntries(Array.from(differentProfile, item => [item.id, "校验通过"]))));
page.restore(true);
const sameProfile = page.take(6, 109, "chinese", 72);
assert.equal(firstTitle.data, "校验通过");
assert.ok(!sameProfile.some(item => item.text === "First useful post"));
const changedAccount = page.take(7, 110, "chinese", 73);
assert.equal(changedAccount[0].text, "First useful post");
assert.equal(firstTitle.data, "First useful post");
assert.equal(privateField.data, "Do not send private fields");
page.restore();
assert.equal(foldedReply.data, "Read this after expansion");
assert.equal(header.data, "Site navigation");
console.log("PASS: title priority, parallel deduplication, draft rollback, same-page title reuse and profile isolation.");
