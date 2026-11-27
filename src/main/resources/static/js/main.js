/**
 * SMART EV CHARGING — TACTICAL GEOSPATIAL INTELLIGENCE & TELEMETRY
 * Handles: Live Clock, Leaflet GIS integration, Tactical map controls,
 * Geolocation API, Range Estimator, and Real-time charging simulation.
 */

document.addEventListener('DOMContentLoaded', () => {
    initLiveClock();
    initMobileNav();
});

/* ==========================================================================
   1. LIVE CLOCK (IST)
   ========================================================================== */
function initLiveClock() {
    const clockEl = document.getElementById('liveClockText');
    if (!clockEl) return;

    function updateTime() {
        const now = new Date();
        const istOffset = 5.5 * 60 * 60 * 1000;
        const istTime = new Date(now.getTime() + (now.getTimezoneOffset() * 60000) + istOffset);
        const hrs = String(istTime.getHours()).padStart(2, '0');
        const mins = String(istTime.getMinutes()).padStart(2, '0');
        const secs = String(istTime.getSeconds()).padStart(2, '0');
        clockEl.textContent = `${hrs}:${mins}:${secs} IST`;
    }

    updateTime();
    setInterval(updateTime, 1000);
}

/* ==========================================================================
   2. MOBILE NAV TOGGLE
   ========================================================================== */
function initMobileNav() {
    const toggle = document.querySelector('.nav-mobile-toggle');
    const capsules = document.querySelector('.nav-capsules');
    if (toggle && capsules) {
        toggle.addEventListener('click', () => {
            capsules.classList.toggle('open');
        });
    }
}

/* ==========================================================================
   3. TACTICAL LEAFLET MAP ENGINE
   ========================================================================== */
window.SmartEvMap = {
    map: null,
    tileLayer: null,
    markers: [],
    heatLayer: null,
    userMarker: null,
    stationsData: [],
    currentMode: 'standard', // 'standard' or 'tactical-gray'

    init(containerId, stations, options = {}) {
        const container = document.getElementById(containerId);
        if (!container) return;

        this.stationsData = stations || [];

        // Center on first station or default NCR
        const defaultLat = (this.stationsData.length > 0 && this.stationsData[0].latitude) ? this.stationsData[0].latitude : 28.5355;
        const defaultLon = (this.stationsData.length > 0 && this.stationsData[0].longitude) ? this.stationsData[0].longitude : 77.3910;
        const zoom = options.zoom || 11;

        this.map = L.map(containerId, {
            center: [defaultLat, defaultLon],
            zoom: zoom,
            zoomControl: true
        });

        // OpenStreetMap standard tile layer
        this.tileLayer = L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
            attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors',
            maxZoom: 19
        }).addTo(this.map);

        this.renderMarkers(this.stationsData);

        if (options.enableControls) {
            this.bindControls();
        }
    },

    renderMarkers(stations) {
        // Clear existing markers
        this.markers.forEach(m => this.map.removeLayer(m));
        this.markers = [];

        stations.forEach(st => {
            if (!st.latitude || !st.longitude) return;

            const isAvailable = (st.status === 'AVAILABLE' && st.availableChargers > 0);
            const isBusy = (st.status === 'BUSY' || (st.status === 'AVAILABLE' && st.availableChargers === 0));
            const statusClass = isAvailable ? 'available' : (isBusy ? 'busy' : 'offline');
            const iconSymbol = isAvailable ? '⚡' : (isBusy ? '⏳' : '✕');

            const markerHtml = `
                <div class="tactical-marker ${statusClass}" data-id="${st.stationId}">
                    <span>${iconSymbol}</span>
                    <span>${st.stationName.substring(0, 18)}</span>
                    <span style="font-size:0.62rem;opacity:0.8">(${st.availableChargers}/${st.totalChargers})</span>
                </div>
            `;

            const customIcon = L.divIcon({
                className: 'tactical-div-icon',
                html: markerHtml,
                iconSize: [null, null],
                iconAnchor: [50, 20]
            });

            const marker = L.marker([st.latitude, st.longitude], { icon: customIcon }).addTo(this.map);

            const popupContent = `
                <div style="font-family:'Space Grotesk',sans-serif;min-width:220px;padding:4px">
                    <div style="font-weight:800;font-size:1rem;margin-bottom:2px">${st.stationName}</div>
                    <div style="font-family:'IBM Plex Mono',monospace;font-size:0.75rem;color:#59635D;margin-bottom:8px">${st.location} • ${st.address}</div>
                    <div style="background:#F1F2ED;border:1px solid #C9CEC5;padding:6px 8px;border-radius:6px;margin-bottom:10px;font-family:'IBM Plex Mono',monospace;font-size:0.72rem">
                        <div>⚡ <strong>Available:</strong> ${st.availableChargers} / ${st.totalChargers} bays</div>
                        <div>💰 <strong>Tariff:</strong> Rs. ${st.minPricePerKwh}/kWh</div>
                        <div>⭐ <strong>Rating:</strong> ${st.rating || 4.7} ★</div>
                    </div>
                    <div style="display:flex;gap:6px">
                        <a href="/stations/${st.stationId}" class="btn btn-outline btn-sm" style="flex:1">Details</a>
                        <a href="/user/book?stationId=${st.stationId}" class="btn btn-primary-tactical btn-sm" style="flex:1">Book Slot</a>
                    </div>
                </div>
            `;

            marker.bindPopup(popupContent);

            marker.on('click', () => {
                this.selectStation(st.stationId);
            });

            this.markers.push(marker);
        });
    },

    selectStation(stationId) {
        // Highlight in sidebar
        const items = document.querySelectorAll('.inventory-item');
        items.forEach(el => {
            if (el.getAttribute('data-id') == stationId) {
                el.classList.add('active');
                el.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
            } else {
                el.classList.remove('active');
            }
        });

        // Update target telemetry card if present
        const st = this.stationsData.find(s => s.stationId == stationId);
        if (st) {
            const cardEl = document.getElementById('selectedTargetCard');
            if (cardEl) {
                document.getElementById('targetTitle').textContent = st.stationName;
                document.getElementById('targetSub').textContent = `${st.location} • ${st.address}`;
                document.getElementById('targetAvail').textContent = `${st.availableChargers} / ${st.totalChargers} Bays`;
                document.getElementById('targetPrice').textContent = `Rs. ${st.minPricePerKwh}/kWh`;
                document.getElementById('targetTypes').textContent = st.chargerTypes || 'AC / DC Fast';
                document.getElementById('targetWait').textContent = `${st.estimatedWaitingMinutes || 0} min`;
                document.getElementById('targetRating').textContent = `${st.rating || 4.7} ★`;

                const bookBtn = document.getElementById('targetBookBtn');
                if (bookBtn) bookBtn.href = `/user/book?stationId=${st.stationId}`;

                const detailsBtn = document.getElementById('targetDetailsBtn');
                if (detailsBtn) detailsBtn.href = `/stations/${st.stationId}`;

                const dirBtn = document.getElementById('targetDirBtn');
                if (dirBtn) dirBtn.href = `https://www.google.com/maps/dir/?api=1&destination=${st.latitude},${st.longitude}`;
            }
        }
    },

    bindControls() {
        // Tactical Gray toggle
        const toggleGray = document.getElementById('toggleTacticalGray');
        if (toggleGray) {
            toggleGray.addEventListener('click', () => {
                const mapWrapper = document.getElementById('leafletMap');
                mapWrapper.classList.toggle('tactical-gray-mode');
                toggleGray.classList.toggle('active');
            });
        }

        // Density Heatmap toggle
        const toggleHeat = document.getElementById('toggleDensityHeat');
        if (toggleHeat) {
            toggleHeat.addEventListener('click', () => {
                if (this.heatLayer) {
                    this.map.removeLayer(this.heatLayer);
                    this.heatLayer = null;
                    toggleHeat.classList.remove('active');
                } else if (typeof L.heatLayer === 'function') {
                    const heatPoints = this.stationsData.map(st => [st.latitude, st.longitude, 0.8]);
                    this.heatLayer = L.heatLayer(heatPoints, { radius: 35, blur: 20, maxZoom: 14 }).addTo(this.map);
                    toggleHeat.classList.add('active');
                }
            });
        }

        // Live Location button
        const liveLocBtn = document.getElementById('btnLiveLocation');
        if (liveLocBtn) {
            liveLocBtn.addEventListener('click', () => {
                this.requestLiveLocation();
            });
        }

        // City / Location selector
        const citySelector = document.getElementById('mapCitySelector');
        if (citySelector) {
            citySelector.addEventListener('change', (e) => {
                const city = e.target.value;
                if (!city) return;
                const match = this.stationsData.find(s => s.location && s.location.toLowerCase().includes(city.toLowerCase()));
                if (match) {
                    this.map.flyTo([match.latitude, match.longitude], 12);
                    this.selectStation(match.stationId);
                }
            });
        }
    },

    requestLiveLocation() {
        if (!navigator.geolocation) {
            alert('Geolocation is not supported by your browser.');
            return;
        }

        const liveLocBtn = document.getElementById('btnLiveLocation');
        if (liveLocBtn) liveLocBtn.textContent = 'Locating...';

        navigator.geolocation.getCurrentPosition(
            (pos) => {
                const lat = pos.coords.latitude;
                const lon = pos.coords.longitude;

                if (this.userMarker) {
                    this.map.removeLayer(this.userMarker);
                }

                const userIcon = L.divIcon({
                    className: 'user-location-marker',
                    html: `<div style="background:#45E52F;border:2px solid #111713;width:16px;height:16px;border-radius:50%;box-shadow:0 0 0 5px rgba(69,229,47,0.4)"></div>`,
                    iconSize: [16, 16],
                    iconAnchor: [8, 8]
                });

                this.userMarker = L.marker([lat, lon], { icon: userIcon }).addTo(this.map);
                this.userMarker.bindPopup('<b>YOUR CURRENT POSITION</b>').openPopup();

                this.map.flyTo([lat, lon], 13);
                if (liveLocBtn) liveLocBtn.innerHTML = '⚡ Live Location (Active)';

                // Recalculate distances in inventory list
                this.updateDistances(lat, lon);
            },
            (err) => {
                alert('Location permission denied or unavailable. You can search manually.');
                if (liveLocBtn) liveLocBtn.innerHTML = '⚡ Live Location API';
            },
            { enableHighAccuracy: true, timeout: 8000 }
        );
    },

    updateDistances(userLat, userLon) {
        document.querySelectorAll('.inventory-item').forEach(el => {
            const lat = parseFloat(el.getAttribute('data-lat'));
            const lon = parseFloat(el.getAttribute('data-lon'));
            if (lat && lon) {
                const dist = this.haversine(userLat, userLon, lat, lon);
                const distSpan = el.querySelector('.item-distance');
                if (distSpan) {
                    distSpan.textContent = `${dist.toFixed(1)} km`;
                }
            }
        });
    },

    haversine(lat1, lon1, lat2, lon2) {
        const R = 6371;
        const dLat = (lat2 - lat1) * Math.PI / 180;
        const dLon = (lon2 - lon1) * Math.PI / 180;
        const a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
            Math.cos(lat1 * Math.PI / 180) * Math.cos(lat2 * Math.PI / 180) *
            Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
};

/* ==========================================================================
   4. INTERACTIVE RANGE ESTIMATOR
   ========================================================================== */
window.initRangeEstimator = function () {
    const batterySlider = document.getElementById('rangeBatterySlider');
    const batteryVal = document.getElementById('rangeBatteryVal');
    const capacityInput = document.getElementById('rangeCapacityInput');
    const consumptionInput = document.getElementById('rangeConsumptionInput');
    const calculatedRange = document.getElementById('calculatedRangeKm');

    function calculate() {
        if (!batterySlider || !calculatedRange) return;
        const pct = parseFloat(batterySlider.value) || 0;
        const cap = parseFloat(capacityInput ? capacityInput.value : 40.5) || 40.5;
        const cons = parseFloat(consumptionInput ? consumptionInput.value : 15.0) || 15.0;

        if (batteryVal) batteryVal.textContent = pct + '%';
        const availableKwh = cap * (pct / 100.0);
        const range = (availableKwh / cons) * 100.0;
        calculatedRange.textContent = Math.round(range) + ' km';
    }

    if (batterySlider) {
        batterySlider.addEventListener('input', calculate);
    }
    if (capacityInput) {
        capacityInput.addEventListener('input', calculate);
    }
    if (consumptionInput) {
        consumptionInput.addEventListener('input', calculate);
    }
    calculate();
};
