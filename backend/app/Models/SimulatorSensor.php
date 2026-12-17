<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;

class SimulatorSensor extends Model
{
    protected $table = 'simulator_sensor';
    protected $guarded = [];
    protected $casts = ['is_running' => 'boolean'];
    public function pond() { return $this->belongsTo(Kolam::class, 'pond_id'); }
}
