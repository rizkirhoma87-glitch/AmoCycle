@extends('layouts.utama')

@section('title', 'Kolam')

@section('content')
<div class="space-y-5">

    {{-- Header Halaman (Read-Only Monitoring dari Aplikasi Mobile) --}}
    <section class="rounded-3xl bg-white border border-slate-200/80 p-5 sm:p-6 shadow-[0_6px_24px_rgba(20,70,111,0.04)] flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
            <h1 class="text-xl sm:text-2xl font-extrabold text-[#171717]">Data Kolam Tambak</h1>
            <p class="text-xs sm:text-sm text-[#171717]/75 mt-1">
                Daftar seluruh kolam dari semua pemilik tambak yang didaftarkan melalui aplikasi mobile.
            </p>
        </div>

        <span class="self-start sm:self-auto rounded-full bg-brand-50 border border-brand-200 px-4 py-1.5 text-xs font-bold text-[#171717]">
            Total {{ $ponds->count() }} kolam terdaftar
        </span>
    </section>

    {{-- Tabel Kolam dalam Kartu Putih --}}
    <section class="rounded-3xl bg-white border border-slate-200/80 shadow-[0_6px_24px_rgba(20,70,111,0.04)] overflow-hidden">
        <div class="overflow-x-auto">
            <table class="min-w-full divide-y divide-slate-200 text-sm">
                <thead class="bg-brand-50 text-[#171717] text-xs uppercase tracking-wider">
                    <tr>
                        <th scope="col" class="px-6 py-4 text-left font-extrabold">Nama Kolam</th>
                        <th scope="col" class="px-6 py-4 text-left font-extrabold">Pemilik (Email)</th>
                        <th scope="col" class="px-6 py-4 text-right font-extrabold">Luas (m&sup2;)</th>
                        <th scope="col" class="px-6 py-4 text-right font-extrabold">Jumlah Bibit</th>
                        <th scope="col" class="px-6 py-4 text-center font-extrabold">Status</th>
                        <th scope="col" class="px-6 py-4 text-right font-extrabold">Simulasi</th>
                    </tr>
                </thead>
                <tbody class="divide-y divide-slate-100 bg-white">
                    @forelse ($ponds as $pond)
                        @php
                            $statusMap = [
                                'normal'  => ['label' => 'Normal',  'class' => 'bg-green-100 text-green-800 border-green-300'],
                                'warning' => ['label' => 'Waspada', 'class' => 'bg-yellow-100 text-yellow-900 border-yellow-300'],
                                'danger'  => ['label' => 'Bahaya',  'class' => 'bg-red-100 text-red-800 border-red-300'],
                            ];
                            $st = $statusMap[$pond->status] ?? $statusMap['normal'];
                        @endphp
                        <tr class="hover:bg-brand-50/50 transition duration-200">
                            <td class="px-6 py-4 font-bold text-[#171717] whitespace-nowrap">{{ $pond->name }}</td>
                            <td class="px-6 py-4 text-[#171717]/80 whitespace-nowrap">{{ $pond->user->email ?? '-' }}</td>
                            <td class="px-6 py-4 text-right font-semibold text-[#171717] whitespace-nowrap">
                                {{ number_format((float) $pond->area_m2, 1, ',', '.') }} m&sup2;
                            </td>
                            <td class="px-6 py-4 text-right font-semibold text-[#171717] whitespace-nowrap">
                                {{ number_format((int) $pond->seed_count, 0, ',', '.') }} ekor
                            </td>
                            <td class="px-6 py-4 text-center whitespace-nowrap">
                                <span class="inline-flex items-center rounded-full border px-3 py-1 text-xs font-extrabold {{ $st['class'] }}">
                                    {{ $st['label'] }}
                                </span>
                            </td>
                            <td class="px-6 py-4 text-right whitespace-nowrap">
                                <a href="/admin/simulator"
                                   class="min-h-[36px] inline-flex items-center rounded-xl bg-[#6FBDAC] hover:bg-[#5AA998] text-white px-3.5 py-1.5 text-xs font-bold transition duration-200">
                                    Uji di Simulator
                                </a>
                            </td>
                        </tr>
                    @empty
                        <tr>
                            <td colspan="6" class="px-6 py-12 text-center">
                                <p class="text-sm font-bold text-[#171717]">Belum ada kolam terdaftar</p>
                                <p class="text-xs text-[#171717]/75 mt-1">
                                    Data kolam akan muncul otomatis setelah pemilik tambak menambahkannya dari aplikasi mobile.
                                </p>
                            </td>
                        </tr>
                    @endforelse
                </tbody>
            </table>
        </div>
    </section>
</div>
@endsection
