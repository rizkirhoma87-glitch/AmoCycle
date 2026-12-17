<?php
namespace App\Http\Controllers\Admin;

use App\Http\Controllers\Controller;
use App\Models\{BatasNilai, Kolam};
use Illuminate\Http\Request;

class SimulatorController extends Controller
{
    private const PRESETS = [
        'normal'  => ['tan' => 0.5, 'ph' => 7.5, 'temp' => 28],
        'warning' => ['tan' => 1.0, 'ph' => 7.6, 'temp' => 28],
        'danger'  => ['tan' => 3.5, 'ph' => 8.4, 'temp' => 31],
    ];

    public function index()
    {
        return view('admin.simulator', ['ponds' => Kolam::with('user')->get()]);
    }

    private function ensureSimulator(Kolam $pond): \App\Models\SimulatorSensor
    {
        return $pond->simulator()->firstOrCreate([]);
    }

    public function state(Kolam $pond)
    {
        $sim = $this->ensureSimulator($pond);
        return [
            'tan_pct'  => round($sim->target_tan / 5 * 100, 1),
            'ph_pct'   => round(($sim->target_ph - 6.5) / 2.5 * 100, 1),
            'temp_pct' => round(($sim->target_temp - 24) / 10 * 100, 1),
            'is_running' => $sim->is_running,
            'status' => $pond->status,
            'reading' => $pond->readings()->latest('id')->first(),
            'active_alert' => $pond->alerts()->where('status', 'active')->latest()->first(),
            'thresholds' => BatasNilai::all()->keyBy('parameter'),
            'history' => $pond->readings()->latest('id')->limit(50)->get()->reverse()->values(),
        ];
    }

    public function update(Request $r, Kolam $pond)
    {
        $r->validate([
            'tan_pct'  => 'required|numeric|between:0,100',
            'ph_pct'   => 'required|numeric|between:0,100',
            'temp_pct' => 'required|numeric|between:0,100',
        ]);

        $this->ensureSimulator($pond)->update([
            'target_tan'  => round($r->tan_pct / 100 * 5, 3),
            'target_ph'   => round(6.5 + $r->ph_pct / 100 * 2.5, 2),
            'target_temp' => round(24 + $r->temp_pct / 100 * 10, 2),
        ]);
        return ['ok' => true];
    }

    public function preset(Request $r, Kolam $pond)
    {
        $r->validate(['preset' => 'required|in:normal,warning,danger']);
        $p = self::PRESETS[$r->preset];
        $this->ensureSimulator($pond)->update([
            'target_tan' => $p['tan'], 'target_ph' => $p['ph'], 'target_temp' => $p['temp'],
        ]);
        return $this->state($pond->fresh());
    }

    public function toggle(Kolam $pond)
    {
        $sim = $this->ensureSimulator($pond);
        $sim->update(['is_running' => !$sim->is_running]);
        return ['is_running' => $sim->is_running];
    }
}
