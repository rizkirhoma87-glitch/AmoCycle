<?php

namespace App\Console\Commands;

use App\Models\{BatasNilai, PembacaanSensor, Peringatan, SimulatorSensor};
use App\Services\Amonia;
use Illuminate\Console\Command;

class SimulasiSensor extends Command
{
    protected $signature = 'simulate:sensors';
    protected $description = 'Simulasi sensor IoT untuk semua kolam';

    private function step(float $cur, float $target, float $size): float
    {
        if (abs($target - $cur) <= $size) return $target;
        return $cur + ($target > $cur ? $size : -$size);
    }

    public function handle()
    {
        $limit = BatasNilai::where('parameter', 'nh3')->first();
        if (!$limit) return;

        SimulatorSensor::with('pond')->where('is_running', true)->each(function ($sim) use ($limit) {
            $sim->current_tan  = $this->step($sim->current_tan,  $sim->target_tan,  0.15);
            $sim->current_ph   = $this->step($sim->current_ph,   $sim->target_ph,   0.05);
            $sim->current_temp = $this->step($sim->current_temp, $sim->target_temp, 0.1);
            $sim->save();

            $nh3 = Amonia::nh3($sim->current_tan, $sim->current_ph, $sim->current_temp);

            $reading = PembacaanSensor::create([
                'pond_id' => $sim->pond_id,
                'tan' => $sim->current_tan,
                'nh3' => $nh3,
                'ph' => $sim->current_ph,
                'temperature' => $sim->current_temp,
            ]);

            $status = $nh3 >= $limit->danger_at ? 'danger' : ($nh3 >= $limit->warning_at ? 'warning' : 'normal');
            $sim->pond->update(['status' => $status]);

            // Alert hanya dibuat jika TARGET memang berbahaya. Ini mencegah alert baru
            // muncul saat nilai sedang turun perlahan setelah pemilik mengonfirmasi.
            $targetNh3 = Amonia::nh3($sim->target_tan, $sim->target_ph, $sim->target_temp);

            if ($status === 'danger' && $targetNh3 >= $limit->danger_at
                && !Peringatan::where('pond_id', $sim->pond_id)->where('status', 'active')->exists()) {
                Peringatan::create([
                    'pond_id' => $sim->pond_id,
                    'reading_id' => $reading->id,
                    'message' => "Amonia kolam {$sim->pond->name} tinggi! Segera lakukan penanganan.",
                ]);
                // TODO (opsional): kirim push FCM ke pemilik kolam
            }
        });
    }
}
