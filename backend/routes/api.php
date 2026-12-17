<?php

use App\Http\Controllers\Api\{AutentikasiController, KolamController, PeringatanController};
use Illuminate\Support\Facades\Route;

Route::post('/register', [AutentikasiController::class, 'register']);
Route::post('/login', [AutentikasiController::class, 'login']);

Route::middleware('auth:sanctum')->group(function () {
    Route::post('/logout', [AutentikasiController::class, 'logout']);
    Route::get('/me', [AutentikasiController::class, 'me']);
    Route::put('/profile', [AutentikasiController::class, 'updateProfile']);
    Route::post('/profile/avatar', [AutentikasiController::class, 'updateAvatar']);
    Route::delete('/profile/avatar', [AutentikasiController::class, 'deleteAvatar']);

    Route::get('/ponds', [KolamController::class, 'index']);
    Route::post('/ponds', [KolamController::class, 'store']);
    Route::get('/ponds/{pond}', [KolamController::class, 'show']);
    Route::put('/ponds/{pond}', [KolamController::class, 'update']);
    Route::delete('/ponds/{pond}', [KolamController::class, 'destroy']);
    Route::get('/ponds/{pond}/realtime', [KolamController::class, 'realtime']);
    Route::get('/ponds/{pond}/history', [KolamController::class, 'history']);

    Route::get('/alerts', [PeringatanController::class, 'index']);
    Route::post('/alerts/{alert}/confirm', [PeringatanController::class, 'confirm']);
    Route::put('/alerts/{alert}', [PeringatanController::class, 'updateStatus']);
    Route::post('/device-token', [PeringatanController::class, 'saveToken']);

    Route::get('/treatment-logs', [PeringatanController::class, 'treatmentLogs']);
    Route::put('/treatment-logs/{log}/status', [PeringatanController::class, 'updateTreatmentStatus']);
});
