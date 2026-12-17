<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        if (Schema::hasTable('riwayat_penanganan') && !Schema::hasColumn('riwayat_penanganan', 'status')) {
            Schema::table('riwayat_penanganan', function (Blueprint $table) {
                $table->enum('status', ['menunggu', 'diproses', 'selesai'])->default('diproses')->after('volume_liter');
            });
        }
    }

    public function down(): void
    {
        if (Schema::hasTable('riwayat_penanganan') && Schema::hasColumn('riwayat_penanganan', 'status')) {
            Schema::table('riwayat_penanganan', function (Blueprint $table) {
                $table->dropColumn('status');
            });
        }
    }
};
