<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;

class RiwayatPenanganan extends Model
{
    protected $table = 'riwayat_penanganan';
    protected $guarded = [];
    protected $casts = ['confirmed_at' => 'datetime'];

    public function pond()
    {
        return $this->belongsTo(Kolam::class, 'pond_id');
    }

    public function user()
    {
        return $this->belongsTo(User::class, 'confirmed_by');
    }
}
