@extends('layouts.utama')

@section('title', 'Simulator Sensor')

@section('content')
<div x-data="simulatorApp({{ $ponds->first()->id ?? 'null' }})"
     x-init="init()"
     @fader-change="onFaderDrag()"
     @fader-change.debounce.300ms="sendFaders()"
     class="space-y-5">

    {{-- Banner Kecil Kontrol Kolam & Simulasi --}}
    <section class="rounded-3xl bg-white border border-slate-200/80 p-5 sm:p-6 shadow-[0_6px_24px_rgba(20,70,111,0.04)]">
        <div class="flex flex-col lg:flex-row lg:items-center justify-between gap-4">
            <div class="flex flex-col sm:flex-row sm:items-center gap-4 flex-1">
                <div class="min-w-0 flex-1 max-w-md">
                    <label for="pond-select" class="block text-xs font-bold text-slate-600 mb-1.5">
                        Kolam Aktif
                    </label>
                    @if ($ponds->isEmpty())
                        <div class="rounded-xl bg-yellow-50 border border-yellow-300 px-4 py-2.5 text-sm font-medium text-yellow-900">
                            Belum ada kolam terdaftar. Tambahkan kolam di halaman Kolam terlebih dahulu.
                        </div>
                    @else
                        <select id="pond-select"
                                x-model="pondId"
                                @change="selectPond()"
                                class="w-full min-h-[44px] rounded-xl border border-slate-300 bg-brand-50/50 px-4 py-2 text-sm font-bold text-[#171717] focus:border-brand-700 focus:bg-white focus:ring-2 focus:ring-brand-700/20 outline-none transition">
                            @foreach ($ponds as $pond)
                                <option value="{{ $pond->id }}">
                                    {{ $pond->name }} ({{ $pond->user->email ?? 'Tanpa Pemilik' }})
                                </option>
                            @endforeach
                        </select>
                    @endif
                </div>

                <div>
                    <h1 class="text-lg sm:text-xl font-extrabold text-[#171717]" x-text="selectedPondName">Simulator Sensor</h1>
                    <p class="text-xs text-[#171717]/75 mt-0.5"
                       x-text="isLoading ? 'Memuat pembacaan sensor...' : (usingFallback ? 'Mode fallback sementara' : 'Sinkronisasi setiap 3 detik')"></p>
                </div>
            </div>

            <div class="flex flex-wrap items-center gap-3">
                {{-- Badge Status Kolam --}}
                <span class="inline-flex items-center gap-2 rounded-full px-4 py-2 text-xs font-extrabold uppercase tracking-wide border"
                      :class="statusBadgeClass(status)">
                    <span class="w-2 h-2 rounded-full bg-current" aria-hidden="true"></span>
                    <span x-text="statusLabel(status)"></span>
                </span>

                {{-- Tombol Pil Mulai / Jeda Simulasi --}}
                <button type="button"
                        @click="toggleSimulation()"
                        :disabled="!pondId || toggling"
                        class="min-h-[44px] inline-flex items-center gap-2 rounded-full px-5 py-2.5 text-sm font-bold shadow-xs transition duration-200 disabled:opacity-50"
                        :class="isRunning ? 'bg-yellow-700 hover:bg-yellow-800 text-white' : 'bg-[#6FBDAC] hover:bg-[#5AA998] text-white'">
                    <svg x-show="isRunning" class="w-4 h-4" fill="currentColor" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M6 5h4v14H6V5zm8 0h4v14h-4V5z"/>
                    </svg>
                    <svg x-show="!isRunning" x-cloak class="w-4 h-4" fill="currentColor" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M8 5v14l11-7z"/>
                    </svg>
                    <span x-text="isRunning ? 'Jeda Simulasi' : 'Mulai Simulasi'"></span>
                </button>
            </div>
        </div>

        <div x-show="usingFallback"
             x-cloak
             role="alert"
             class="mt-4 flex flex-wrap items-center justify-between gap-2 rounded-xl bg-yellow-50 border border-yellow-300 px-4 py-2.5 text-xs text-yellow-900 font-semibold">
            <span>Gagal terhubung ke endpoint simulator. Menampilkan data fallback sementara.</span>
            <button type="button" @click="fetchState()" class="underline font-bold hover:text-yellow-950">Muat Ulang</button>
        </div>
    </section>

    {{-- Banner Merah Berkedip Saat Active Alert --}}
    <div x-show="activeAlert !== null"
         x-cloak
         x-transition
         role="alert"
         class="alert-pulse rounded-3xl bg-red-600 text-white px-6 py-4 flex items-center gap-3.5 shadow-sm">
        <div class="w-10 h-10 rounded-full bg-white/15 flex items-center justify-center shrink-0">
            <svg class="w-6 h-6" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true">
                <path stroke-linecap="round" stroke-linejoin="round" d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-3L13.732 4c-.77-1.333-2.694-1.333-3.464 0L3.34 16c-.77 1.333.192 3 1.732 3z"/>
            </svg>
        </div>
        <p class="text-sm sm:text-base font-extrabold tracking-wide">
            BAHAYA: kadar amonia tinggi, notifikasi peringatan dikirim ke aplikasi mobile pemilik tambak
        </p>
    </div>

    {{-- 4 Kartu Live Sensor --}}
    <section aria-label="Pembacaan Sensor Langsung" class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {{-- Kartu NH3 --}}
        <div class="rounded-3xl border p-5 transition duration-200 shadow-[0_6px_24px_rgba(20,70,111,0.04)]"
             :class="metricCardClass('nh3', reading.nh3)">
            <div class="flex items-start justify-between gap-3">
                <div class="w-11 h-11 rounded-full flex items-center justify-center shrink-0"
                     :class="metricIconClass('nh3', reading.nh3)">
                    <svg class="w-5 h-5" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true">
                        <circle cx="12" cy="12" r="3"/>
                        <circle cx="5" cy="7" r="2"/>
                        <circle cx="19" cy="7" r="2"/>
                        <circle cx="12" cy="20" r="2"/>
                        <path d="M9.5 10.5L6.8 8.3M14.5 10.5l2.7-2.2M12 15v3"/>
                    </svg>
                </div>
                <span class="rounded-full px-3 py-1 text-xs font-bold"
                      :class="metricBadgeClass('nh3', reading.nh3)"
                      x-text="metricLevelLabel('nh3', reading.nh3)"></span>
            </div>
            <p class="mt-4 text-xs font-bold uppercase tracking-wider text-[#171717]/75">NH3</p>
            <div class="mt-1 flex items-baseline gap-1.5">
                <span class="text-3xl font-extrabold text-[#171717]" x-text="formatNum(reading.nh3, 3)"></span>
                <span class="text-xs font-bold text-[#171717]/75">mg/L</span>
            </div>
            <p class="mt-2 text-xs text-[#171717]/75">
                Waspada &ge; <span class="font-bold" x-text="thresholds.nh3?.warning_at ?? '-'"></span> ·
                Bahaya &ge; <span class="font-bold" x-text="thresholds.nh3?.danger_at ?? '-'"></span>
            </p>
        </div>

        {{-- Kartu TAN --}}
        <div class="rounded-3xl border p-5 transition duration-200 shadow-[0_6px_24px_rgba(20,70,111,0.04)]"
             :class="metricCardClass('tan', reading.tan)">
            <div class="flex items-start justify-between gap-3">
                <div class="w-11 h-11 rounded-full flex items-center justify-center shrink-0"
                     :class="metricIconClass('tan', reading.tan)">
                    <svg class="w-5 h-5" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true">
                        <path stroke-linecap="round" stroke-linejoin="round" d="M12 3l6 7a6 6 0 11-12 0l6-7z"/>
                    </svg>
                </div>
                <span class="rounded-full px-3 py-1 text-xs font-bold"
                      :class="metricBadgeClass('tan', reading.tan)"
                      x-text="metricLevelLabel('tan', reading.tan)"></span>
            </div>
            <p class="mt-4 text-xs font-bold uppercase tracking-wider text-[#171717]/75">TAN</p>
            <div class="mt-1 flex items-baseline gap-1.5">
                <span class="text-3xl font-extrabold text-[#171717]" x-text="formatNum(reading.tan, 2)"></span>
                <span class="text-xs font-bold text-[#171717]/75">mg/L</span>
            </div>
            <p class="mt-2 text-xs text-[#171717]/75">
                Waspada &ge; <span class="font-bold" x-text="thresholds.tan?.warning_at ?? '-'"></span> ·
                Bahaya &ge; <span class="font-bold" x-text="thresholds.tan?.danger_at ?? '-'"></span>
            </p>
        </div>

        {{-- Kartu pH --}}
        <div class="rounded-3xl bg-white border border-slate-200/80 p-5 shadow-[0_6px_24px_rgba(20,70,111,0.04)]">
            <div class="flex items-start justify-between gap-3">
                <div class="w-11 h-11 rounded-full bg-brand-100 text-brand-700 flex items-center justify-center shrink-0">
                    <svg class="w-5 h-5" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true">
                        <path stroke-linecap="round" stroke-linejoin="round" d="M9 3h6m-4 0v5l-4.5 8.2A2 2 0 008.25 19h7.5a2 2 0 001.75-2.8L13 8V3"/>
                    </svg>
                </div>
                <span class="rounded-full bg-brand-50 text-brand-900 px-3 py-1 text-xs font-bold">Keasaman</span>
            </div>
            <p class="mt-4 text-xs font-bold uppercase tracking-wider text-[#171717]/75">pH</p>
            <div class="mt-1 flex items-baseline gap-1.5">
                <span class="text-3xl font-extrabold text-[#171717]" x-text="formatNum(reading.ph, 2)"></span>
                <span class="text-xs font-bold text-[#171717]/75">pH</span>
            </div>
            <p class="mt-2 text-xs text-[#171717]/75">Rentang fader: 6.5 - 9.0</p>
        </div>

        {{-- Kartu Suhu --}}
        <div class="rounded-3xl bg-white border border-slate-200/80 p-5 shadow-[0_6px_24px_rgba(20,70,111,0.04)]">
            <div class="flex items-start justify-between gap-3">
                <div class="w-11 h-11 rounded-full bg-brand-100 text-brand-700 flex items-center justify-center shrink-0">
                    <svg class="w-5 h-5" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true">
                        <path stroke-linecap="round" stroke-linejoin="round" d="M14 14.76V5a2 2 0 10-4 0v9.76a4 4 0 104 0z"/>
                    </svg>
                </div>
                <span class="rounded-full bg-brand-50 text-brand-900 px-3 py-1 text-xs font-bold">Termal</span>
            </div>
            <p class="mt-4 text-xs font-bold uppercase tracking-wider text-[#171717]/75">Suhu</p>
            <div class="mt-1 flex items-baseline gap-1.5">
                <span class="text-3xl font-extrabold text-[#171717]" x-text="formatNum(reading.temperature, 1)"></span>
                <span class="text-xs font-bold text-[#171717]/75">&deg;C</span>
            </div>
            <p class="mt-2 text-xs text-[#171717]/75">Rentang fader: 24 - 34 &deg;C</p>
        </div>
    </section>

    {{-- Panel Penyetel Fader Vertikal & Grafik Riwayat --}}
    <section class="grid grid-cols-1 xl:grid-cols-12 gap-5">
        {{-- Kartu Putih Besar Penyetel Slider Vertikal --}}
        <div class="xl:col-span-5 rounded-3xl bg-white border border-slate-200/80 p-6 shadow-[0_6px_24px_rgba(20,70,111,0.04)] flex flex-col justify-between">
            <div>
                <div class="flex items-center justify-between gap-2 mb-1">
                    <h2 class="text-base font-extrabold text-[#171717]">Panel Penyetel Sensor</h2>
                    <span class="rounded-full bg-brand-100 text-[#171717] px-3 py-1 text-xs font-bold">Mixer Fader</span>
                </div>
                <p class="text-xs text-[#171717]/75 mb-5">
                    Geser tuas ke atas untuk menaikkan nilai parameter (bawah = aman, atas = merah).
                </p>

                {{-- Latar panel brand-50 dengan 3 komponen <x-penggeser> tanpa input angka --}}
                <div class="rounded-2xl bg-brand-50 border border-brand-100 py-6 px-4 flex justify-center items-center gap-6 sm:gap-10">
                    <x-penggeser label="TAN"  unit="mg/L" min="0"   max="5"  model="tan" />
                    <x-penggeser label="pH"   unit=""     min="6.5" max="9"  model="ph" />
                    <x-penggeser label="Suhu" unit="°C"   min="24"  max="34" model="temp" />
                </div>
            </div>

            {{-- Tiga Tombol Pil Preset --}}
            <div class="mt-6 pt-5 border-t border-slate-100">
                <p class="text-xs font-bold text-slate-600 mb-3">Preset Kondisi Cepat</p>
                <div class="grid grid-cols-3 gap-2.5">
                    <button type="button"
                            @click="applyPreset('normal')"
                            :disabled="!pondId || applyingPreset"
                            class="min-h-[44px] rounded-full bg-green-100 hover:bg-green-200 text-green-800 border border-green-300 px-3 py-2 text-xs font-extrabold transition duration-200 disabled:opacity-50">
                        Set Normal
                    </button>
                    <button type="button"
                            @click="applyPreset('warning')"
                            :disabled="!pondId || applyingPreset"
                            class="min-h-[44px] rounded-full bg-yellow-100 hover:bg-yellow-200 text-yellow-900 border border-yellow-300 px-3 py-2 text-xs font-extrabold transition duration-200 disabled:opacity-50">
                        Set Waspada
                    </button>
                    <button type="button"
                            @click="applyPreset('danger')"
                            :disabled="!pondId || applyingPreset"
                            class="min-h-[44px] rounded-full bg-red-100 hover:bg-red-200 text-red-800 border border-red-300 px-3 py-2 text-xs font-extrabold transition duration-200 disabled:opacity-50">
                        Set Bahaya
                    </button>
                </div>
            </div>
        </div>

        {{-- Grafik Riwayat 50 Data (Gaya Lollipop / Garis Halus) --}}
        <div class="xl:col-span-7 rounded-3xl bg-white border border-slate-200/80 p-6 shadow-[0_6px_24px_rgba(20,70,111,0.04)] flex flex-col">
            <div class="flex flex-wrap items-center justify-between gap-3 mb-4">
                <div>
                    <h2 class="text-base font-extrabold text-[#171717]">Riwayat Pembacaan Sensor (50 Data)</h2>
                    <p class="text-xs text-[#171717]/75 mt-0.5">
                        Sumbu kiri: NH3 &amp; TAN (mg/L) · Sumbu kanan: pH &amp; Suhu (&deg;C)
                    </p>
                </div>
                <span class="rounded-full bg-brand-50 border border-brand-100 px-3 py-1 text-xs font-bold text-[#171717]"
                      x-show="reading.recorded_at">
                    Terakhir: <span x-text="formatTime(reading.recorded_at)"></span>
                </span>
            </div>

            <div class="relative flex-1 min-h-[340px]">
                <canvas id="simulatorChart" aria-label="Grafik riwayat sensor kolam"></canvas>
            </div>
        </div>
    </section>
</div>
@endsection

@push('scripts')
<script>
// Simpan instance Chart.js di luar Alpine agar tidak terbungkus Proxy (mencegah flicker)
let simulatorChartInstance = null;

// Plugin batang lollipop tipis untuk titik pembacaan aktif/terakhir
const lollipopStemPlugin = {
    id: 'lollipopStems',
    beforeDatasetsDraw(chart) {
        const { ctx, chartArea, data } = chart;
        if (!chartArea) return;
        const activeElements = chart.getActiveElements();
        const activeIdx = activeElements.length > 0 ? activeElements[0].index : null;
        const meta = chart.getDatasetMeta(0);
        if (!meta || !meta.data || meta.data.length === 0) return;

        ctx.save();
        // Gambar batang tipis pada beberapa titik sampel dan titik aktif
        meta.data.forEach((pt, idx) => {
            if (idx === activeIdx || idx === meta.data.length - 1) {
                ctx.beginPath();
                ctx.strokeStyle = idx === activeIdx ? 'rgba(30, 90, 150, 0.45)' : 'rgba(46, 147, 144, 0.25)';
                ctx.lineWidth = idx === activeIdx ? 2 : 1.5;
                ctx.setLineDash([4, 3]);
                ctx.moveTo(pt.x, chartArea.bottom);
                ctx.lineTo(pt.x, pt.y);
                ctx.stroke();
            }
        });
        ctx.restore();
    }
};

function simulatorApp(initialPondId) {
    const csrfToken = document.querySelector('meta[name="csrf-token"]')?.getAttribute('content') || '';

    return {
        pondId: initialPondId,
        tan: 10,
        ph: 40,
        temp: 40,

        isLoading: true,
        isRunning: true,
        status: 'normal',
        reading: { tan: 0, nh3: 0, ph: 7.5, temperature: 28, recorded_at: null },
        activeAlert: null,
        thresholds: {
            nh3: { warning_at: 0.02, danger_at: 0.05 },
            tan: { warning_at: 1.0, danger_at: 3.0 },
        },
        history: [],

        slidersLoadedForPond: false,
        lastDragAt: 0,
        applyingPreset: false,
        toggling: false,
        usingFallback: false,
        pollTimer: null,
        animFrameId: null,

        get selectedPondName() {
            const sel = document.getElementById('pond-select');
            if (!sel || sel.selectedIndex < 0) return 'Simulator Sensor';
            return sel.options[sel.selectedIndex].text.split(' (')[0] || 'Simulator Sensor';
        },

        init() {
            this.initChart();
            if (this.pondId) {
                this.fetchState();
                this.pollTimer = setInterval(() => this.fetchState(), 3000);
            } else {
                this.isLoading = false;
            }
        },

        selectPond() {
            this.slidersLoadedForPond = false;
            this.lastDragAt = 0;
            this.isLoading = true;
            if (this.pondId) {
                this.fetchState();
            }
        },

        isUserInteracting() {
            return Date.now() - this.lastDragAt < 1800;
        },

        onFaderDrag() {
            this.lastDragAt = Date.now();
            if (this.animFrameId) {
                cancelAnimationFrame(this.animFrameId);
                this.animFrameId = null;
            }
        },

        async fetchState() {
            if (!this.pondId) return;
            try {
                const res = await fetch(`/admin/simulator/${this.pondId}/state`, {
                    headers: { 'Accept': 'application/json' }
                });
                if (!res.ok) throw new Error('HTTP ' + res.status);
                const data = await res.json();
                this.applyState(data, false);
                this.usingFallback = false;
            } catch (err) {
                this.usingFallback = true;
                if (!this.slidersLoadedForPond) {
                    this.applyFallback();
                }
            } finally {
                this.isLoading = false;
            }
        },

        applyState(data, animateSliders = false) {
            this.isRunning = Boolean(data.is_running);
            this.status = data.status || 'normal';
            this.activeAlert = data.active_alert ?? null;

            if (data.thresholds) {
                this.thresholds = data.thresholds;
            }
            if (data.reading) {
                this.reading = data.reading;
            }
            if (Array.isArray(data.history)) {
                this.history = data.history;
                this.updateChart();
            }

            const targetTan  = Number(data.tan_pct ?? 0);
            const targetPh   = Number(data.ph_pct ?? 0);
            const targetTemp = Number(data.temp_pct ?? 0);

            if (animateSliders) {
                this.animateSlidersTo(targetTan, targetPh, targetTemp);
                this.slidersLoadedForPond = true;
            } else if (!this.slidersLoadedForPond && !this.isUserInteracting()) {
                // Muat posisi slider sekali saat kolam dipilih
                this.tan = targetTan;
                this.ph = targetPh;
                this.temp = targetTemp;
                this.slidersLoadedForPond = true;
            }
        },

        animateSlidersTo(targetTan, targetPh, targetTemp) {
            if (this.animFrameId) {
                cancelAnimationFrame(this.animFrameId);
            }
            const startTan = this.tan;
            const startPh = this.ph;
            const startTemp = this.temp;
            const duration = 380;
            const startTime = performance.now();

            const step = (now) => {
                const t = Math.min(1, (now - startTime) / duration);
                const ease = 1 - Math.pow(1 - t, 3);

                this.tan = startTan + (targetTan - startTan) * ease;
                this.ph = startPh + (targetPh - startPh) * ease;
                this.temp = startTemp + (targetTemp - startTemp) * ease;

                if (t < 1) {
                    this.animFrameId = requestAnimationFrame(step);
                } else {
                    this.tan = targetTan;
                    this.ph = targetPh;
                    this.temp = targetTemp;
                    this.animFrameId = null;
                }
            };
            this.animFrameId = requestAnimationFrame(step);
        },

        async sendFaders() {
            if (!this.pondId) return;
            this.lastDragAt = Date.now();
            try {
                await fetch(`/admin/simulator/${this.pondId}`, {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json',
                        'Accept': 'application/json',
                        'X-CSRF-TOKEN': csrfToken,
                    },
                    body: JSON.stringify({
                        tan_pct: Number(this.tan.toFixed(1)),
                        ph_pct: Number(this.ph.toFixed(1)),
                        temp_pct: Number(this.temp.toFixed(1)),
                    }),
                });
            } catch (err) {
                // Akan tersinkronisasi ulang pada siklus fetchState berikutnya
            }
        },

        async applyPreset(presetName) {
            if (!this.pondId || this.applyingPreset) return;
            this.applyingPreset = true;
            this.lastDragAt = Date.now();
            try {
                const res = await fetch(`/admin/simulator/${this.pondId}/preset`, {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json',
                        'Accept': 'application/json',
                        'X-CSRF-TOKEN': csrfToken,
                    },
                    body: JSON.stringify({ preset: presetName }),
                });
                if (!res.ok) throw new Error('HTTP ' + res.status);
                const data = await res.json();
                this.applyState(data, true);
                this.usingFallback = false;
            } catch (err) {
                const fallbackPct = {
                    normal:  { tan_pct: 10, ph_pct: 40, temp_pct: 40 },
                    warning: { tan_pct: 20, ph_pct: 44, temp_pct: 40 },
                    danger:  { tan_pct: 70, ph_pct: 76, temp_pct: 70 },
                }[presetName];
                if (fallbackPct) {
                    this.animateSlidersTo(fallbackPct.tan_pct, fallbackPct.ph_pct, fallbackPct.temp_pct);
                }
            } finally {
                this.applyingPreset = false;
            }
        },

        async toggleSimulation() {
            if (!this.pondId || this.toggling) return;
            this.toggling = true;
            try {
                const res = await fetch(`/admin/simulator/${this.pondId}/toggle`, {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json',
                        'Accept': 'application/json',
                        'X-CSRF-TOKEN': csrfToken,
                    },
                });
                if (!res.ok) throw new Error('HTTP ' + res.status);
                const data = await res.json();
                this.isRunning = Boolean(data.is_running);
            } catch (err) {
                this.isRunning = !this.isRunning;
            } finally {
                this.toggling = false;
            }
        },

        applyFallback() {
            const now = Date.now();
            const dummyHistory = Array.from({ length: 12 }, (_, idx) => ({
                tan: 0.5 + (idx % 3) * 0.05,
                nh3: 0.015 + (idx % 3) * 0.003,
                ph: 7.5,
                temperature: 28,
                recorded_at: new Date(now - (11 - idx) * 3000).toISOString(),
            }));
            this.applyState({
                tan_pct: 10,
                ph_pct: 40,
                temp_pct: 40,
                is_running: true,
                status: 'normal',
                reading: dummyHistory[dummyHistory.length - 1],
                active_alert: null,
                thresholds: this.thresholds,
                history: dummyHistory,
            }, false);
        },

        metricLevel(param, value) {
            const val = Number(value ?? 0);
            const th = this.thresholds?.[param];
            if (!th) return 'normal';
            if (val >= Number(th.danger_at)) return 'danger';
            if (val >= Number(th.warning_at)) return 'warning';
            return 'normal';
        },

        metricCardClass(param, value) {
            const level = this.metricLevel(param, value);
            if (level === 'danger')  return 'bg-red-50/90 border-red-300';
            if (level === 'warning') return 'bg-yellow-50/90 border-yellow-300';
            return 'bg-white border-green-300';
        },

        metricIconClass(param, value) {
            const level = this.metricLevel(param, value);
            if (level === 'danger')  return 'bg-red-100 text-red-700';
            if (level === 'warning') return 'bg-yellow-100 text-yellow-800';
            return 'bg-brand-100 text-brand-700';
        },

        metricBadgeClass(param, value) {
            const level = this.metricLevel(param, value);
            if (level === 'danger')  return 'bg-red-100 text-red-800';
            if (level === 'warning') return 'bg-yellow-100 text-yellow-900';
            return 'bg-green-100 text-green-800';
        },

        metricLevelLabel(param, value) {
            const level = this.metricLevel(param, value);
            if (level === 'danger') return 'Bahaya';
            if (level === 'warning') return 'Waspada';
            return 'Aman';
        },

        statusBadgeClass(st) {
            if (st === 'danger')  return 'bg-red-100 text-red-800 border-red-300';
            if (st === 'warning') return 'bg-yellow-100 text-yellow-900 border-yellow-300';
            return 'bg-green-100 text-green-800 border-green-300';
        },

        statusLabel(st) {
            if (st === 'danger') return 'Bahaya';
            if (st === 'warning') return 'Waspada';
            return 'Normal';
        },

        formatNum(val, decimals = 2) {
            const n = Number(val);
            return isNaN(n) ? '-' : n.toFixed(decimals);
        },

        formatTime(iso) {
            if (!iso) return '-';
            const d = new Date(iso);
            if (isNaN(d.getTime())) return iso;
            return d.toLocaleTimeString('id-ID', { hour: '2-digit', minute: '2-digit', second: '2-digit' });
        },

        initChart() {
            const canvas = document.getElementById('simulatorChart');
            if (!canvas || typeof Chart === 'undefined') return;

            if (simulatorChartInstance) {
                simulatorChartInstance.destroy();
            }

            simulatorChartInstance = new Chart(canvas.getContext('2d'), {
                type: 'line',
                plugins: [lollipopStemPlugin],
                data: {
                    labels: [],
                    datasets: [
                        {
                            label: 'NH3 (mg/L)',
                            data: [],
                            yAxisID: 'y',
                            borderColor: '#1E5A96',
                            backgroundColor: '#1E5A96',
                            borderWidth: 2.5,
                            tension: 0.35,
                            pointRadius: 3,
                            pointHoverRadius: 7,
                            pointBackgroundColor: '#FFFFFF',
                            pointBorderColor: '#1E5A96',
                            pointBorderWidth: 2,
                        },
                        {
                            label: 'TAN (mg/L)',
                            data: [],
                            yAxisID: 'y',
                            borderColor: '#2E9390',
                            backgroundColor: '#2E9390',
                            borderWidth: 2.5,
                            tension: 0.35,
                            pointRadius: 3,
                            pointHoverRadius: 7,
                            pointBackgroundColor: '#FFFFFF',
                            pointBorderColor: '#2E9390',
                            pointBorderWidth: 2,
                        },
                        {
                            label: 'pH',
                            data: [],
                            yAxisID: 'y1',
                            borderColor: '#7CCFBF',
                            backgroundColor: '#7CCFBF',
                            borderWidth: 2.5,
                            tension: 0.35,
                            pointRadius: 3,
                            pointHoverRadius: 7,
                            pointBackgroundColor: '#14466F',
                            pointBorderColor: '#7CCFBF',
                            pointBorderWidth: 2,
                        },
                        {
                            label: 'Suhu (°C)',
                            data: [],
                            yAxisID: 'y1',
                            borderColor: '#A9DDF3',
                            backgroundColor: '#A9DDF3',
                            borderWidth: 2.5,
                            borderDash: [5, 4],
                            tension: 0.35,
                            pointRadius: 3,
                            pointHoverRadius: 7,
                            pointBackgroundColor: '#1E5A96',
                            pointBorderColor: '#A9DDF3',
                            pointBorderWidth: 2,
                        },
                    ],
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    animation: false,
                    interaction: {
                        mode: 'index',
                        intersect: false,
                    },
                    plugins: {
                        legend: {
                            position: 'top',
                            labels: {
                                usePointStyle: true,
                                boxWidth: 8,
                                color: '#171717',
                                font: { family: 'Plus Jakarta Sans', weight: '600', size: 12 }
                            }
                        },
                        tooltip: {
                            backgroundColor: '#1B2A33',
                            titleColor: '#FFFFFF',
                            bodyColor: '#F1F9F9',
                            cornerRadius: 12,
                            padding: 12,
                            displayColors: true,
                        }
                    },
                    scales: {
                        x: {
                            grid: { display: false },
                            ticks: { maxTicksLimit: 8, font: { size: 11 }, color: '#171717' },
                        },
                        y: {
                            type: 'linear',
                            position: 'left',
                            title: { display: true, text: 'NH3 & TAN (mg/L)', font: { size: 11, weight: 'bold' }, color: '#171717' },
                            ticks: { color: '#171717' },
                            grid: { color: 'rgba(20, 70, 111, 0.06)' },
                            beginAtZero: true,
                        },
                        y1: {
                            type: 'linear',
                            position: 'right',
                            title: { display: true, text: 'pH & Suhu (°C)', font: { size: 11, weight: 'bold' }, color: '#171717' },
                            ticks: { color: '#171717' },
                            grid: { drawOnChartArea: false },
                        },
                    },
                },
            });
        },

        updateChart() {
            if (!simulatorChartInstance) return;
            simulatorChartInstance.data.labels = this.history.map(item => this.formatTime(item.recorded_at));
            simulatorChartInstance.data.datasets[0].data = this.history.map(item => Number(item.nh3 ?? 0));
            simulatorChartInstance.data.datasets[1].data = this.history.map(item => Number(item.tan ?? 0));
            simulatorChartInstance.data.datasets[2].data = this.history.map(item => Number(item.ph ?? 0));
            simulatorChartInstance.data.datasets[3].data = this.history.map(item => Number(item.temperature ?? 0));
            simulatorChartInstance.update('none');
        },
    };
}
</script>
@endpush
