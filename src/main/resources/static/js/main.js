/**
 * SMART EV CHARGING — COMPLETE DELHI NCR GEOSPATIAL INTELLIGENCE & TELEMETRY
 * Features:
 * 1. Leaflet GIS with Marker Clustering across all 6 NCR regions (Delhi, Noida, Gr. Noida, Gurugram, Ghaziabad, Faridabad)
 * 2. 6-Tier Color-coded Markers (Green=Available, Orange=Partial, Red=Busy, Grey=Offline, Yellow=Unverified, Blue=User)
 * 3. Browser Geolocation API with live distance recalculation (Haversine)
 * 4. Heatmap Density Layer (Leaflet.heat) using verified charging coordinates
 * 5. Instant Multi-Attribute Filtering (City, Sector, Connector, Speed, Status, Radius)
 * 6. Live Search Autocomplete across station names, localities, and operators
 * 7. Target Inspector dossier syncing with internal booking & external discovery guidance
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
   3. COMPLETE DELHI NCR LEAFLET MAP ENGINE
   ========================================================================== */
window.SmartEvMap = {
    map: null,
    tileLayer: null,
    clusterGroup: null,
    heatLayer: null,
    userMarker: null,
    userLat: null,
    userLon: null,
    selectedCity: null,
    selectedCityCoords: null,
    allStations: [],
    filteredStations: [],
    selectedStationId: null,

    init(containerId, stations, options = {}) {
        const container = document.getElementById(containerId);
        if (!container) return;

        this.allStations = stations || [];
        this.filteredStations = [...this.allStations];

        // Center on Delhi NCR core (Connaught Place / Central NCR)
        const defaultLat = 28.5700;
        const defaultLon = 77.2800;
        const zoom = options.zoom || 11;

        this.map = L.map(containerId, {
            center: [defaultLat, defaultLon],
            zoom: zoom,
            maxZoom: 18,
            minZoom: 9,
            zoomControl: true
        });

        // OpenStreetMap standard tile layer
        this.tileLayer = L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
            attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors | Smart EV NCR',
            maxZoom: 19
        }).addTo(this.map);

        // Marker Cluster Group
        if (typeof L.markerClusterGroup === 'function') {
            this.clusterGroup = L.markerClusterGroup({
                showCoverageOnHover: false,
                maxClusterRadius: 40,
                spiderfyOnMaxZoom: true,
                disableClusteringAtZoom: 15
            });
            this.map.addLayer(this.clusterGroup);
        }

        this.renderMarkers();
        this.bindControls();
        this.initSearchAutocomplete();

        // Auto-select first station if present
        if (this.allStations.length > 0) {
            this.selectStation(this.allStations[0].stationId);
        }
    },

    renderMarkers() {
        if (this.clusterGroup) {
            this.clusterGroup.clearLayers();
        }

        this.filteredStations.forEach(st => {
            if (!st.latitude || !st.longitude) return;

            // Determine Color-coded Marker Style per Prompt Part 7
            let pinClass = 'pin-green';
            let iconSymbol = '⚡';
            let labelText = `${st.availableChargers}/${st.totalChargers} Free`;

            if (st.verificationStatus === 'NEEDS_VERIFICATION') {
                pinClass = 'pin-yellow';
                iconSymbol = '⚠️';
                labelText = 'UNVERIFIED';
            } else if (st.status === 'CLOSED' || st.status === 'MAINTENANCE' || st.operationalStatus === 'OUT_OF_SERVICE') {
                pinClass = 'pin-grey';
                iconSymbol = '✕';
                labelText = 'OFFLINE';
            } else if (st.availableChargers === 0) {
                pinClass = 'pin-red';
                iconSymbol = '🔴';
                labelText = 'BUSY (0)';
            } else if (st.availableChargers > 0 && st.availableChargers < st.totalChargers) {
                pinClass = 'pin-orange';
                iconSymbol = '⚡';
                labelText = `${st.availableChargers}/${st.totalChargers} Bays`;
            } else {
                pinClass = 'pin-green';
                iconSymbol = '⚡';
                labelText = `${st.availableChargers}/${st.totalChargers} Avail`;
            }

            const markerHtml = `
                <div class="ev-map-pin ${pinClass}" data-id="${st.stationId}">
                    <span>${iconSymbol}</span>
                    <span style="max-width:140px;overflow:hidden;text-overflow:ellipsis">${st.stationName.substring(0, 16)}</span>
                    <span style="font-size:0.65rem;opacity:0.85">(${labelText})</span>
                </div>
            `;

            const customIcon = L.divIcon({
                className: 'tactical-div-icon',
                html: markerHtml,
                iconSize: [null, null],
                iconAnchor: [40, 16]
            });

            const marker = L.marker([st.latitude, st.longitude], { icon: customIcon });

            // Popup dossier
            const isManaged = (st.dataSource === 'INTERNAL' || !st.dataSource);
            const bookActionHtml = isManaged && st.availableChargers > 0
                ? `<a href="/user/book?stationId=${st.stationId}" class="btn-pop btn-sm btn-yellow" style="flex:1">⚡ Book Slot</a>`
                : (st.verificationStatus === 'NEEDS_VERIFICATION'
                    ? `<span style="font-family:'Space Mono',monospace;font-size:0.7rem;color:#b45309;flex:1">⚠️ Survey Pending</span>`
                    : `<a href="https://www.google.com/maps/dir/?api=1&destination=${st.latitude},${st.longitude}" target="_blank" class="btn-pop btn-sm btn-lime" style="flex:1">Directions ↗</a>`);

            const popupContent = `
                <div style="font-family:'Plus Jakarta Sans',sans-serif;min-width:240px;padding:6px">
                    <div style="display:flex;align-items:center;justify-content:space-between;margin-bottom:4px">
                        <span class="badge-tag ${st.verificationStatus === 'VERIFIED' ? 'badge-green' : 'badge-yellow'}" style="font-size:0.65rem">
                            ${st.verificationStatus || 'VERIFIED'}
                        </span>
                        <span style="font-family:'Space Mono',monospace;font-size:0.7rem;color:#57534e">ID: #${st.stationId}</span>
                    </div>
                    <div style="font-family:var(--font-heading);font-weight:800;font-size:1.05rem;margin-bottom:2px">${st.stationName}</div>
                    <div style="font-family:'Space Mono',monospace;font-size:0.72rem;color:#57534e;margin-bottom:8px">
                        📍 ${st.city || st.location} • ${st.sector || ''} • ${st.address}
                    </div>
                    <div style="background:#f2f2ee;border:1.5px solid #0d0d0d;padding:8px;border-radius:8px;margin-bottom:10px;font-family:'Space Mono',monospace;font-size:0.72rem">
                        <div>⚡ <strong>Available:</strong> ${st.availableChargers} / ${st.totalChargers} bays</div>
                        <div>🔌 <strong>Speed:</strong> ${st.chargingSpeed || 'Fast (50kW)'} (${st.powerKw || 50} kW)</div>
                        <div>💰 <strong>Tariff:</strong> ₹ ${st.minPricePerKwh || 14.5}/kWh</div>
                        <div>⭐ <strong>Rating:</strong> ${st.rating || 4.7} ★</div>
                    </div>
                    <div style="display:flex;gap:6px">
                        <a href="/stations/${st.stationId}" class="btn-pop btn-sm btn-white" style="flex:1">Dossier</a>
                        ${bookActionHtml}
                    </div>
                </div>
            `;

            marker.bindPopup(popupContent);
            marker.on('click', () => {
                this.selectStation(st.stationId);
            });

            if (this.clusterGroup) {
                this.clusterGroup.addLayer(marker);
            } else {
                marker.addTo(this.map);
            }
        });
    },

    selectStation(stationId) {
        this.selectedStationId = stationId;
        const st = this.allStations.find(s => s.stationId == stationId);
        if (!st) return;

        // Highlight in radar inventory list
        document.querySelectorAll('.radar-target-row').forEach(el => {
            if (el.getAttribute('data-id') == stationId) {
                el.classList.add('selected');
                el.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
            } else {
                el.classList.remove('selected');
            }
        });

        // Update Target Inspector Dossier
        const inspName = document.getElementById('inspName');
        const inspRef = document.getElementById('inspRef');
        const inspClass = document.getElementById('inspClass');
        const inspStatusBadge = document.getElementById('inspStatusBadge');
        const inspHeading = document.getElementById('inspHeading');
        const inspSpeed = document.getElementById('inspSpeed');
        const inspFreq = document.getElementById('inspFreq');
        const inspTariff = document.getElementById('inspTariff');
        const inspAvail = document.getElementById('inspAvail');
        const inspWait = document.getElementById('inspWait');
        const inspSector = document.getElementById('inspSector');
        const inspSource = document.getElementById('inspSource');
        const inspBookBtn = document.getElementById('inspBookBtn');
        const inspDetailsBtn = document.getElementById('inspDetailsBtn');
        const inspDirectionsBtn = document.getElementById('inspDirectionsBtn');

        if (inspName) inspName.textContent = st.stationName;
        if (inspRef) inspRef.textContent = `REF: ST-${st.stationId}`;
        if (inspClass) inspClass.textContent = `Operator: ${st.operatorName || 'Smart EV'} • Region: ${st.city || st.location} • ${st.address}`;

        if (inspStatusBadge) {
            if (st.verificationStatus === 'NEEDS_VERIFICATION') {
                inspStatusBadge.textContent = 'NEEDS VERIFICATION';
                inspStatusBadge.className = 'badge-tag badge-yellow';
            } else if (st.availableChargers > 0) {
                inspStatusBadge.textContent = 'AVAILABLE';
                inspStatusBadge.className = 'badge-tag badge-lime';
            } else {
                inspStatusBadge.textContent = 'OCCUPIED';
                inspStatusBadge.className = 'badge-tag badge-rose';
            }
        }

        // Distance calculation with 3-tier provenance
        const distInfo = this.getDistanceInfo(st);

        if (inspHeading) {
            inspHeading.innerHTML = `<span class="badge-tag ${distInfo.badgeClass}" style="margin-right:6px;font-size:0.65rem">${distInfo.badgeText}</span> ${distInfo.tierLabel}`;
        }
        if (inspSpeed) inspSpeed.textContent = `${st.powerKw || 60} kW (${st.chargingSpeed || 'DC Fast'})`;
        if (inspFreq) inspFreq.textContent = `${st.connectorTypes || 'CCS-2, Type 2'}`;
        if (inspTariff) inspTariff.textContent = `₹ ${st.minPricePerKwh || 14.5}/kWh`;
        if (inspAvail) inspAvail.textContent = `${st.availableChargers} / ${st.totalChargers} Bays Free`;
        if (inspWait) inspWait.textContent = `${st.estimatedWaitingMinutes || 0} min wait`;

        if (inspSector) inspSector.textContent = (st.sector ? st.sector.toUpperCase() : (st.city ? st.city.toUpperCase() : 'DELHI NCR'));
        
        let auditLabel = st.verificationCategory || (st.verificationStatus === 'NEEDS_VERIFICATION' ? 'UNVERIFIED' : 'VERIFIED');
        if (inspSource) inspSource.textContent = `${st.verificationSource || 'DIRECTORY_RESEARCH'} • ${auditLabel}`;

        if (inspDetailsBtn) inspDetailsBtn.href = `/stations/${st.stationId}`;
        if (inspDirectionsBtn) inspDirectionsBtn.href = `https://www.google.com/maps/dir/?api=1&destination=${st.latitude},${st.longitude}`;

        if (inspBookBtn) {
            const isManaged = (st.dataSource === 'INTERNAL' || !st.dataSource);
            if (isManaged && st.availableChargers > 0) {
                inspBookBtn.href = `/user/book?stationId=${st.stationId}`;
                inspBookBtn.innerHTML = '⚡ RESERVE CHARGING BAY NOW →';
                inspBookBtn.className = 'btn-pop btn-yellow';
                inspBookBtn.style.pointerEvents = 'auto';
            } else if (isManaged) {
                inspBookBtn.href = `/user/book?stationId=${st.stationId}`;
                inspBookBtn.innerHTML = '⏳ JOIN VIRTUAL WAITLIST QUEUE';
                inspBookBtn.className = 'btn-pop btn-white';
                inspBookBtn.style.pointerEvents = 'auto';
            } else {
                inspBookBtn.href = `https://www.google.com/maps/dir/?api=1&destination=${st.latitude},${st.longitude}`;
                inspBookBtn.innerHTML = '🌐 PUBLIC NETWORK (OPEN DIRECTIONS)';
                inspBookBtn.className = 'btn-pop btn-lime';
                inspBookBtn.style.pointerEvents = 'auto';
            }
        }
    },

    flyToStation(stationId) {
        const st = this.allStations.find(s => s.stationId == stationId);
        if (st && st.latitude && st.longitude) {
            this.map.flyTo([st.latitude, st.longitude], 14, { duration: 1.2 });
            this.selectStation(stationId);
        }
    },

    bindControls() {
        // Tile Mode Toggles
        const toggleOsm = document.getElementById('toggleOsmStandard');
        const toggleGray = document.getElementById('toggleTacticalGray');
        const mapWrapper = document.getElementById('leafletMap');

        if (toggleOsm && toggleGray) {
            toggleOsm.addEventListener('click', () => {
                mapWrapper.classList.remove('tactical-gray-mode');
                toggleOsm.className = 'btn-pop btn-sm btn-black';
                toggleGray.className = 'btn-pop btn-sm btn-white';
            });
            toggleGray.addEventListener('click', () => {
                mapWrapper.classList.add('tactical-gray-mode');
                toggleGray.className = 'btn-pop btn-sm btn-black';
                toggleOsm.className = 'btn-pop btn-sm btn-white';
            });
        }

        // Density Heatmap Toggle
        const toggleHeat = document.getElementById('toggleDensityHeat');
        if (toggleHeat) {
            toggleHeat.addEventListener('click', () => {
                if (this.heatLayer) {
                    this.map.removeLayer(this.heatLayer);
                    this.heatLayer = null;
                    toggleHeat.classList.remove('btn-black');
                    toggleHeat.classList.add('btn-white');
                } else if (typeof L.heatLayer === 'function') {
                    const heatPoints = this.allStations
                        .filter(s => s.latitude && s.longitude)
                        .map(s => [s.latitude, s.longitude, 0.9]);
                    this.heatLayer = L.heatLayer(heatPoints, { radius: 35, blur: 22, maxZoom: 14 }).addTo(this.map);
                    toggleHeat.classList.remove('btn-white');
                    toggleHeat.classList.add('btn-black');
                }
            });
        }

        // Live Location Button
        const liveLocBtn = document.getElementById('btnLiveLocation');
        if (liveLocBtn) {
            liveLocBtn.addEventListener('click', () => {
                this.requestLiveLocation();
            });
        }

        // City Selector Dropdown
        const citySelector = document.getElementById('mapCitySelector');
        if (citySelector) {
            citySelector.addEventListener('change', (e) => {
                const city = e.target.value;
                this.filterStations({ city: city });
                if (city) {
                    this.centerOnCity(city);
                }
            });
        }

        // Quick Filter Buttons (All, Available, Busy, DC Fast, Rapid, Unverified)
        document.querySelectorAll('[data-filter-type]').forEach(btn => {
            btn.addEventListener('click', (e) => {
                document.querySelectorAll('[data-filter-type]').forEach(b => b.classList.replace('btn-black', 'btn-white'));
                btn.classList.replace('btn-white', 'btn-black');
                const filterType = btn.getAttribute('data-filter-type');
                const filterVal = btn.getAttribute('data-filter-val');
                this.applyFilter(filterType, filterVal);
            });
        });

        // Radius Filter
        const radiusSelector = document.getElementById('mapRadiusSelector');
        if (radiusSelector) {
            radiusSelector.addEventListener('change', (e) => {
                const r = parseFloat(e.target.value);
                this.filterStations({ radius: r });
            });
        }
    },

    centerOnCity(city) {
        const cityCoords = {
            'Delhi': [28.6139, 77.2090],
            'Noida': [28.5355, 77.3910],
            'Greater Noida': [28.4744, 77.5040],
            'Gurugram': [28.4595, 77.0266],
            'Ghaziabad': [28.6692, 77.4538],
            'Faridabad': [28.4089, 77.3178]
        };
        const coords = cityCoords[city];
        if (coords) {
            this.selectedCity = city;
            this.selectedCityCoords = coords;
            this.map.flyTo(coords, 12, { duration: 1.5 });
            this.renderRadarInventory();
            if (this.selectedStationId) {
                this.selectStation(this.selectedStationId);
            }
        } else {
            this.selectedCity = null;
            this.selectedCityCoords = null;
            this.renderRadarInventory();
            if (this.selectedStationId) {
                this.selectStation(this.selectedStationId);
            }
        }
    },

    filterStations(criteria = {}) {
        let list = [...this.allStations];

        // 1. City
        if (criteria.city && criteria.city !== 'All' && criteria.city !== 'All NCR') {
            const cLower = criteria.city.toLowerCase();
            list = list.filter(s => (s.city && s.city.toLowerCase().includes(cLower))
                                 || (s.location && s.location.toLowerCase().includes(cLower))
                                 || (s.address && s.address.toLowerCase().includes(cLower)));
        }

        // 2. Query
        if (criteria.query) {
            const q = criteria.query.toLowerCase().trim();
            list = list.filter(s => (s.stationName && s.stationName.toLowerCase().includes(q))
                                 || (s.city && s.city.toLowerCase().includes(q))
                                 || (s.sector && s.sector.toLowerCase().includes(q))
                                 || (s.locality && s.locality.toLowerCase().includes(q))
                                 || (s.address && s.address.toLowerCase().includes(q))
                                 || (s.operatorName && s.operatorName.toLowerCase().includes(q)));
        }

        // 3. Status
        if (criteria.status) {
            if (criteria.status === 'AVAILABLE') {
                list = list.filter(s => s.availableChargers > 0 && s.status !== 'CLOSED');
            } else if (criteria.status === 'BUSY') {
                list = list.filter(s => s.availableChargers === 0 && s.status !== 'CLOSED');
            } else if (criteria.status === 'NEEDS_VERIFICATION') {
                list = list.filter(s => s.verificationStatus === 'NEEDS_VERIFICATION');
            }
        }

        // 4. Charger Speed / Technology
        if (criteria.tech) {
            const t = criteria.tech.toUpperCase();
            list = list.filter(s => (s.chargerTypes && s.chargerTypes.toUpperCase().includes(t))
                                 || (s.chargingSpeed && s.chargingSpeed.toUpperCase().includes(t))
                                 || (s.connectorTypes && s.connectorTypes.toUpperCase().includes(t)));
        }

        // 5. Radius (km)
        if (criteria.radius && this.userLat && this.userLon) {
            list = list.filter(s => {
                const dist = this.haversine(this.userLat, this.userLon, s.latitude, s.longitude);
                return dist <= criteria.radius;
            });
        }

        this.filteredStations = list;
        this.renderMarkers();
        this.renderRadarInventory();

        if (this.filteredStations.length > 0) {
            this.selectStation(this.filteredStations[0].stationId);
        }
    },

    applyFilter(type, val) {
        const criteria = {};
        if (type === 'status') criteria.status = val;
        if (type === 'tech') criteria.tech = val;
        if (type === 'city') criteria.city = val;
        this.filterStations(criteria);
    },

    renderRadarInventory() {
        const container = document.getElementById('radarInventoryList');
        const countBadge = document.getElementById('radarTargetCount');
        if (countBadge) countBadge.textContent = `${this.filteredStations.length} STATIONS`;
        if (!container) return;

        if (this.filteredStations.length === 0) {
            container.innerHTML = `
                <div style="font-family:'Space Mono',monospace;font-size:0.75rem;color:#8b8884;text-align:center;padding:24px">
                    No charging stations match your active criteria in this sector.
                </div>
            `;
            return;
        }

        container.innerHTML = this.filteredStations.map((st, idx) => {
            const distInfo = this.getDistanceInfo(st);
            const isAvailable = (st.availableChargers > 0 && st.status !== 'CLOSED');
            const dotColor = isAvailable ? '#70ff00' : '#ef4444';
            const speedLabel = st.powerKw ? `${st.powerKw} kW` : (st.chargingSpeed || '60 kW');

            let auditBadge = `<span class="badge-tag badge-dark" style="font-size:0.58rem;padding:1px 5px">VERIFIED</span>`;
            if (st.verificationCategory === 'PARTIALLY VERIFIED') {
                auditBadge = `<span class="badge-tag badge-yellow" style="font-size:0.58rem;padding:1px 5px">PARTIAL</span>`;
            } else if (st.verificationCategory === 'UNVERIFIED' || st.verificationStatus === 'NEEDS_VERIFICATION') {
                auditBadge = `<span class="badge-tag badge-rose" style="font-size:0.58rem;padding:1px 5px">UNVERIFIED</span>`;
            } else if (st.verificationCategory === 'DEMO' || st.dataType === 'MANAGED_DEMO') {
                auditBadge = `<span class="badge-tag badge-cyan" style="font-size:0.58rem;padding:1px 5px">MANAGED</span>`;
            }

            return `
                <div class="radar-target-row ${idx === 0 ? 'selected' : ''}" 
                     data-id="${st.stationId}"
                     onclick="window.SmartEvMap.flyToStation(${st.stationId})">
                    <div style="display:flex;align-items:center;gap:10px">
                        <span style="width:8px;height:8px;border-radius:50%;background:${dotColor};border:1px solid #0d0d0d;box-shadow:0 0 4px ${dotColor}"></span>
                        <div>
                            <div style="display:flex;align-items:center;gap:6px">
                                <strong style="font-family:'Space Mono',monospace;font-size:0.8rem;letter-spacing:-0.02em">${st.stationName.substring(0, 22)}</strong>
                                ${auditBadge}
                            </div>
                            <div style="font-family:'Space Mono',monospace;font-size:0.68rem;color:#57534e;margin-top:2px">
                                <span>${distInfo.shortText}</span> <span class="badge-tag ${distInfo.badgeClass}" style="font-size:0.55rem;padding:1px 4px">${distInfo.badgeText}</span> • 
                                <span>${st.city || st.location}</span> • 
                                <span>${st.availableChargers}/${st.totalChargers} Free</span>
                            </div>
                        </div>
                    </div>
                    <div>
                        <span class="badge-tag badge-outline" style="font-family:'Space Mono',monospace;font-size:0.75rem;font-weight:800">
                            ${speedLabel}
                        </span>
                    </div>
                </div>
            `;
        }).join('');
    },

    initSearchAutocomplete() {
        const searchInput = document.getElementById('mapSearchInput');
        const suggestBox = document.getElementById('mapSearchSuggestions');
        if (!searchInput || !suggestBox) return;

        let debounceTimer;

        searchInput.addEventListener('input', (e) => {
            clearTimeout(debounceTimer);
            const q = e.target.value.trim();

            if (q.length < 2) {
                suggestBox.style.display = 'none';
                this.filterStations({});
                return;
            }

            debounceTimer = setTimeout(() => {
                const matches = this.allStations.filter(s =>
                    (s.stationName && s.stationName.toLowerCase().includes(q.toLowerCase()))
                    || (s.city && s.city.toLowerCase().includes(q.toLowerCase()))
                    || (s.sector && s.sector.toLowerCase().includes(q.toLowerCase()))
                    || (s.locality && s.locality.toLowerCase().includes(q.toLowerCase()))
                    || (s.operatorName && s.operatorName.toLowerCase().includes(q.toLowerCase()))
                ).slice(0, 6);

                if (matches.length > 0) {
                    suggestBox.innerHTML = matches.map(m => `
                        <div class="search-suggest-item" onclick="window.SmartEvMap.selectFromSearch('${m.stationName.replace(/'/g, "\\'")}', ${m.stationId})">
                            <div style="font-weight:700;font-size:0.85rem">${m.stationName}</div>
                            <div style="font-family:'Space Mono',monospace;font-size:0.68rem;color:#57534e">
                                📍 ${m.city || m.location} • ${m.sector || ''} • Operator: ${m.operatorName || 'Smart EV'}
                            </div>
                        </div>
                    `).join('');
                    suggestBox.style.display = 'block';
                } else {
                    suggestBox.style.display = 'none';
                }

                this.filterStations({ query: q });
            }, 250);
        });

        document.addEventListener('click', (e) => {
            if (!searchInput.contains(e.target) && !suggestBox.contains(e.target)) {
                suggestBox.style.display = 'none';
            }
        });
    },

    selectFromSearch(name, id) {
        const searchInput = document.getElementById('mapSearchInput');
        const suggestBox = document.getElementById('mapSearchSuggestions');
        if (searchInput) searchInput.value = name;
        if (suggestBox) suggestBox.style.display = 'none';
        this.flyToStation(id);
    },

    requestLiveLocation() {
        if (!navigator.geolocation) {
            alert('Browser geolocation is not supported on this device.');
            return;
        }

        const liveLocBtn = document.getElementById('btnLiveLocation');
        if (liveLocBtn) liveLocBtn.innerHTML = 'Locating GPS...';

        navigator.geolocation.getCurrentPosition(
            (pos) => {
                this.userLat = pos.coords.latitude;
                this.userLon = pos.coords.longitude;

                if (this.userMarker) {
                    this.map.removeLayer(this.userMarker);
                }

                const userIcon = L.divIcon({
                    className: 'tactical-div-icon',
                    html: `<div class="ev-map-pin pin-user">📍 YOU ARE HERE</div>`,
                    iconSize: [null, null],
                    iconAnchor: [50, 15]
                });

                this.userMarker = L.marker([this.userLat, this.userLon], { icon: userIcon }).addTo(this.map);
                this.userMarker.bindPopup('<b>YOUR CURRENT POSITION</b><br><small>WGS84 Real-Time GPS</small>').openPopup();

                this.map.flyTo([this.userLat, this.userLon], 13, { duration: 1.5 });
                if (liveLocBtn) liveLocBtn.innerHTML = '⚡ LIVE LOCATION (ACTIVE)';

                // Recalculate distance to all stations and re-sort
                this.allStations.forEach(s => {
                    s.distanceKm = this.haversine(this.userLat, this.userLon, s.latitude, s.longitude);
                });
                this.allStations.sort((a, b) => (a.distanceKm || 999) - (b.distanceKm || 999));
                this.filterStations({});
            },
            (err) => {
                alert('Location permission was denied. You can search manually by city, sector, or station name.');
                if (liveLocBtn) liveLocBtn.innerHTML = '⚡ Live Location API';
            },
            { enableHighAccuracy: true, timeout: 8000 }
        );
    },

    haversine(lat1, lon1, lat2, lon2) {
        const R = 6371.0;
        const dLat = (lat2 - lat1) * Math.PI / 180.0;
        const dLon = (lon2 - lon1) * Math.PI / 180.0;
        const a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
            Math.cos(lat1 * Math.PI / 180.0) * Math.cos(lat2 * Math.PI / 180.0) *
            Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    },

    getDistanceInfo(st) {
        if (!st || !st.latitude || !st.longitude) {
            return {
                provenance: 'UNAVAILABLE',
                tierLabel: 'Distance unavailable',
                shortText: '-- km',
                badgeText: 'Loc N/A',
                badgeClass: 'badge-outline'
            };
        }

        // Tier A: User Live GPS Coordinates Available
        if (this.userLat && this.userLon) {
            const d = this.haversine(this.userLat, this.userLon, st.latitude, st.longitude);
            return {
                provenance: 'GPS',
                distanceKm: d,
                tierLabel: `${d.toFixed(1)} km (GPS Verified)`,
                shortText: `${d.toFixed(1)} km`,
                badgeText: 'GPS',
                badgeClass: 'badge-lime'
            };
        }

        // Tier B: Regional Center Selected (Explicitly marked as approximate)
        if (this.selectedCity && this.selectedCityCoords && this.selectedCity !== 'All' && this.selectedCity !== 'All Delhi NCR') {
            const d = this.haversine(this.selectedCityCoords[0], this.selectedCityCoords[1], st.latitude, st.longitude);
            return {
                provenance: 'CITY_REFERENCE',
                distanceKm: d,
                tierLabel: `Approx. ${d.toFixed(1)} km from ${this.selectedCity} centre`,
                shortText: `~${d.toFixed(1)} km`,
                badgeText: `~${this.selectedCity} Ref`,
                badgeClass: 'badge-yellow'
            };
        }

        // Tier C: Location Unavailable
        return {
            provenance: 'UNAVAILABLE',
            tierLabel: 'Distance unavailable (Enable GPS)',
            shortText: 'Distance N/A',
            badgeText: 'No GPS',
            badgeClass: 'badge-outline'
        };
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

    if (batterySlider) batterySlider.addEventListener('input', calculate);
    if (capacityInput) capacityInput.addEventListener('input', calculate);
    if (consumptionInput) consumptionInput.addEventListener('input', calculate);
    calculate();
};
