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
        Schema::create('peringatan', function (Blueprint $table) {
            $table->id();
            $table->foreignId('pond_id')->constrained('kolam', indexName: 'fk_peringatan_kolam')->cascadeOnDelete();
            $table->foreignId('reading_id')->nullable()->constrained('pembacaan_sensor', indexName: 'fk_peringatan_pembacaan_sensor')->nullOnDelete();
            $table->string('level', 20)->default('danger');
            $table->string('message');
            $table->enum('status', ['active', 'resolved'])->default('active');
            $table->timestamp('resolved_at')->nullable();
            $table->timestamps();
            $table->index(['pond_id', 'status'], 'idx_peringatan_status');
        });
    }

    /**
     * Reverse the migrations.
     */
    public function down(): void
    {
        Schema::dropIfExists('peringatan');
    }
};
