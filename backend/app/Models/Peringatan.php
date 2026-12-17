<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;

class Peringatan extends Model
{
    protected $table = 'peringatan';
    protected $guarded = [];
    protected $casts = ['resolved_at' => 'datetime'];

    public function pond()
    {
        return $this->belongsTo(Kolam::class, 'pond_id');
    }
}
