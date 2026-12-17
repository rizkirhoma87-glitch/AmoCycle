<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;

class PembacaanSensor extends Model
{
    protected $table = 'pembacaan_sensor';
    protected $guarded = [];
    public $timestamps = false;
    protected $casts = ['recorded_at' => 'datetime'];
}
