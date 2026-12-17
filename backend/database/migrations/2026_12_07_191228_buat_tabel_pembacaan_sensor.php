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
        Schema::create('pembacaan_sensor', function (Blueprint $table) {
            $table->id();
            $table->foreignId('pond_id')->constrained('kolam', indexName: 'fk_pembacaan_sensor_kolam')->cascadeOnDelete();
            $table->decimal('tan', 8, 3);
            $table->decimal('nh3', 8, 4);
            $table->decimal('ph', 4, 2);
            $table->decimal('temperature', 5, 2);
            $table->timestamp('recorded_at')->useCurrent();
            $table->index(['pond_id', 'recorded_at'], 'idx_pembacaan_sensor_waktu');
        });
        
    }

    /**
     * Reverse the migrations.
     */
    public function down(): void
    {
        Schema::dropIfExists('pembacaan_sensor');
    }
};
