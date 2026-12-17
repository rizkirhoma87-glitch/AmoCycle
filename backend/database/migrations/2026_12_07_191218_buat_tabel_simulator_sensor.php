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
        Schema::create('simulator_sensor', function (Blueprint $table) {
            $table->id();
            $table->foreignId('pond_id')->unique()->constrained('kolam', indexName: 'fk_simulator_sensor_kolam')->cascadeOnDelete();
            $table->decimal('current_tan', 8, 3)->default(0.5);
            $table->decimal('current_ph', 4, 2)->default(7.5);
            $table->decimal('current_temp', 5, 2)->default(28);
            $table->decimal('target_tan', 8, 3)->default(0.5);
            $table->decimal('target_ph', 4, 2)->default(7.5);
            $table->decimal('target_temp', 5, 2)->default(28);
            $table->boolean('is_running')->default(true);
            $table->timestamps();
        });
    }

    /**
     * Reverse the migrations.
     */
    public function down(): void
    {
        Schema::dropIfExists('simulator_sensor');
    }
};
