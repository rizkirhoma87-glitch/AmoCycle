<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    /**
     * Run the migrations.
     */
    public function up(): void
    {
        Schema::create('riwayat_penanganan', function (Blueprint $table) {
            $table->id();
            $table->foreignId('alert_id')->constrained('peringatan', indexName: 'fk_riwayat_penanganan_peringatan')->cascadeOnDelete();
            $table->foreignId('pond_id')->constrained('kolam', indexName: 'fk_riwayat_penanganan_kolam')->cascadeOnDelete();
            $table->decimal('volume_liter', 10, 2)->nullable();
            $table->enum('status', ['menunggu', 'diproses', 'selesai'])->default('diproses');
            $table->foreignId('confirmed_by')->constrained('users', indexName: 'fk_riwayat_penanganan_users');
            $table->timestamp('confirmed_at');
            $table->timestamps();
        });
    }

    /**
     * Reverse the migrations.
     */
    public function down(): void
    {
        Schema::dropIfExists('riwayat_penanganan');
    }
};
