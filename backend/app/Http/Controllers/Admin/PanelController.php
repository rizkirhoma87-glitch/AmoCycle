<?php
namespace App\Http\Controllers\Admin;

use App\Http\Controllers\Controller;
use App\Models\{Kolam, Peringatan, RiwayatPenanganan, SimulatorSensor, User};

class PanelController extends Controller
{
    public function dashboard() { return view('admin.dashboard'); }

    public function dashboardData()
    {
        return [
            'total_ponds' => Kolam::count(),
            'total_owners' => User::where('role', 'owner')->count(),
            'running_simulators' => SimulatorSensor::where('is_running', true)->count(),
            'total_treatments' => RiwayatPenanganan::count(),
            'normal'  => Kolam::where('status', 'normal')->count(),
            'warning' => Kolam::where('status', 'warning')->count(),
            'danger'  => Kolam::where('status', 'danger')->count(),
            'active_alerts' => Peringatan::with('pond:id,name')->where('status', 'active')->latest()->get(),
            'recent_logs' => RiwayatPenanganan::with(['pond:id,name', 'user:id,email'])->latest('confirmed_at')->limit(5)->get(),
        ];
    }

    // ---- Kolam (hanya pantau data yang ditambahkan pemilik dari mobile)
    public function ponds()
    {
        return view('admin.kolam', ['ponds' => Kolam::with('user')->latest()->get()]);
    }

    // ---- Riwayat
    public function history()
    {
        return view('admin.riwayat', [
            'logs' => RiwayatPenanganan::with(['pond', 'user'])->latest('confirmed_at')->paginate(20),
        ]);
    }
}
