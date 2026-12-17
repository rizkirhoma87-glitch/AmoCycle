<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        if (Schema::hasTable('riwayat_penanganan') && Schema::hasColumn('riwayat_penanganan', 'storage_tank_id')) {
            Schema::table('riwayat_penanganan', function (Blueprint $table) {
                $table->dropForeign('fk_riwayat_penanganan_tangki');
                $table->dropColumn('storage_tank_id');
            });
        }

        Schema::dropIfExists('tangki');
    }

    public function down(): void
    {
        // Tidak memulihkan tabel tangki yang sudah dihapus
    }
};
