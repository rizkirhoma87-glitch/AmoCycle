<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\{Peringatan, RiwayatPenanganan, TokenPerangkat};
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;

class PeringatanController extends Controller
{
    /**
     * Mengambil daftar peringatan amonia untuk kolam milik pengguna (atau semua untuk admin).
     */
    public function index(Request $r): JsonResponse
    {
        $query = Peringatan::with('pond:id,name')->latest()->limit(50);

        if ($r->user()->role !== 'admin') {
            $ids = $r->user()->ponds()->pluck('id');
            $query->whereIn('pond_id', $ids);
        }

        return response()->json($query->get());
    }

    /**
     * Mengonfirmasi penanganan amonia kolam oleh pemilik dan membuat riwayat penanganan.
     */
    public function confirm(Request $r, Peringatan $alert): JsonResponse
    {
        abort_unless($r->user()->role === 'admin' || $alert->pond->user_id === $r->user()->id, 403);

        if ($alert->status === 'resolved') {
            return response()->json(['message' => 'Peringatan sudah selesai'], 422);
        }

        $data = $r->validate([
            'volume_liter' => 'nullable|numeric|min:0',
        ]);

        $log = DB::transaction(function () use ($r, $alert, $data) {
            $log = RiwayatPenanganan::create([
                'alert_id' => $alert->id,
                'pond_id' => $alert->pond_id,
                'volume_liter' => $data['volume_liter'] ?? null,
                'status' => 'diproses',
                'confirmed_by' => $r->user()->id,
                'confirmed_at' => now(),
            ]);

            $alert->update(['status' => 'resolved', 'resolved_at' => now()]);

            // Target dikembalikan normal agar nilai sensor turun bertahap di simulator
            $alert->pond->simulator?->update([
                'target_tan' => 0.5,
                'target_ph' => 7.5,
                'target_temp' => 28,
            ]);

            return $log->fresh();
        });

        return response()->json([
            'message' => 'Penanganan amonia dikonfirmasi. Kolam kembali normal.',
            'alert' => $alert->fresh(),
            'treatment_log' => $log,
        ]);
    }

    /**
     * Menyimpan atau memperbarui token perangkat FCM milik pengguna.
     */
    public function saveToken(Request $r): JsonResponse
    {
        $data = $r->validate(['token' => 'required|string|max:255']);
        TokenPerangkat::updateOrCreate(
            ['token' => $data['token']],
            ['user_id' => $r->user()->id]
        );

        return response()->json([
            'ok' => true,
            'message' => 'Token perangkat tersimpan',
        ]);
    }

    /**
     * Memperbarui status peringatan (active atau resolved).
     */
    public function updateStatus(Request $r, Peringatan $alert): JsonResponse
    {
        abort_unless($r->user()->role === 'admin' || $alert->pond->user_id === $r->user()->id, 403);
        $data = $r->validate([
            'status' => 'required|in:active,resolved',
        ]);

        $alert->update([
            'status' => $data['status'],
            'resolved_at' => $data['status'] === 'resolved' ? now() : null,
        ]);

        return response()->json([
            'message' => 'Status peringatan diperbarui',
            'alert' => $alert->fresh(),
        ]);
    }

    /**
     * Mengambil riwayat penanganan amonia untuk kolam milik pengguna (atau semua untuk admin).
     */
    public function treatmentLogs(Request $r): JsonResponse
    {
        $query = RiwayatPenanganan::with('pond:id,name')
            ->latest('confirmed_at')
            ->limit(50);

        if ($r->user()->role !== 'admin') {
            $ids = $r->user()->ponds()->pluck('id');
            $query->whereIn('pond_id', $ids);
        }

        return response()->json($query->get());
    }

    /**
     * Memperbarui status pengolahan pupuk organik pada riwayat penanganan.
     */
    public function updateTreatmentStatus(Request $r, RiwayatPenanganan $log): JsonResponse
    {
        abort_unless($r->user()->role === 'admin' || $log->pond->user_id === $r->user()->id, 403);
        $data = $r->validate([
            'status' => 'required|in:menunggu,diproses,selesai',
            'volume_liter' => 'sometimes|nullable|numeric|min:0',
        ]);

        $log->update($data);

        return response()->json([
            'message' => 'Status pengolahan diperbarui',
            'log' => $log->fresh(),
        ]);
    }
}
