// TaxiFlow – live dashboards, interactive city route map, analytics charts & ride tracking.
(function () {
    "use strict";

    const contextPath = "";
    let cachedLocations = null;

    function esc(val) {
        return String(val == null ? "" : val)
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#39;");
    }

    function csrfInputHtml() {
        const token = document.querySelector('meta[name="_csrf"]')?.content;
        const param = document.querySelector('meta[name="_csrf_param"]')?.content;
        if (!token || !param) return "";
        return '<input type="hidden" name="' + esc(param) + '" value="' + esc(token) + '">';
    }

    function fmtRupees(val) {
        const num = Math.round(Number(val) || 0);
        return "₹" + num.toLocaleString("en-IN");
    }

    function updateLiveTimestamp() {
        const now = new Date().toLocaleTimeString([], { hour: "2-digit", minute: "2-digit", second: "2-digit" });
        document.querySelectorAll("[data-live-time]").forEach(el => {
            el.textContent = now;
        });
    }

    // ---------------------------------------------------------- City Geo Map
    function loadLocations() {
        if (cachedLocations) return Promise.resolve(cachedLocations);
        return fetch(contextPath + "/api/locations", { headers: { Accept: "application/json" } })
            .then(r => r.json())
            .then(list => {
                cachedLocations = Array.isArray(list) ? list : [];
                return cachedLocations;
            });
    }

    function createMapController(container) {
        let currentPickup = container.closest("[data-map-pickup]")?.getAttribute("data-map-pickup") || "";
        let currentDrop = container.closest("[data-map-drop]")?.getAttribute("data-map-drop") || "";
        const mode = container.getAttribute("data-mode") || "book";

        // Also check page-level active ride card attributes
        const activeCard = document.querySelector("[data-map-pickup]");
        if (activeCard) {
            currentPickup = activeCard.getAttribute("data-map-pickup") || currentPickup;
            currentDrop = activeCard.getAttribute("data-map-drop") || currentDrop;
        }

        function render(locs) {
            if (!locs.length) return;
            let minLat = Infinity, maxLat = -Infinity, minLon = Infinity, maxLon = -Infinity;
            locs.forEach(l => {
                minLat = Math.min(minLat, l.latitude);
                maxLat = Math.max(maxLat, l.latitude);
                minLon = Math.min(minLon, l.longitude);
                maxLon = Math.max(maxLon, l.longitude);
            });

            const W = 440, H = 270, PAD_X = 48, PAD_Y = 26;
            const latSpan = Math.max(0.01, maxLat - minLat);
            const lonSpan = Math.max(0.01, maxLon - minLon);

            const project = l => ({
                x: PAD_X + ((l.longitude - minLon) / lonSpan) * (W - PAD_X * 2),
                y: H - PAD_Y - ((l.latitude - minLat) / latSpan) * (H - PAD_Y * 2)
            });

            const pickupLoc = locs.find(l => l.name === currentPickup);
            const dropLoc = locs.find(l => l.name === currentDrop);

            // Subtle Bay of Bengal coastline polygon on the east side
            const coast = '<path d="M355,0 C340,70 305,130 275,185 C255,220 225,250 190,270 L440,270 L440,0 Z" fill="rgba(59,130,246,0.10)"/>';
            const grid = [60, 120, 180, 240].map(y =>
                '<line x1="0" y1="' + y + '" x2="' + W + '" y2="' + y + '" stroke="rgba(148,163,184,0.18)" stroke-width="1"/>'
            ).join("") + [90, 180, 270, 360].map(x =>
                '<line x1="' + x + '" y1="0" x2="' + x + '" y2="' + H + '" stroke="rgba(148,163,184,0.18)" stroke-width="1"/>'
            ).join("");

            let routeSvg = "";
            if (pickupLoc && dropLoc) {
                const p1 = project(pickupLoc);
                const p2 = project(dropLoc);
                const mx = (p1.x + p2.x) / 2;
                const my = (p1.y + p2.y) / 2 - 18;
                routeSvg =
                    '<path class="map-route-line" d="M' + p1.x.toFixed(1) + ',' + p1.y.toFixed(1) +
                    ' Q' + mx.toFixed(1) + ',' + my.toFixed(1) + ' ' + p2.x.toFixed(1) + ',' + p2.y.toFixed(1) + '"/>' +
                    '<circle cx="' + p1.x.toFixed(1) + '" cy="' + p1.y.toFixed(1) + '" r="11" fill="rgba(22,163,74,0.18)"/>' +
                    '<circle cx="' + p2.x.toFixed(1) + '" cy="' + p2.y.toFixed(1) + '" r="11" fill="rgba(220,38,38,0.18)"/>';
            }

            const hubsSvg = locs.map(l => {
                const pt = project(l);
                const isPickup = l.name === currentPickup;
                const isDrop = l.name === currentDrop;
                const fill = isPickup ? "#16a34a" : (isDrop ? "#dc2626" : "#1e293b");
                const r = (isPickup || isDrop) ? 6 : 4;
                const shortName = l.name.replace("Visakhapatnam ", "").replace("ANITS, ", "");
                const showLabel = isPickup || isDrop || ["RK Beach", "Rushikonda Beach", "Airport", "Railway Station", "Gajuwaka", "Madhurawada", "Simhachalam Temple", "MVP Colony", "Bheemunipatnam", "Vizag Steel Plant"].includes(shortName);
                const anchor = pt.x > W - 95 ? "end" : "start";
                const dx = anchor === "end" ? -8 : 8;
                return '<g class="map-hub" data-hub-name="' + esc(l.name) + '">' +
                    '<circle cx="' + pt.x.toFixed(1) + '" cy="' + pt.y.toFixed(1) + '" r="' + r + '" fill="' + fill + '" stroke="#fff" stroke-width="1.5">' +
                    '<title>' + esc(l.name) + '</title></circle>' +
                    (showLabel ? '<text x="' + (pt.x + dx).toFixed(1) + '" y="' + (pt.y + 3).toFixed(1) + '" text-anchor="' + anchor + '">' + esc(shortName) + '</text>' : '') +
                    '</g>';
            }).join("");

            container.innerHTML =
                '<svg class="city-map-svg" viewBox="0 0 ' + W + ' ' + H + '" role="img" aria-label="Visakhapatnam route map">' +
                coast + grid + routeSvg + hubsSvg +
                '<text x="392" y="256" font-size="9" fill="#3b82f6" font-weight="600" text-anchor="end">Bay of Bengal</text>' +
                '</svg>';

            if (mode === "book") {
                container.querySelectorAll("[data-hub-name]").forEach(g => {
                    g.addEventListener("click", () => {
                        const name = g.getAttribute("data-hub-name");
                        const pickupSel = document.querySelector("[data-pickup]");
                        const dropSel = document.querySelector("[data-drop]");
                        if (!pickupSel || !dropSel) return;
                        if (!pickupSel.value || (pickupSel.value && dropSel.value)) {
                            pickupSel.value = name;
                            dropSel.value = "";
                        } else if (pickupSel.value !== name) {
                            dropSel.value = name;
                        }
                        pickupSel.dispatchEvent(new Event("change", { bubbles: true }));
                        dropSel.dispatchEvent(new Event("change", { bubbles: true }));
                    });
                });
            }
        }

        function setRoute(pickup, drop) {
            currentPickup = pickup || "";
            currentDrop = drop || "";
            loadLocations().then(render).catch(() => {});
        }

        loadLocations().then(render).catch(() => {});
        return { setRoute };
    }

    // ---------------------------------------------------------- Fare Estimator
    function setupEstimator(box, mapCtrl) {
        const pickup = box.querySelector("[data-pickup]");
        const drop = box.querySelector("[data-drop]");
        const results = box.querySelector("[data-fare-results]");
        const distance = box.querySelector("[data-distance]");
        const eta = box.querySelector("[data-eta]");
        if (!pickup || !drop) return;

        function clearPrices() {
            box.querySelectorAll("[data-fare-for]").forEach(el => (el.textContent = "—"));
            if (distance) distance.textContent = "—";
            if (eta) eta.textContent = "—";
        }

        function render(data) {
            if (distance) distance.textContent = data.distanceKm + " km";
            if (eta && data.etaMinutes) eta.textContent = "~" + data.etaMinutes + " mins";
            data.estimates.forEach(e => {
                const el = box.querySelector('[data-fare-for="' + e.vehicleType + '"]');
                if (el) el.textContent = "₹" + e.fare;
            });
            if (results) {
                results.innerHTML =
                    '<p class="muted small">Distance: <b>' + esc(data.distanceKm) + ' km</b> · Est. <b>~' + esc(data.etaMinutes || 8) + ' mins</b></p>' +
                    data.estimates.map(e =>
                        '<div class="fare-row"><span class="fr-icon">' + esc(e.icon) + "</span>" +
                        '<span class="fr-name"><b>' + esc(e.label) + '</b><small class="muted">' + esc(e.seats) + " seats</small></span>" +
                        '<span class="fr-price">₹' + esc(e.fare) + "</span></div>").join("");
            }
        }

        function showMessage(msg) {
            clearPrices();
            if (results) results.innerHTML = '<p class="muted small center">' + esc(msg) + "</p>";
            else if (distance) distance.textContent = msg;
        }

        function update() {
            if (mapCtrl) mapCtrl.setRoute(pickup.value, drop.value);
            if (!pickup.value || !drop.value) {
                showMessage("Choose pickup and drop to see prices for every vehicle.");
                return;
            }
            if (pickup.value === drop.value) {
                showMessage("Pickup and drop must be different.");
                return;
            }
            const url = contextPath + "/api/fare?pickup=" + encodeURIComponent(pickup.value) +
                "&drop=" + encodeURIComponent(drop.value);
            fetch(url, { headers: { Accept: "application/json" } })
                .then(r => r.json())
                .then(data => (data.error ? showMessage(data.error) : render(data)))
                .catch(() => showMessage("Could not load fares. Please try again."));
        }

        pickup.addEventListener("change", update);
        drop.addEventListener("change", update);
        if (pickup.value && drop.value) update();
    }

    // --------------------------------------------------- Passenger Dashboard
    function initPassengerDashboard(root, mapCtrl) {
        const activeCard = root.querySelector("[data-p-active-card]");
        let hadActive = !!activeCard;
        let lastStatus = activeCard ? activeCard.getAttribute("data-active-status") : null;
        let lastHasDriver = activeCard ? !!activeCard.querySelector("[data-active-driver]") : false;

        function bindRebookButtons() {
            root.querySelectorAll("[data-rebook-pickup]").forEach(btn => {
                btn.addEventListener("click", () => {
                    const form = document.getElementById("booking-form");
                    if (!form) return;
                    const p = form.querySelector("[data-pickup]");
                    const d = form.querySelector("[data-drop]");
                    const v = btn.getAttribute("data-rebook-vehicle");
                    const pm = btn.getAttribute("data-rebook-payment");
                    if (p) p.value = btn.getAttribute("data-rebook-pickup") || "";
                    if (d) d.value = btn.getAttribute("data-rebook-drop") || "";
                    if (v) {
                        const r = form.querySelector('input[name="vehicleType"][value="' + v + '"]');
                        if (r) r.checked = true;
                    }
                    if (pm) {
                        const r = form.querySelector('input[name="paymentMethod"][value="' + pm + '"]');
                        if (r) r.checked = true;
                    }
                    if (p) p.dispatchEvent(new Event("change", { bubbles: true }));
                    form.scrollIntoView({ behavior: "smooth", block: "center" });
                });
            });
        }
        bindRebookButtons();

        function poll() {
            fetch(contextPath + "/api/passenger/dashboard", { headers: { Accept: "application/json" } })
                .then(r => (r.ok ? r.json() : null))
                .then(data => {
                    if (!data) return;
                    updateLiveTimestamp();

                    const st = data.stats || {};
                    const setTxt = (sel, txt) => {
                        const el = root.querySelector(sel);
                        if (el) el.textContent = txt;
                    };
                    setTxt("[data-p-completed]", st.completedRides ?? 0);
                    setTxt("[data-p-spent]", fmtRupees(st.totalSpent));
                    setTxt("[data-p-km]", (st.totalKm ?? 0) + " km");
                    setTxt("[data-p-online]", st.onlineDrivers ?? 0);

                    const avail = st.availableByVehicle || {};
                    Object.keys(avail).forEach(vt => {
                        const pill = root.querySelector('[data-avail-for="' + vt + '"]');
                        if (!pill) return;
                        const cnt = Number(avail[vt]) || 0;
                        pill.textContent = cnt > 0 ? cnt + " online" : "None online";
                        pill.classList.toggle("avail-on", cnt > 0);
                        pill.classList.toggle("avail-off", cnt === 0);
                    });

                    const active = data.activeRide;
                    const nowHasActive = !!active;
                    const nowHasDriver = !!(active && active.driverName);
                    if (nowHasActive !== hadActive || (nowHasActive && nowHasDriver !== lastHasDriver)) {
                        window.location.reload();
                        return;
                    }
                    if (active && activeCard) {
                        if (active.status !== lastStatus) {
                            lastStatus = active.status;
                            const badge = activeCard.querySelector("[data-active-badge]");
                            if (badge) {
                                badge.className = "badge badge-" + active.statusCss;
                                badge.textContent = active.statusLabel;
                            }
                            activeCard.querySelectorAll("[data-active-tracker] li").forEach(li => {
                                const step = Number(li.getAttribute("data-step"));
                                li.classList.toggle("done", step < active.step);
                                li.classList.toggle("current", step === active.step);
                            });
                            if (mapCtrl) mapCtrl.setRoute(active.pickup, active.drop);
                        }
                    }
                })
                .catch(() => {});
        }

        setInterval(poll, 4000);
        updateLiveTimestamp();
    }

    // ------------------------------------------------------ Driver Dashboard
    function initDriverDashboard(root, mapCtrl) {
        const hadActive = root.getAttribute("data-driver-has-active") === "true";
        const initialOnline = root.getAttribute("data-driver-online") === "true";
        let lastReqKey = Array.from(root.querySelectorAll("[data-req-pickup]"))
            .map(el => el.getAttribute("data-req-pickup") + "->" + el.getAttribute("data-req-drop")).join("|") + "::" + initialOnline;

        function bindRequestPreview() {
            root.querySelectorAll("[data-req-pickup]").forEach(card => {
                card.addEventListener("mouseenter", () => {
                    const p = card.getAttribute("data-req-pickup");
                    const d = card.getAttribute("data-req-drop");
                    if (mapCtrl && p && d) mapCtrl.setRoute(p, d);
                    const cap = root.querySelector("[data-driver-map-caption]");
                    if (cap && p && d) cap.textContent = p + " → " + d;
                });
            });
        }
        bindRequestPreview();
        if (!hadActive) {
            const firstReq = root.querySelector("[data-req-pickup]");
            if (firstReq && mapCtrl) {
                mapCtrl.setRoute(firstReq.getAttribute("data-req-pickup"), firstReq.getAttribute("data-req-drop"));
            }
        }

        function renderRequests(requests, profile) {
            const nextKey = requests.map(r => r.pickup + "->" + r.drop).join("|") + "::" + !!profile.online;
            if (nextKey === lastReqKey) return;
            lastReqKey = nextKey;

            const box = root.querySelector("[data-d-requests]");
            const countEl = root.querySelector("[data-d-req-count]");
            if (countEl) countEl.textContent = requests.length;
            if (!box) return;

            if (!profile.online) {
                box.innerHTML = '<div class="empty-state"><div class="big-emoji">😴</div><p class="muted">You\'re offline. Go online to start receiving ride requests.</p></div>';
                return;
            }
            if (!requests.length) {
                box.innerHTML = '<div class="empty-state"><div class="big-emoji">📡</div><p class="muted">No open requests for <b>' + esc(profile.vehicleLabel) + '</b> right now. Listening for rides…</p></div>';
                return;
            }
            const csrf = csrfInputHtml();
            box.innerHTML = '<div class="request-list">' + requests.map(r =>
                '<div class="request" data-req-pickup="' + esc(r.pickup) + '" data-req-drop="' + esc(r.drop) + '">' +
                    '<div class="request-main">' +
                        '<div class="route compact">' +
                            '<div class="route-point"><span class="dot dot-green"></span><span>' + esc(r.pickup) + '</span></div>' +
                            '<div class="route-point"><span class="dot dot-red"></span><span>' + esc(r.drop) + '</span></div>' +
                        '</div>' +
                        '<div class="muted small">' +
                            esc(r.passengerName) + ' · ' + esc(r.distanceKm) + ' km · ~' + esc(r.etaMinutes) + ' min · ' +
                            esc(r.paymentLabel) + ' · ' + esc(r.createdTime) +
                        '</div>' +
                    '</div>' +
                    '<div class="request-fare">₹' + esc(r.fare) + '</div>' +
                    '<div class="request-actions">' +
                        '<form action="' + contextPath + '/driver/requests/' + esc(r.id) + '/accept" method="post">' + csrf +
                            '<button class="btn btn-primary btn-sm" type="submit">Accept</button></form>' +
                        '<form action="' + contextPath + '/driver/requests/' + esc(r.id) + '/reject" method="post">' + csrf +
                            '<button class="btn btn-ghost btn-sm" type="submit">Reject</button></form>' +
                    '</div>' +
                '</div>'
            ).join("") + '</div>';
            bindRequestPreview();
            if (mapCtrl) mapCtrl.setRoute(requests[0].pickup, requests[0].drop);
            const cap = root.querySelector("[data-driver-map-caption]");
            if (cap) cap.textContent = requests[0].pickup + " → " + requests[0].drop;
        }

        function poll() {
            fetch(contextPath + "/api/driver/dashboard", { headers: { Accept: "application/json" } })
                .then(r => (r.ok ? r.json() : null))
                .then(data => {
                    if (!data) return;
                    updateLiveTimestamp();

                    const st = data.stats || {};
                    const setTxt = (sel, txt) => {
                        const el = root.querySelector(sel);
                        if (el) el.textContent = txt;
                    };
                    setTxt("[data-d-today]", fmtRupees(st.todayEarnings));
                    setTxt("[data-d-total]", fmtRupees(st.totalEarnings));
                    setTxt("[data-d-trips]", st.completedTrips ?? 0);
                    setTxt("[data-d-km]", (st.totalKm ?? 0) + " km");

                    const nowHasActive = !!data.activeRide;
                    if (nowHasActive !== hadActive) {
                        window.location.reload();
                        return;
                    }
                    if (!nowHasActive) {
                        renderRequests(data.requests || [], data.profile || {});
                    } else if (mapCtrl) {
                        mapCtrl.setRoute(data.activeRide.pickup, data.activeRide.drop);
                    }
                })
                .catch(() => {});
        }

        setInterval(poll, 4000);
        updateLiveTimestamp();
    }

    // ------------------------------------------------------- Admin Dashboard
    function initAdminDashboard(root) {
        let liveEnabled = true;
        const toggleBtn = root.querySelector("[data-live-toggle]");
        const livePill = root.querySelector(".live-pill");

        if (toggleBtn) {
            toggleBtn.addEventListener("click", () => {
                liveEnabled = !liveEnabled;
                toggleBtn.textContent = liveEnabled ? "Pause live" : "Resume live";
                if (livePill) livePill.classList.toggle("paused", !liveEnabled);
            });
        }

        function renderDailyChart(daily) {
            const box = root.querySelector("[data-chart-daily]");
            if (!box) return;
            if (!daily || !daily.length) {
                box.innerHTML = '<p class="muted small center">No daily data yet.</p>';
                return;
            }
            const maxRev = Math.max(100, ...daily.map(d => Number(d.revenue) || 0));
            const W = 320, H = 155, barW = 24, gap = 18, base = 126, top = 20;
            const bars = daily.map((d, i) => {
                const rev = Number(d.revenue) || 0;
                const h = Math.max(rev > 0 ? 6 : 2, ((rev / maxRev) * (base - top)));
                const x = 18 + i * (barW + gap);
                const y = base - h;
                const fill = i === daily.length - 1 ? "#ffc107" : "#1b2a41";
                return '<g>' +
                    '<rect x="' + x + '" y="' + y.toFixed(1) + '" width="' + barW + '" height="' + h.toFixed(1) + '" rx="5" fill="' + fill + '">' +
                    '<title>' + esc(d.date) + ': ' + fmtRupees(rev) + ' (' + esc(d.bookings) + ' bookings)</title></rect>' +
                    (rev > 0 ? '<text x="' + (x + barW / 2) + '" y="' + (y - 5).toFixed(1) + '" font-size="8.5" text-anchor="middle" fill="#475569" font-weight="600">' + fmtRupees(rev) + '</text>' : '') +
                    '<text x="' + (x + barW / 2) + '" y="' + (base + 15) + '" font-size="9" text-anchor="middle" fill="#64748b">' + esc(d.date) + '</text>' +
                    '</g>';
            }).join("");
            box.innerHTML = '<svg class="daily-svg" viewBox="0 0 ' + W + ' ' + H + '">' +
                '<line x1="10" y1="' + base + '" x2="' + (W - 10) + '" y2="' + base + '" stroke="#e2e8f0"/>' +
                bars + '</svg>';
        }

        function renderVehicleChart(list) {
            const box = root.querySelector("[data-chart-vehicle]");
            if (!box || !list) return;
            const maxRev = Math.max(1, ...list.map(v => Number(v.revenue) || 0));
            box.innerHTML = list.map(v => {
                const rev = Number(v.revenue) || 0;
                const pct = Math.round((rev / maxRev) * 100);
                return '<div class="bar-row">' +
                    '<div class="bar-meta"><span>' + esc(v.icon + " " + v.label) + ' <small class="muted">(' + esc(v.trips) + ')</small></span><b>' + fmtRupees(rev) + '</b></div>' +
                    '<div class="bar-track"><div class="bar-fill" style="width:' + pct + '%"></div></div>' +
                    '</div>';
            }).join("");
        }

        function renderSplitChart(analytics) {
            const box = root.querySelector("[data-chart-split]");
            if (!box || !analytics) return;
            const payments = analytics.byPayment || [];
            const statuses = (analytics.byStatus || []).filter(s => s.count > 0);
            const maxPay = Math.max(1, ...payments.map(p => Number(p.revenue) || 0));

            const payHtml = payments.map(p => {
                const rev = Number(p.revenue) || 0;
                const pct = Math.round((rev / maxPay) * 100);
                return '<div class="bar-row">' +
                    '<div class="bar-meta"><span>' + esc(p.label) + ' <small class="muted">(' + esc(p.count) + ')</small></span><b>' + fmtRupees(rev) + '</b></div>' +
                    '<div class="bar-track"><div class="bar-fill yellow" style="width:' + pct + '%"></div></div>' +
                    '</div>';
            }).join("");

            const stHtml = '<div class="split-pills mt-12">' + statuses.map(s =>
                '<div class="split-pill"><span class="badge badge-' + esc(s.cssClass) + '">' + esc(s.label) + '</span><b>' + esc(s.count) + '</b></div>'
            ).join("") + '</div>';

            box.innerHTML = payHtml + stHtml;
        }

        function renderActiveRides(rides) {
            const box = root.querySelector("[data-a-active-rides]");
            const cnt = root.querySelector("[data-a-active-count]");
            if (cnt) cnt.textContent = rides.length;
            if (!box) return;
            if (!rides.length) {
                box.innerHTML = '<div class="empty-state small"><p class="muted">No active rides right now.</p></div>';
                return;
            }
            const csrf = csrfInputHtml();
            box.innerHTML = '<div class="table-wrap"><table class="table"><thead><tr><th>#</th><th>Passenger</th><th>Driver</th><th>Route</th><th>Status</th><th></th></tr></thead><tbody>' +
                rides.map(b =>
                    '<tr>' +
                        '<td>' + esc(b.id) + '</td>' +
                        '<td>' + esc(b.passengerName) + '</td>' +
                        '<td>' + esc(b.driverName || "Matching…") + '</td>' +
                        '<td><span>' + esc(b.pickup + " → " + b.drop) + '</span><br><small class="muted">' + esc(b.vehicleIcon) + ' ₹' + esc(b.fare) + '</small></td>' +
                        '<td><span class="badge badge-' + esc(b.statusCss) + '">' + esc(b.statusLabel) + '</span></td>' +
                        '<td class="actions"><form action="' + contextPath + '/admin/bookings/' + esc(b.id) + '/cancel" method="post" onsubmit="return confirm(\'Cancel this ride?\');">' +
                        csrf + '<input type="hidden" name="back" value="/admin"><button type="submit" class="btn btn-xs btn-danger-ghost">Cancel</button></form></td>' +
                    '</tr>'
                ).join("") + '</tbody></table></div>';
        }

        function renderFleet(pending, online) {
            const pendingBox = root.querySelector("[data-a-pending]");
            const fleetBox = root.querySelector("[data-a-fleet]");
            const csrf = csrfInputHtml();

            if (pendingBox) {
                if (!pending.length) {
                    pendingBox.innerHTML = "";
                } else {
                    pendingBox.innerHTML = '<div class="pending-box"><div class="subhead">Awaiting verification (' + pending.length + ')</div>' +
                        pending.map(d =>
                            '<div class="fleet-row">' +
                                '<span class="avatar">' + esc(d.initials) + '</span>' +
                                '<div class="fleet-info"><b>' + esc(d.name) + '</b><small class="muted">' + esc(d.vehicleIcon + " " + d.vehicleModel + " · " + d.licenceNumber) + '</small></div>' +
                                '<form action="' + contextPath + '/admin/drivers/' + esc(d.id) + '/verify" method="post" class="inline">' + csrf +
                                '<input type="hidden" name="back" value="/admin"><button type="submit" class="btn btn-primary btn-xs">Verify</button></form>' +
                            '</div>'
                        ).join("") + '</div>';
                }
            }
            if (fleetBox) {
                if (!online.length) {
                    fleetBox.innerHTML = '<div class="empty-state small"><p class="muted">No drivers are currently online.</p></div>';
                } else {
                    fleetBox.innerHTML = '<div class="fleet-list">' + online.map(d =>
                        '<div class="fleet-row">' +
                            '<span class="avatar">' + esc(d.initials) + '</span>' +
                            '<div class="fleet-info"><b>' + esc(d.name) + '</b><small class="muted">' + esc(d.vehicleIcon + " " + d.vehicleModel + " · " + d.vehicleNumber) + '</small></div>' +
                            '<span class="badge badge-completed">Online</span>' +
                        '</div>'
                    ).join("") + '</div>';
                }
            }
        }

        function renderRecentBookings(list) {
            const box = root.querySelector("[data-a-recent]");
            if (!box) return;
            if (!list.length) {
                box.innerHTML = '<div class="empty-state"><p class="muted">No bookings yet.</p></div>';
                return;
            }
            box.innerHTML = '<div class="table-wrap"><table class="table"><thead><tr><th>#</th><th>When</th><th>Passenger</th><th>Driver</th><th>Route</th><th>Fare</th><th>Status</th></tr></thead><tbody>' +
                list.map(b =>
                    '<tr>' +
                        '<td>' + esc(b.id) + '</td>' +
                        '<td>' + esc(b.createdDateTime) + '</td>' +
                        '<td>' + esc(b.passengerName) + '</td>' +
                        '<td>' + esc(b.driverName || "—") + '</td>' +
                        '<td>' + esc(b.pickup + " → " + b.drop) + '</td>' +
                        '<td>₹' + esc(b.fare) + '</td>' +
                        '<td><span class="badge badge-' + esc(b.statusCss) + '">' + esc(b.statusLabel) + '</span></td>' +
                    '</tr>'
                ).join("") + '</tbody></table></div>';
        }

        function poll() {
            if (!liveEnabled) return;
            fetch(contextPath + "/api/admin/dashboard", { headers: { Accept: "application/json" } })
                .then(r => (r.ok ? r.json() : null))
                .then(data => {
                    if (!data) return;
                    updateLiveTimestamp();
                    const s = data.stats || {};
                    const setTxt = (sel, txt) => {
                        const el = root.querySelector(sel);
                        if (el) el.textContent = txt;
                    };
                    setTxt("[data-a-passengers]", s.totalPassengers ?? 0);
                    setTxt("[data-a-drivers]", s.totalDrivers ?? 0);
                    setTxt("[data-a-drivers-sub]", (s.onlineDrivers ?? 0) + " online · " + (s.pendingVerification ?? 0) + " pending");
                    setTxt("[data-a-bookings]", s.totalBookings ?? 0);
                    setTxt("[data-a-bookings-sub]", (s.activeRides ?? 0) + " active · " + (s.cancelledRides ?? 0) + " cancelled");
                    setTxt("[data-a-completed]", s.completedRides ?? 0);
                    setTxt("[data-a-revenue]", fmtRupees(s.revenue));
                    setTxt("[data-a-today-rev]", "Today: " + fmtRupees(s.todayRevenue));

                    if (data.analytics) {
                        renderDailyChart(data.analytics.dailyTrend);
                        renderVehicleChart(data.analytics.byVehicle);
                        renderSplitChart(data.analytics);
                    }
                    renderActiveRides(data.activeRides || []);
                    renderFleet(data.pendingDrivers || [], data.onlineDrivers || []);
                    renderRecentBookings(data.recentBookings || []);
                })
                .catch(() => {});
        }

        poll();
        setInterval(poll, 4000);
    }

    // ------------------------------------------------- Passenger ride tracking
    function watchRide(el) {
        const id = el.getAttribute("data-watch-ride");
        const current = el.getAttribute("data-ride-status");
        setInterval(() => {
            fetch(contextPath + "/api/rides/" + id + "/status", { headers: { Accept: "application/json" } })
                .then(r => (r.ok ? r.json() : null))
                .then(data => {
                    if (data && data.status && data.status !== current) window.location.reload();
                })
                .catch(() => {});
        }, 4000);
    }

    // ------------------------------------------------------ Table search box
    function setupTableSearch(input) {
        const table = document.getElementById(input.getAttribute("data-table-search"));
        if (!table) return;
        input.addEventListener("input", () => {
            const q = input.value.trim().toLowerCase();
            table.querySelectorAll("tbody tr").forEach(row => {
                row.style.display = row.textContent.toLowerCase().includes(q) ? "" : "none";
            });
        });
    }

    document.addEventListener("DOMContentLoaded", () => {
        const mapEl = document.querySelector("[data-city-map]");
        const mapCtrl = mapEl ? createMapController(mapEl) : null;

        document.querySelectorAll("[data-fare-estimator]").forEach(box => setupEstimator(box, mapCtrl));
        document.querySelectorAll("[data-watch-ride]").forEach(watchRide);
        document.querySelectorAll("[data-table-search]").forEach(setupTableSearch);

        document.querySelectorAll("[data-demo-login]").forEach(btn => {
            btn.addEventListener("click", () => {
                const email = document.getElementById("login-email");
                const pass = document.getElementById("login-password");
                const form = document.getElementById("login-form");
                if (email && pass && form) {
                    email.value = btn.getAttribute("data-demo-login") || "";
                    pass.value = btn.getAttribute("data-demo-pass") || "";
                    form.submit();
                }
            });
        });

        const pDash = document.querySelector("[data-passenger-dashboard]");
        if (pDash) initPassengerDashboard(pDash, mapCtrl);

        const dDash = document.querySelector("[data-driver-dashboard]");
        if (dDash) initDriverDashboard(dDash, mapCtrl);

        const aDash = document.querySelector("[data-admin-dashboard]");
        if (aDash) initAdminDashboard(aDash);

        document.querySelectorAll("[data-flash] .alert-success").forEach(a => {
            setTimeout(() => { a.style.transition = "opacity .4s"; a.style.opacity = "0"; }, 5000);
            setTimeout(() => a.remove(), 5500);
        });
    });
})();
