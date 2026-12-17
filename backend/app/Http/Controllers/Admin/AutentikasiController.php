<?php
namespace App\Http\Controllers\Admin;

use App\Http\Controllers\Controller;
use Illuminate\Http\Request;
use App\Models\User;
use Illuminate\Support\Facades\Hash;
use Illuminate\Support\Facades\Auth;

class AutentikasiController extends Controller
{
    public function showLogin() { return view('auth.login'); }

    public function login(Request $r)
    {
        $r->validate(['email' => 'required|email', 'password' => 'required']);

        $user = User::where('email', strtolower(trim($r->email)))
                    ->where('role', 'admin')
                    ->first();

        $ok = $user && (
            str_starts_with($user->password, '$2y$')
                ? Hash::check($r->password, $user->password)
                : hash_equals($user->password, hash('sha256', $r->password))
        );

        if ($ok) {
            Auth::login($user, $r->boolean('remember'));
            $r->session()->regenerate();
            return redirect('/admin/dashboard');
        }

        return back()->withErrors(['email' => 'Email atau password salah / bukan admin'])->onlyInput('email');
    }

    public function logout(Request $r)
    {
        Auth::logout();
        $r->session()->invalidate();
        $r->session()->regenerateToken();
        return redirect('/login');
    }
}
