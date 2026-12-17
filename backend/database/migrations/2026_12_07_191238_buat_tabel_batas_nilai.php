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
        Schema::create('batas_nilai', function (Blueprint $table) {
            $table->id();
            $table->string('parameter', 50)->unique();
            $table->decimal('warning_at', 8, 4);
            $table->decimal('danger_at', 8, 4);
            $table->timestamps();
        });
    }

    /**
     * Reverse the migrations.
     */
    public function down(): void
    {
        Schema::dropIfExists('batas_nilai');
    }
};
