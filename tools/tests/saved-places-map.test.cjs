const assert = require("node:assert/strict");
const { test } = require("node:test");
const fs = require("node:fs");
const base = "../../app/src/main/assets/places-map/";
const { groupPlaces, positionsNearEachOther, namePopup, backgroundTileUrl } = require(base + "places.js");

test("all distinct points and names at shared coordinates are retained", () => {
    const result = groupPlaces([
        {name:"北店", lat:34.71, lng:135.51},
        {name:"同じ建物の店", lat:34.71, lng:135.51},
        {name:"南店", lat:34.64, lng:135.54},
        {name:"不正", lat:91, lng:0},
    ]);
    assert.deepEqual(result.map(group => group.names), [["北店","同じ建物の店"], ["南店"]]);
    assert.equal(groupPlaces([]).length, 0);
});

test("one location and eastern hemisphere do not wrap unnecessarily", () => {
    assert.equal(positionsNearEachOther(groupPlaces([{name:"1", lat:36, lng:135}]))[0].lng, 135);
    const result = positionsNearEachOther(groupPlaces([
        {name:"1", lat:36, lng:135}, {name:"2", lat:36, lng:140},
    ]));
    assert.deepEqual(result.map(point => point.lng), [135, 140]);
});

test("points over the date line can be shown together without zooming round the planet", () => {
    const result = positionsNearEachOther(groupPlaces([
        {name:"東", lat:35, lng:179}, {name:"西", lat:36, lng:-178},
    ]));
    assert.equal(Math.abs(result[0].lng - result[1].lng), 3);
    assert.equal(groupPlaces([{name:"東", lat:0, lng:180}, {name:"西", lat:0, lng:-180}]).length, 1);
});

test("place names are shown literally in pin popups", () => {
    const original = global.document;
    global.document = {createElement(tag) {
        return {tag, children: [], append(item) { this.children.push(item); },
            set innerHTML(_) { assert.fail("Place names must never be HTML"); }};
    }};
    try {
        const name = '架空店 <b>店名の一部</b>';
        assert.equal(namePopup([name]).textContent, name);
        assert.deepEqual(namePopup([name, "2号店"]).children.map(item => item.textContent), [name, "2号店"]);
    } finally { global.document = original; }
});

test("local document allows raster tile images but no network scripts or requests", () => {
    const document = fs.readFileSync(require.resolve(base + "index.html"), "utf8");
    assert.match(document, /default-src 'none'; script-src 'self'/);
    assert.match(document, /img-src 'self' data: https:\/\/cyberjapandata\.gsi\.go\.jp/);
    assert.match(document, /name="referrer" content="no-referrer"/);
    assert.match(document, /href="https:\/\/maps\.gsi\.go\.jp\/development\/ichiran\.html">出典：国土地理院/);
    assert.doesNotMatch(document, /<script[^>]+src="https:/);
});

test("saved pins bootstrap locally before background tiles are requested", () => {
    const html = fs.readFileSync(require.resolve(base + "index.html"), "utf8");
    const js = fs.readFileSync(require.resolve(base + "places.js"), "utf8");
    assert.match(html, /name="chikabell-map-payload" content="CHIKABELL_MAP_PAYLOAD"/);
    assert.equal(html.match(/CHIKABELL_MAP_PAYLOAD/g).length, 1);
    assert.match(js, /configureMap\(\)\(payload\)/);
    assert.match(js, /dataset\.mapReady = "true"/);
    assert.match(js, /addEventListener\("load", startTiles, \{once: true\}\)/);
});

test("street detail uses pale GSI tiles and the wide overview keeps standard", () => {
    assert.equal(backgroundTileUrl({z:14, x:14359, y:6507}),
        "https://cyberjapandata.gsi.go.jp/xyz/pale/14/14359/6507.png");
    assert.equal(backgroundTileUrl({z:8, x:224, y:101}),
        "https://cyberjapandata.gsi.go.jp/xyz/std/8/224/101.png");
});
