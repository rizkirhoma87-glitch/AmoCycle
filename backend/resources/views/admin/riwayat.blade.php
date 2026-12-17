@extends('layouts.utama')

@section('title', 'Riwayat Penanganan')

@section('content')
<div class="space-y-5">

    {{-- Header --}}
    <section class="rounded-3xl bg-white border border-slate-200/80 p-5 sm:p-6 shadow-[0_6px_24px_rgba(20,70,111,0.04)] flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
            <h1 class="text-xl sm:text-2xl font-extrabold text-[#171717]">Riwayat Penanganan</h1>
            <p class="text-xs sm:text-sm text-[#171717]/75 mt-1">
                Catatan konfirmasi penanganan kadar amonia tinggi pada kolam tambak dari aplikasi mobile.
            </p>
        </div>

        <span class="self-start sm:self-auto rounded-full bg-brand-50 border border-brand-200 px-4 py-1.5 text-xs font-bold text-[#171717]">
            Total {{ method_exists($logs, 'total') ? $logs->total() : $logs->count() }} catatan
        </span>
    </section>

    {{-- Tabel Riwayat dalam Kartu Putih --}}
    <section class="rounded-3xl bg-white border border-slate-200/80 shadow-[0_6px_24px_rgba(20,70,111,0.04)] overflow-hidden">
        <div class="overflow-x-auto">
            <table class="min-w-full divide-y divide-slate-200 text-sm">
                <thead class="bg-brand-50 text-[#171717] text-xs uppercase tracking-wider">
                    <tr>
                        <th scope="col" class="px-6 py-4 text-left font-extrabold">Waktu</th>
                        <th scope="col" class="px-6 py-4 text-left font-extrabold">Kolam</th>
                        <th scope="col" class="px-6 py-4 text-right font-extrabold">Volume (Liter)</th>
                        <th scope="col" class="px-6 py-4 text-center font-extrabold">Status Pengolahan</th>
                        <th scope="col" class="px-6 py-4 text-left font-extrabold">Dikonfirmasi Oleh</th>
                    </tr>
                </thead>
                <tbody class="divide-y divide-slate-100 bg-white">
                    @forelse ($logs as $log)
                        <tr class="hover:bg-brand-50/50 transition duration-200">
                            <td class="px-6 py-4 text-[#171717]/80 whitespace-nowrap font-semibold">
                                @if ($log->confirmed_at)
                                    {{ \Carbon\Carbon::parse($log->confirmed_at)->format('d M Y, H:i') }}
                                @else
                                    -
                                @endif
                            </td>
                            <td class="px-6 py-4 font-bold text-[#171717] whitespace-nowrap">
                                {{ $log->pond->name ?? '-' }}
                            </td>
                            <td class="px-6 py-4 text-right font-extrabold text-[#171717] whitespace-nowrap">
                                {{ $log->volume_liter !== null ? number_format((float) $log->volume_liter, 1, ',', '.') . ' Liter' : '-' }}
                            </td>
                            <td class="px-6 py-4 text-center whitespace-nowrap">
                                @php
                                    $statusLog = $log->status ?? 'diproses';
                                    $badgeLog = match ($statusLog) {
                                        'selesai' => 'bg-green-100 text-green-800 border-green-300',
                                        'menunggu' => 'bg-yellow-100 text-yellow-900 border-yellow-300',
                                        default => 'bg-brand-100 text-[#171717] border-brand-200',
                                    };
                                @endphp
                                <span class="inline-flex items-center rounded-full border px-3 py-1 text-xs font-bold capitalize {{ $badgeLog }}">
                                    {{ $statusLog }}
                                </span>
                            </td>
                            <td class="px-6 py-4 text-[#171717]/80 whitespace-nowrap">
                                {{ $log->user->email ?? '-' }}
                            </td>
                        </tr>
                    @empty
                        <tr>
                            <td colspan="5" class="px-6 py-12 text-center">
                                <p class="text-sm font-bold text-[#171717]">Belum ada riwayat penanganan</p>
                                <p class="text-xs text-[#171717]/75 mt-1">
                                    Catatan akan muncul setelah pemilik kolam mengonfirmasi penanganan amonia melalui aplikasi mobile.
                                </p>
                            </td>
                        </tr>
                    @endforelse
                </tbody>
            </table>
        </div>

        @if (method_exists($logs, 'hasPages') && $logs->hasPages())
            <div class="px-6 py-4 border-t border-slate-100 bg-brand-50/40">
                {{ $logs->links() }}
            </div>
        @endif
    </section>
</div>
@endsection
