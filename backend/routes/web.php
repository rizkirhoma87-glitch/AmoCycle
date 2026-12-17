<?php
use App\Http\Controllers\Admin\{AutentikasiController, PanelController, SimulatorController};
use Illuminate\Support\Facades\Route;

Route::redirect('/', '/admin/dashboard');

Route::get('/login', [AutentikasiController::class, 'showLogin'])->name('login');
Route::post('/login', [AutentikasiController::class, 'login']);
Route::post('/logout', [AutentikasiController::class, 'logout'])->name('logout');

Route::middleware('auth')->prefix('admin')->group(function () {
    Route::get('/dashboard', [PanelController::class, 'dashboard']);
    Route::get('/dashboard/data', [PanelController::class, 'dashboardData']);

    Route::get('/simulator', [SimulatorController::class, 'index']);
    Route::get('/simulator/{pond}/state', [SimulatorController::class, 'state']);
    Route::post('/simulator/{pond}', [SimulatorController::class, 'update']);
    Route::post('/simulator/{pond}/preset', [SimulatorController::class, 'preset']);
    Route::post('/simulator/{pond}/toggle', [SimulatorController::class, 'toggle']);

    Route::get('/kolam', [PanelController::class, 'ponds']);

    Route::get('/riwayat', [PanelController::class, 'history']);
});
