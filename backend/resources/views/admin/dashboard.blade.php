@extends('layouts.utama')

@section('title', 'Dashboard Admin')

@section('content')
@php
    $logoUrl = file_exists(public_path('images/logo.png'))
        ? asset('images/logo.png')
        : asset('images/logos/logo.png');
@endphp

<div x-data="dashboardApp()"
     x-init="init()"
     @keydown.escape.window="notifOpen = false"
     class="space-y-5">

    {{-- Status Koneksi / Fallback Error State --}}
    <div x-show="usingFallback"
         x-cloak
         role="alert"
         class="flex flex-wrap items-center justify-between gap-3 rounded-2xl bg-yellow-50 border border-yellow-300 px-4 py-3 text-yellow-900 text-xs sm:text-sm">
        <div class="flex items-center gap-2.5">
            <svg class="w-5 h-5 text-yellow-700 shrink-0" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true">
                <path stroke-linecap="round" stroke-linejoin="round" d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-3L13.732 4c-.77-1.333-2.694-1.333-3.464 0L3.34 16c-.77 1.333.192 3 1.732 3z"/>
            </svg>
            <span class="font-semibold">Gagal mengambil data server. Menampilkan data fallback sementara.</span>
        </div>
        <button type="button"
                @click="fetchData()"
                class="min-h-[36px] rounded-xl bg-yellow-800 hover:bg-yellow-900 text-white px-3.5 py-1.5 text-xs font-bold transition">
            Coba Lagi
        </button>
    </div>

    {{-- Banner Hero Admin Sistem --}}
    <section class="relative overflow-hidden rounded-3xl border border-brand-200/70 p-6 sm:p-8 shadow-[0_12px_32px_rgba(20,70,111,0.06)]"
             style="background: linear-gradient(135deg, #DDF1F2 0%, #F1F9F9 52%, #FFFFFF 100%);">

        <div class="pointer-events-none absolute -top-12 right-16 w-56 h-56 rounded-full bg-brand-300/35 blur-3xl" aria-hidden="true"></div>
        <div class="pointer-events-none absolute -bottom-16 right-4 w-64 h-64 rounded-full bg-brand-200/40 blur-3xl" aria-hidden="true"></div>
        <img src="{{ $logoUrl }}"
             alt=""
             width="240"
             height="240"
             fetchpriority="high"
             aria-hidden="true"
             class="pointer-events-none hidden md:block absolute right-10 top-1/2 -translate-y-1/2 w-56 h-56 object-contain opacity-15 select-none">

        <div class="relative z-10 flex flex-col gap-6">
            {{-- Baris Atas Hero --}}
            <div class="flex flex-col lg:flex-row lg:items-start justify-between gap-4">
                <div class="max-w-2xl">
                    <div class="flex items-center gap-2.5 text-xs font-semibold text-[#171717]/80 mb-2">
                        <span class="inline-block w-2 h-2 rounded-full"
                              :class="usingFallback ? 'bg-status-warning' : 'bg-status-safe'"
                              aria-hidden="true"></span>
                        <span x-text="isLoading ? 'Menghubungkan ke sistem...' : ('Sinkronisasi sistem tiap 3 detik · ' + lastUpdated)"></span>
                    </div>
                    <h1 class="text-3xl sm:text-4xl font-extrabold tracking-tight text-[#171717] uppercase">
                        AMOCYCLE ADMIN
                    </h1>
                    <p class="mt-1.5 text-sm sm:text-base text-[#171717]/80 font-medium">
                        Pusat kendali simulator sensor, ambang batas amonia, dan pemantauan sinkronisasi aplikasi mobile
                    </p>
                </div>

                {{-- Pencarian & Lonceng Notifikasi --}}
                <div class="flex items-center gap-2.5 self-start lg:self-auto w-full sm:w-auto">
                    <div class="relative flex-1 sm:w-64">
                        <label for="dashboard-search" class="sr-only">Cari notifikasi atau log kolam</label>
                        <svg class="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-500" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true">
                            <circle cx="11" cy="11" r="7"/>
                            <path stroke-linecap="round" d="M20 20l-3.5-3.5"/>
                        </svg>
                        <input id="dashboard-search"
                               type="search"
                               x-model="searchQuery"
                               placeholder="Cari kolam atau log..."
                               class="w-full min-h-[44px] rounded-full border border-brand-200 bg-white/90 pl-10 pr-4 py-2 text-sm text-[#171717] placeholder-[#171717]/50 focus:border-brand-700 focus:bg-white focus:ring-2 focus:ring-brand-700/20 outline-none transition">
                    </div>

                    <div class="relative">
                        <button type="button"
                                @click="notifOpen = !notifOpen"
                                :aria-expanded="notifOpen"
                                aria-label="Notifikasi sistem terkirim"
                                class="relative min-w-[44px] min-h-[44px] rounded-full bg-white border border-brand-200 text-brand-900 hover:bg-brand-50 flex items-center justify-center shadow-xs transition duration-200">
                            <svg class="w-5 h-5" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true">
                                <path stroke-linecap="round" stroke-linejoin="round" d="M15 17h5l-1.405-1.405A2.032 2.032 0 0118 14.158V11a6.002 6.002 0 00-4-5.659V5a2 2 0 10-4 0v.341C7.67 6.165 6 8.388 6 11v3.159c0 .538-.214 1.055-.595 1.436L4 17h5m6 0v1a3 3 0 11-6 0v-1m6 0H9"/>
                            </svg>
                            <span x-show="stats.active_alerts.length > 0"
                                  x-cloak
                                  x-text="stats.active_alerts.length"
                                  class="absolute -top-1 -right-1 min-w-[20px] h-5 px-1 rounded-full bg-red-600 text-white text-[11px] font-bold flex items-center justify-center"></span>
                        </button>

                        <div x-show="notifOpen"
                             x-cloak
                             @click.outside="notifOpen = false"
                             x-transition
                             class="absolute right-0 mt-2 w-80 max-w-[calc(100vw-2rem)] rounded-2xl bg-white border border-slate-200 shadow-xl p-4 z-40">
                            <div class="flex items-center justify-between pb-2.5 border-b border-slate-100">
                                <span class="text-xs font-extrabold uppercase tracking-wider text-brand-900">Peringatan Mobile Aktif</span>
                                <span class="text-xs font-semibold text-slate-500" x-text="stats.active_alerts.length + ' aktif'"></span>
                            </div>
                            <div class="mt-3 max-h-60 overflow-y-auto space-y-2">
                                <template x-if="stats.active_alerts.length === 0">
                                    <p class="text-xs text-slate-600 py-3 text-center">Belum ada peringatan aktif yang dipicu.</p>
                                </template>
                                <template x-for="alert in stats.active_alerts" :key="'notif-' + alert.id">
                                    <a href="/admin/simulator"
                                       class="block rounded-xl bg-red-50 hover:bg-red-100/80 border border-red-200 p-2.5 transition">
                                        <p class="text-xs font-bold text-red-800" x-text="alert.pond?.name ?? 'Kolam'"></p>
                                        <p class="text-xs text-red-700 mt-0.5 line-clamp-2" x-text="alert.message"></p>
                                    </a>
                                </template>
                            </div>
                        </div>
                    </div>
                </div>
            </div>

            {{-- Baris Bawah Hero: 2 Kartu Mini Kaca + Panel Ringkasan Sistem --}}
            <div class="flex flex-col lg:flex-row lg:items-end justify-between gap-4 pt-2">
                <div class="grid grid-cols-1 sm:grid-cols-2 gap-4 flex-1 max-w-2xl">
                    {{-- Kartu Kaca 1: Simulator Berjalan --}}
                    <div class="rounded-2xl bg-white/70 backdrop-blur-md border border-white/90 p-4 shadow-xs transition duration-200 hover:bg-white/85">
                        <div class="flex items-center justify-between gap-2">
                            <span class="text-xs font-bold uppercase tracking-wider text-[#171717]">Simulator Aktif</span>
                            <span class="rounded-full bg-brand-100 text-[#171717] px-2.5 py-0.5 text-xs font-bold"
                                  x-text="simulatorPercent + '%'"></span>
                        </div>
                        <div class="mt-2 flex items-baseline gap-2">
                            <span class="text-3xl font-extrabold text-[#171717]" x-text="stats.running_simulators"></span>
                            <span class="text-xs font-medium text-[#171717]/75">dari <span x-text="stats.total_ponds"></span> unit berjalan</span>
                        </div>
                        <div class="mt-3 w-full h-2.5 rounded-full bg-brand-100 overflow-hidden">
                            <div class="h-full rounded-full transition-all duration-300"
                                 :style="`width: ${simulatorPercent}%; background: linear-gradient(135deg, #2E9390 0%, #1E5A96 100%);`"></div>
                        </div>
                    </div>

                    {{-- Kartu Kaca 2: Notifikasi Mobile Aktif --}}
                    <div class="rounded-2xl bg-white/70 backdrop-blur-md border border-white/90 p-4 shadow-xs transition duration-200 hover:bg-white/85">
                        <div class="flex items-center justify-between gap-2">
                            <span class="text-xs font-bold uppercase tracking-wider text-[#171717]">Notifikasi Terkirim</span>
                            <span class="inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-bold"
                                  :class="stats.active_alerts.length > 0 ? 'bg-red-100 text-red-700' : 'bg-green-100 text-green-700'"
                                  x-text="stats.active_alerts.length > 0 ? 'Aktif' : 'Siaga'"></span>
                        </div>
                        <div class="mt-2 flex items-baseline gap-2">
                            <span class="text-3xl font-extrabold"
                                  :class="stats.active_alerts.length > 0 ? 'text-red-700' : 'text-[#171717]'"
                                  x-text="stats.active_alerts.length"></span>
                            <span class="text-xs font-medium text-[#171717]/75">peringatan aktif di mobile</span>
                        </div>
                        <p class="mt-3 text-xs font-medium text-[#171717]/75"
                           x-text="stats.active_alerts.length > 0 ? 'Menunggu konfirmasi pemilik tambak di aplikasi.' : 'Gunakan Simulator untuk uji kirim notifikasi.'"></p>
                    </div>
                </div>

                {{-- Panel Kanan Bawah Banner: Akun Pemilik & Total Kolam --}}
                <div class="rounded-2xl bg-white/95 border border-brand-200/80 px-5 py-4 shadow-xs flex items-center gap-6 self-stretch lg:self-auto justify-between lg:justify-start">
                    <div>
                        <p class="text-xs font-semibold text-[#171717]/75">Pemilik Tambak</p>
                        <p class="text-2xl font-extrabold text-[#171717] mt-0.5" x-text="stats.total_owners"></p>
                    </div>
                    <div class="h-10 w-px bg-brand-100" aria-hidden="true"></div>
                    <div>
                        <p class="text-xs font-semibold text-[#171717]/75">Kolam Terdaftar</p>
                        <p class="text-2xl font-extrabold text-[#171717] mt-0.5" x-text="stats.total_ponds"></p>
                    </div>
                </div>
            </div>
        </div>
    </section>

    {{-- Kartu Metrik Administrasi Sistem --}}
    <section aria-label="Ringkasan Sistem Admin" class="grid grid-cols-1 md:grid-cols-2 gap-5">
        {{-- Pemilik Tambak Terdaftar --}}
        <a href="/admin/kolam"
           class="group rounded-3xl bg-white border border-slate-200/80 p-5 shadow-[0_6px_24px_rgba(20,70,111,0.04)] hover:shadow-[0_12px_28px_rgba(20,70,111,0.08)] transition duration-200 flex items-center justify-between gap-4">
            <div class="flex items-center gap-4">
                <div class="w-12 h-12 rounded-full bg-brand-100 text-brand-700 flex items-center justify-center shrink-0">
                    <svg class="w-6 h-6" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true">
                        <path stroke-linecap="round" stroke-linejoin="round" d="M17 20h5v-2a4 4 0 00-4-4h-1m-4 6H2v-2a4 4 0 014-4h7a4 4 0 014 4v2zm-5-10a4 4 0 110-8 4 4 0 010 8zm6 2a3 3 0 100-6 3 3 0 000 6z"/>
                    </svg>
                </div>
                <div>
                    <p class="text-3xl font-extrabold text-[#171717] leading-none" x-text="stats.total_owners"></p>
                    <p class="text-xs font-semibold text-[#171717]/75 mt-1.5">Akun Pemilik Tambak</p>
                </div>
            </div>
            <span class="rounded-full bg-brand-50 border border-brand-200 text-[#171717] px-3 py-1 text-xs font-bold shrink-0 group-hover:bg-brand-100 transition">
                Lihat Kolam
            </span>
        </a>

        {{-- Total Log Konfirmasi Penanganan --}}
        <a href="/admin/riwayat"
           class="group rounded-3xl bg-white border border-slate-200/80 p-5 shadow-[0_6px_24px_rgba(20,70,111,0.04)] hover:shadow-[0_12px_28px_rgba(20,70,111,0.08)] transition duration-200 flex items-center justify-between gap-4">
            <div class="flex items-center gap-4">
                <div class="w-12 h-12 rounded-full bg-brand-100 text-brand-900 flex items-center justify-center shrink-0">
                    <svg class="w-6 h-6" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true">
                        <circle cx="12" cy="12" r="8"/>
                        <path stroke-linecap="round" stroke-linejoin="round" d="M12 8v4l2.5 2.5"/>
                    </svg>
                </div>
                <div>
                    <p class="text-3xl font-extrabold text-[#171717] leading-none" x-text="stats.total_treatments"></p>
                    <p class="text-xs font-semibold text-[#171717]/75 mt-1.5">Konfirmasi Penanganan</p>
                </div>
            </div>
            <span class="rounded-full bg-brand-50 border border-brand-200 text-[#171717] px-3 py-1 text-xs font-bold shrink-0 group-hover:bg-brand-100 transition">
                Riwayat
            </span>
        </a>

    </section>

    {{-- Grid Bawah: Distribusi Status Simulator + Antrean Notifikasi & Log Terbaru --}}
    <section class="grid grid-cols-1 lg:grid-cols-12 gap-5">
        {{-- Kartu Kiri: Distribusi Status Simulator & Akses Cepat --}}
        <div class="lg:col-span-5 rounded-3xl bg-white border border-slate-200/80 p-6 shadow-[0_6px_24px_rgba(20,70,111,0.04)] flex flex-col justify-between">
            <div class="flex items-center justify-between gap-3 mb-5">
                <div>
                    <h2 class="text-base font-extrabold text-[#171717]">Status Simulasi Kolam</h2>
                    <p class="text-xs text-[#171717]/75 mt-0.5">Sebaran status kolam terdaftar di sistem</p>
                </div>

                <div>
                    <label for="status-period" class="sr-only">Mode tampilan status</label>
                    <select id="status-period"
                            x-model="selectedPeriod"
                            @change="fetchData()"
                            class="min-h-[38px] rounded-full border border-brand-200 bg-brand-50 px-3.5 py-1.5 text-xs font-bold text-[#171717] focus:border-brand-700 outline-none transition">
                        <option value="Live">Live (3 dtk)</option>
                        <option value="Hari Ini">Hari Ini</option>
                        <option value="Minggu">Minggu</option>
                    </select>
                </div>
            </div>

            <div class="relative mx-auto w-52 h-52 flex items-center justify-center">
                <canvas id="pondStatusDonut" aria-label="Grafik donat status simulasi kolam"></canvas>
                <div class="pointer-events-none absolute inset-0 flex flex-col items-center justify-center text-center">
                    <span class="text-3xl font-extrabold text-[#171717] leading-none" x-text="stats.total_ponds"></span>
                    <span class="text-xs font-semibold text-[#171717]/75 mt-1">Unit Kolam</span>
                </div>
            </div>

            <div class="mt-5 grid grid-cols-3 gap-2.5">
                <div class="rounded-2xl bg-green-50 px-3 py-2 text-center">
                    <span class="block text-xs font-bold text-green-700">Normal</span>
                    <span class="block text-lg font-extrabold text-green-800 mt-0.5" x-text="stats.normal"></span>
                </div>
                <div class="rounded-2xl bg-yellow-50 px-3 py-2 text-center">
                    <span class="block text-xs font-bold text-yellow-800">Waspada</span>
                    <span class="block text-lg font-extrabold text-yellow-900 mt-0.5" x-text="stats.warning"></span>
                </div>
                <div class="rounded-2xl bg-red-50 px-3 py-2 text-center">
                    <span class="block text-xs font-bold text-red-700">Bahaya</span>
                    <span class="block text-lg font-extrabold text-red-800 mt-0.5" x-text="stats.danger"></span>
                </div>
            </div>

            <div class="mt-5 pt-4 border-t border-slate-100">
                <a href="/admin/simulator"
                   class="w-full min-h-[44px] inline-flex items-center justify-center rounded-full bg-[#6FBDAC] hover:bg-[#5AA998] text-white px-5 py-2.5 text-sm font-bold transition duration-200">
                    Buka Simulator Sensor
                </a>
            </div>
        </div>

        {{-- Kartu Kanan: Peringatan Terkirim & Konfirmasi Terbaru dari Mobile --}}
        <div class="lg:col-span-7 rounded-3xl bg-white border border-slate-200/80 p-6 shadow-[0_6px_24px_rgba(20,70,111,0.04)] flex flex-col gap-5">
            {{-- Bagian 1: Peringatan Aktif yang Terkirim ke Mobile --}}
            <div>
                <div class="flex flex-wrap items-center justify-between gap-3 pb-3 border-b border-slate-100">
                    <div>
                        <h2 class="text-base font-extrabold text-[#171717]">Peringatan Aktif (Notifikasi Mobile)</h2>
                        <p class="text-xs text-[#171717]/75 mt-0.5">Peringatan yang sedang aktif dikirim ke aplikasi pemilik tambak</p>
                    </div>
                    <span class="rounded-full px-3 py-1 text-xs font-bold"
                          :class="stats.active_alerts.length > 0 ? 'bg-red-100 text-red-700' : 'bg-green-100 text-green-700'"
                          x-text="stats.active_alerts.length + ' Aktif'"></span>
                </div>

                <div class="mt-3">
                    <div x-show="isLoading" class="py-6 text-center text-sm text-slate-600 font-medium">
                        Memuat data sistem...
                    </div>

                    <template x-if="!isLoading && stats.active_alerts.length === 0">
                        <div class="rounded-2xl bg-brand-50/70 border border-brand-200 px-5 py-5 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                            <div>
                                <p class="text-sm font-extrabold text-brand-900">Belum ada notifikasi bahaya aktif</p>
                                <p class="text-xs text-slate-600 mt-0.5">Naikkan kadar amonia di Simulator Sensor untuk menguji pengiriman notifikasi ke mobile.</p>
                            </div>
                            <a href="/admin/simulator"
                               class="min-h-[38px] inline-flex items-center justify-center rounded-full bg-[#6FBDAC] hover:bg-[#5AA998] text-white px-4 py-1.5 text-xs font-bold shrink-0 transition">
                                Uji Simulator
                            </a>
                        </div>
                    </template>

                    <template x-if="!isLoading && stats.active_alerts.length > 0 && filteredAlerts.length === 0">
                        <div class="py-6 text-center rounded-2xl bg-slate-50 border border-slate-200 p-4">
                            <p class="text-xs font-bold text-slate-700">Tidak ada peringatan yang cocok dengan pencarian</p>
                            <button type="button" @click="searchQuery = ''" class="mt-2 text-xs font-bold text-brand-700 underline">Reset Pencarian</button>
                        </div>
                    </template>

                    <div x-show="!isLoading && filteredAlerts.length > 0" class="space-y-2.5 max-h-[190px] overflow-y-auto pr-1">
                        <template x-for="alert in filteredAlerts" :key="alert.id">
                            <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 rounded-2xl bg-red-50/90 border border-red-200 px-4 py-3">
                                <div class="min-w-0">
                                    <div class="flex items-center gap-2">
                                        <span class="text-sm font-extrabold text-red-900" x-text="alert.pond?.name ?? 'Kolam'"></span>
                                        <span class="rounded-full bg-red-200 text-red-800 px-2 py-0.5 text-[11px] font-bold">Terkirim</span>
                                    </div>
                                    <p class="text-xs text-red-800 mt-0.5 truncate" x-text="alert.message"></p>
                                </div>
                                <div class="flex items-center gap-3 shrink-0">
                                    <span class="text-xs font-semibold text-red-700" x-text="formatRelativeTime(alert.created_at)"></span>
                                    <a href="/admin/simulator"
                                       class="min-h-[34px] inline-flex items-center rounded-xl bg-red-600 hover:bg-red-700 text-white px-3 py-1 text-xs font-bold transition">
                                        Simulator
                                    </a>
                                </div>
                            </div>
                        </template>
                    </div>
                </div>
            </div>

            {{-- Bagian 2: Konfirmasi Penanganan Terbaru dari Mobile --}}
            <div class="pt-2 border-t border-slate-100">
                <div class="flex items-center justify-between gap-3 mb-3">
                    <div>
                        <h2 class="text-base font-extrabold text-[#171717]">Konfirmasi Penanganan Terbaru</h2>
                        <p class="text-xs text-[#171717]/75">Aktivitas konfirmasi pemilik tambak yang masuk dari aplikasi mobile</p>
                    </div>
                    <a href="/admin/riwayat" class="text-xs font-bold text-[#171717] hover:underline shrink-0">
                        Lihat Semua
                    </a>
                </div>

                <template x-if="!isLoading && filteredLogs.length === 0">
                    <div class="rounded-2xl bg-slate-50 border border-slate-200 px-4 py-5 text-center">
                        <p class="text-xs font-bold text-[#171717]">Belum ada konfirmasi penanganan tercatat</p>
                    </div>
                </template>

                <div x-show="!isLoading && filteredLogs.length > 0" class="overflow-x-auto">
                    <table class="min-w-full text-xs">
                        <thead class="text-[#171717] border-b border-slate-200">
                            <tr>
                                <th scope="col" class="py-2 pr-3 text-left font-bold">Kolam</th>
                                <th scope="col" class="py-2 px-3 text-left font-bold">Pemilik (Email)</th>
                                <th scope="col" class="py-2 pl-3 text-right font-bold">Waktu</th>
                            </tr>
                        </thead>
                        <tbody class="divide-y divide-slate-100">
                            <template x-for="log in filteredLogs" :key="log.id">
                                <tr>
                                    <td class="py-2.5 pr-3 font-bold text-[#171717] whitespace-nowrap" x-text="log.pond?.name ?? '-'"></td>
                                    <td class="py-2.5 px-3 text-[#171717]/80 whitespace-nowrap" x-text="log.user?.email ?? '-'"></td>
                                    <td class="py-2.5 pl-3 text-right text-[#171717]/75 whitespace-nowrap" x-text="formatRelativeTime(log.confirmed_at)"></td>
                                </tr>
                            </template>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    </section>
</div>
@endsection

@push('scripts')
<script>
// Simpan instance Chart.js di luar Alpine agar tidak terbungkus Proxy reaktif
let dashboardDonutChart = null;

function dashboardApp() {
    return {
        stats: {
            total_ponds: 0,
            total_owners: 0,
            running_simulators: 0,
            total_treatments: 0,
            normal: 0,
            warning: 0,
            danger: 0,
            active_alerts: [],
            recent_logs: [],
        },
        isLoading: true,
        usingFallback: false,
        lastUpdated: '-',
        searchQuery: '',
        notifOpen: false,
        selectedPeriod: 'Live',
        timer: null,

        get simulatorPercent() {
            const t = Number(this.stats.total_ponds || 0);
            return t > 0 ? Math.round((Number(this.stats.running_simulators || 0) / t) * 100) : 0;
        },
        get filteredAlerts() {
            const q = this.searchQuery.trim().toLowerCase();
            if (!q) return this.stats.active_alerts;
            return this.stats.active_alerts.filter(a => {
                const pondName = (a.pond?.name || '').toLowerCase();
                const msg = (a.message || '').toLowerCase();
                return pondName.includes(q) || msg.includes(q);
            });
        },
        get filteredLogs() {
            const q = this.searchQuery.trim().toLowerCase();
            if (!q) return this.stats.recent_logs;
            return this.stats.recent_logs.filter(l => {
                const pondName = (l.pond?.name || '').toLowerCase();
                const email = (l.user?.email || '').toLowerCase();
                return pondName.includes(q) || email.includes(q);
            });
        },

        init() {
            this.initChart();
            this.fetchData();
            this.timer = setInterval(() => this.fetchData(), 3000);
        },

        async fetchData() {
            try {
                const res = await fetch('/admin/dashboard/data', {
                    headers: { 'Accept': 'application/json' }
                });
                if (!res.ok) throw new Error('HTTP ' + res.status);
                const data = await res.json();
                this.stats = {
                    total_ponds: data.total_ponds ?? 0,
                    total_owners: data.total_owners ?? 0,
                    running_simulators: data.running_simulators ?? 0,
                    total_treatments: data.total_treatments ?? 0,
                    normal: data.normal ?? 0,
                    warning: data.warning ?? 0,
                    danger: data.danger ?? 0,
                    active_alerts: Array.isArray(data.active_alerts) ? data.active_alerts : [],
                    recent_logs: Array.isArray(data.recent_logs) ? data.recent_logs : [],
                };
                this.usingFallback = false;
                this.lastUpdated = new Date().toLocaleTimeString('id-ID', {
                    hour: '2-digit', minute: '2-digit', second: '2-digit'
                });
            } catch (err) {
                this.usingFallback = true;
                if (this.isLoading) {
                    this.stats = {
                        total_ponds: 2,
                        total_owners: 1,
                        running_simulators: 2,
                        total_treatments: 0,
                        normal: 2,
                        warning: 0,
                        danger: 0,
                        active_alerts: [],
                        recent_logs: [],
                    };
                    this.lastUpdated = 'Fallback';
                }
            } finally {
                this.isLoading = false;
                this.updateChart();
            }
        },

        initChart() {
            const canvas = document.getElementById('pondStatusDonut');
            if (!canvas || typeof Chart === 'undefined') return;
            if (dashboardDonutChart) dashboardDonutChart.destroy();

            dashboardDonutChart = new Chart(canvas.getContext('2d'), {
                type: 'doughnut',
                data: {
                    labels: ['Normal', 'Waspada', 'Bahaya'],
                    datasets: [{
                        data: [0, 0, 0],
                        backgroundColor: ['#22C55E', '#EAB308', '#EF4444'],
                        borderColor: '#FFFFFF',
                        borderWidth: 3,
                        hoverOffset: 4,
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    cutout: '72%',
                    plugins: {
                        legend: { display: false },
                        tooltip: {
                            backgroundColor: '#1B2A33',
                            titleColor: '#FFFFFF',
                            bodyColor: '#FFFFFF',
                            cornerRadius: 12,
                            padding: 10,
                        }
                    }
                }
            });
        },

        updateChart() {
            if (!dashboardDonutChart) return;
            const n = Number(this.stats.normal || 0);
            const w = Number(this.stats.warning || 0);
            const d = Number(this.stats.danger || 0);
            const empty = (n + w + d) === 0;

            dashboardDonutChart.data.datasets[0].data = empty ? [1, 0, 0] : [n, w, d];
            dashboardDonutChart.data.datasets[0].backgroundColor = empty
                ? ['#DDF1F2', '#EAB308', '#EF4444']
                : ['#22C55E', '#EAB308', '#EF4444'];
            dashboardDonutChart.update('none');
        },

        formatRelativeTime(iso) {
            if (!iso) return '-';
            const date = new Date(iso);
            if (isNaN(date.getTime())) return iso;
            const diffSec = Math.max(0, Math.floor((Date.now() - date.getTime()) / 1000));
            if (diffSec < 60) return 'Baru saja';
            const diffMin = Math.floor(diffSec / 60);
            if (diffMin < 60) return `${diffMin} menit lalu`;
            const diffHr = Math.floor(diffMin / 60);
            if (diffHr < 24) return `${diffHr} jam lalu`;
            const diffDay = Math.floor(diffHr / 24);
            return `${diffDay} hari lalu`;
        }
    };
}
</script>
@endpush
