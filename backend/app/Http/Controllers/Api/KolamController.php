<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\{BatasNilai, Kolam};
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;

class KolamController extends Controller
{
    private function own(Request $r, Kolam $pond): void
    {
        abort_unless($r->user()->role === 'admin' || $pond->user_id === $r->user()->id, 403);
    }

    /**
     * Mengambil daftar kolam milik pengguna (atau semua kolam untuk admin).
     */
    public function index(Request $r): JsonResponse
    {
        $query = $r->user()->role === 'admin'
            ? Kolam::query()
            : $r->user()->ponds();

        $nh3Limit = BatasNilai::where('parameter', 'nh3')->first();
        $ponds = $query->with('latestReading')->latest()->get();

        // Sertakan ambang batas NH3 resmi pada setiap ringkasan kolam agar dashboard mobile konsisten dengan database.
        $ponds->each(function (Kolam $pond) use ($nh3Limit): void {
            $pond->setAttribute('nh3_warning_at', $nh3Limit ? (float) $nh3Limit->warning_at : null);
            $pond->setAttribute('nh3_danger_at', $nh3Limit ? (float) $nh3Limit->danger_at : null);
        });

        return response()->json($ponds);
    }

    /**
     * Menambahkan kolam baru beserta simulator sensor default.
     */
    public function store(Request $r): JsonResponse
    {
        $data = $r->validate([
            'name' => 'required|string|max:255',
            'area_m2' => 'required|numeric|min:1',
            'seed_count' => 'required|integer|min:1',
        ]);

        $pond = DB::transaction(function () use ($r, $data) {
            $pond = $r->user()->ponds()->create($data);
            $pond->simulator()->create([]);

            return $pond->fresh();
        });

        return response()->json($pond, 201);
    }

    /**
     * Menampilkan detail satu kolam.
     */
    public function show(Request $r, Kolam $pond): JsonResponse
    {
        $this->own($r, $pond);

        return response()->json($pond);
    }

    /**
     * Memperbarui data kolam.
     */
    public function update(Request $r, Kolam $pond): JsonResponse
    {
        $this->own($r, $pond);
        $data = $r->validate([
            'name' => 'sometimes|required|string|max:255',
            'area_m2' => 'sometimes|required|numeric|min:1',
            'seed_count' => 'sometimes|required|integer|min:1',
        ]);

        $pond->update($data);

        return response()->json($pond->fresh());
    }

    /**
     * Menghapus kolam beserta data sensor dan peringatan terkait.
     */
    public function destroy(Request $r, Kolam $pond): JsonResponse
    {
        $this->own($r, $pond);
        $pond->delete();

        return response()->json(['message' => 'Kolam dihapus']);
    }

    /**
     * Mengambil kondisi realtime sensor, peringatan aktif, dan batas nilai kolam.
     */
    public function realtime(Request $r, Kolam $pond): JsonResponse
    {
        $this->own($r, $pond);

        return response()->json([
            'pond' => $pond->only('id', 'name', 'area_m2', 'seed_count', 'status'),
            'reading' => $pond->readings()->latest('recorded_at')->latest('id')->first(),
            'active_alert' => $pond->alerts()->where('status', 'active')->latest()->first(),
            'thresholds' => BatasNilai::all()->keyBy('parameter'),
        ]);
    }

    /**
     * Mengambil 50 pembacaan sensor terakhir kolam secara kronologis.
     */
    public function history(Request $r, Kolam $pond): JsonResponse
    {
        $this->own($r, $pond);

        return response()->json(
            $pond->readings()->latest('id')->limit(50)->get()->reverse()->values()
        );
    }
}
