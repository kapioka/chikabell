/* No data leaves this document except ordinary background tile requests. */
"use strict";

function groupPlaces(places) {
    const groups = new Map();
    for (const place of places) {
        if (!place || !Number.isFinite(place.lat) || !Number.isFinite(place.lng) ||
            place.lat < -90 || place.lat > 90 || place.lng < -180 || place.lng > 180 ||
            typeof place.name !== "string") continue;
        const lng = place.lng === 180 ? -180 : place.lng;
        const key = place.lat + "," + lng;
        if (!groups.has(key)) groups.set(key, {lat: place.lat, lng, names: []});
        groups.get(key).names.push(place.name);
    }
    return [...groups.values()];
}

function positionsNearEachOther(groups) {
    if (groups.length < 2) return groups;
    const sorted = [...new Set(groups.map(point => point.lng))].sort((a, b) => a - b);
    let biggestGap = -1;
    let start = sorted[0];
    for (let index = 0; index < sorted.length; index++) {
        const next = sorted[(index + 1) % sorted.length];
        const gap = next + (index === sorted.length - 1 ? 360 : 0) - sorted[index];
        if (gap > biggestGap) { biggestGap = gap; start = next; }
    }
    return groups.map(point => ({...point, lng: point.lng < start ? point.lng + 360 : point.lng}));
}

function namePopup(names) {
    if (names.length === 1) {
        const label = document.createElement("p");
        label.className = "place-label";
        label.textContent = names[0];
        return label;
    }
    const list = document.createElement("ul");
    list.className = "place-list";
    for (const name of names) {
        const item = document.createElement("li");
        item.textContent = name;
        list.append(item);
    }
    return list;
}

// Keep the previous GSI overview below zoom 9. Use the lighter GSI tiles for street detail.
function backgroundTileUrl({z, x, y}) {
    const tileset = z >= 9 ? "pale" : "std";
    return `https://cyberjapandata.gsi.go.jp/xyz/${tileset}/${z}/${x}/${y}.png`;
}

function configureMap() {
    const map = L.map("map", {
        attributionControl: false, minZoom: 1, maxZoom: 18, zoomSnap: 1,
        maxBounds: [[-85.051129, -360], [85.051129, 540]],
    });
    const fitButton = document.getElementById("fit");
    const tileStatus = document.getElementById("tile-status");
    const tiles = L.tileLayer("", {
        minNativeZoom: 2, maxNativeZoom: 18, noWrap: false, updateWhenIdle: true,
        keepBuffer: 1, crossOrigin: false, referrerPolicy: "no-referrer",
    });
    tiles.getTileUrl = backgroundTileUrl;
    const layer = L.featureGroup().addTo(map);
    let positions = [];
    let backgroundEnabled = false;
    let loaded = 0;
    let failed = 0;
    tiles.on("loading", () => { loaded = 0; failed = 0; });
    tiles.on("tileload", () => { loaded++; });
    tiles.on("tileerror", () => { failed++; });
    tiles.on("load", () => {
        tileStatus.hidden = !(failed > 0 && loaded === 0);
    });

    function fit() {
        if (!positions.length) return;
        if (positions.length === 1) {
            const point = positions[0];
            // GSI supplies a worldwide overview through zoom 8, and street detail in Japan.
            const inJapanArea = point.lat >= 20 && point.lat <= 46 && point.lng >= 122 && point.lng <= 154;
            map.setView([point.lat, point.lng], inJapanArea ? 14 : 8);
        } else {
            const withinJapan = positions.every(point => point.lat >= 20 && point.lat <= 46 &&
                point.lng >= 122 && point.lng <= 154);
            map.fitBounds(layer.getBounds(), {padding: [38, 60], maxZoom: withinJapan ? 15 : 8});
        }
    }

    const pinIcon = count => L.divIcon({
        className: "place-pin", iconSize: [30, 30], iconAnchor: [15, 28],
        popupAnchor: [0, -28], html: count > 1 ? String(count) : "●",
    });

    fitButton.addEventListener("click", () => {
        map.invalidateSize({pan: false});
        fit();
        if (!tileStatus.hidden) tiles.redraw();
    });
    function showSavedPlaces(encoded) {
        const bytes = Uint8Array.from(atob(encoded), char => char.charCodeAt(0));
        const decoded = JSON.parse(new TextDecoder().decode(bytes));
        positions = positionsNearEachOther(groupPlaces(Array.isArray(decoded) ? decoded : []));
        layer.clearLayers();
        for (const point of positions) {
            const marker = L.marker([Math.max(-85.051129, Math.min(85.051129, point.lat)), point.lng], {
                title: point.names.join("、"), alt: point.names.join("、"), icon: pinIcon(point.names.length),
            });
            marker.bindPopup(namePopup(point.names));
            marker.addTo(layer);
        }
        fitButton.disabled = !positions.length;
        fit();
        if (positions.length && !backgroundEnabled) {
            backgroundEnabled = true;
            // Rendering the saved pins must not wait for the first network tile.
            const startTiles = () => setTimeout(() => tiles.addTo(map), 0);
            if (document.readyState === "complete") startTiles();
            else window.addEventListener("load", startTiles, {once: true});
        }
    }

    const mapElement = document.getElementById("map");
    let usableSize = mapElement.clientWidth > 0 && mapElement.clientHeight > 0;
    function updateViewport() {
        const nextUsable = mapElement.clientWidth > 0 && mapElement.clientHeight > 0;
        if (nextUsable) {
            map.invalidateSize({pan: false});
            if (!usableSize || document.documentElement.dataset.mapReady !== "true") fit();
        }
        usableSize = nextUsable;
    }
    window.addEventListener("resize", updateViewport);
    if (typeof ResizeObserver !== "undefined") {
        const observed = new ResizeObserver(updateViewport);
        observed.observe(mapElement);
    }
    return showSavedPlaces;
}

// Pure helpers are exercised without downloading tiles.
if (typeof module !== "undefined" && module.exports) module.exports = {groupPlaces, positionsNearEachOther, namePopup, backgroundTileUrl};
if (typeof window !== "undefined") {
    const payload = document.querySelector('meta[name="chikabell-map-payload"]')?.content;
    if (payload && payload !== "CHIKABELL_MAP_PAYLOAD") {
        configureMap()(payload);
        const mapElement = document.getElementById("map");
        const markReady = () => {
            const mapRect = mapElement.getBoundingClientRect();
            const markers = mapElement.querySelectorAll(".leaflet-marker-icon");
            const attribution = document.querySelector("footer").getBoundingClientRect();
            const validViewport = mapRect.width > 0 && mapRect.height > 0 &&
                Math.abs(mapRect.bottom - window.innerHeight) <= 2 &&
                attribution.height > 0 && attribution.bottom <= window.innerHeight + 2 &&
                attribution.top >= 0;
            const hasVisiblePin = Array.from(markers).some(marker => {
                const rect = marker.getBoundingClientRect();
                return rect.width > 0 && rect.height > 0 &&
                    rect.right > mapRect.left && rect.left < mapRect.right &&
                    rect.bottom > mapRect.top && rect.top < mapRect.bottom;
            });
            if (validViewport && hasVisiblePin) {
                document.documentElement.dataset.mapReady = "true";
            } else {
                requestAnimationFrame(markReady);
            }
        };
        requestAnimationFrame(markReady);
    }
}
