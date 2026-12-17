<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;

class Kolam extends Model
{
    protected $table = 'kolam';
    protected $guarded = [];
    public function user()      { return $this->belongsTo(User::class); }
    public function simulator() { return $this->hasOne(SimulatorSensor::class, 'pond_id'); }
    public function readings()      { return $this->hasMany(PembacaanSensor::class, 'pond_id'); }
    public function latestReading() { return $this->hasOne(PembacaanSensor::class, 'pond_id')->latestOfMany('id'); }
    public function alerts()        { return $this->hasMany(Peringatan::class, 'pond_id'); }
}
