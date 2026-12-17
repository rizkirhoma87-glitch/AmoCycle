<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\User;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\File;
use Illuminate\Support\Facades\Hash;
use Illuminate\Support\Str;
use Laravel\Sanctum\PersonalAccessToken;

class AutentikasiController extends Controller
{
    /**
     * Registrasi akun pemilik tambak baru dan menghasilkan Sanctum Bearer token.
     */
    public function register(Request $r): JsonResponse
    {
        if ($r->has('email') && is_string($r->input('email'))) {
            $r->merge(['email' => strtolower(trim($r->input('email')))]);
        }

        $data = $r->validate([
            'name' => 'required|string|max:100',
            'email' => 'required|email|max:100|unique:users,email',
            'phone' => 'nullable|string|max:30',
            'password' => 'required|string|min:6',
        ]);

        $phone = isset($data['phone']) ? trim($data['phone']) : null;

        $user = User::create([
            'name' => trim($data['name']),
            'email' => $data['email'],
            'phone' => $phone === '' ? null : $phone,
            'password' => Hash::make($data['password']),
            'role' => 'owner',
        ]);

        return response()->json([
            'token' => $user->createToken('mobile')->plainTextToken,
            'user' => $user->only('id', 'name', 'email', 'phone', 'avatar', 'role'),
        ], 201);
    }

    /**
     * Login pengguna dan mengembalikan Sanctum Bearer token.
     */
    public function login(Request $r): JsonResponse
    {
        $data = $r->validate([
            'email' => 'required|email',
            'password' => 'required|string',
        ]);

        $user = User::where('email', strtolower(trim($data['email'])))->first();

        $ok = $user && (
            str_starts_with($user->password, '$2y$')
                ? Hash::check($data['password'], $user->password)
                : hash_equals($user->password, hash('sha256', $data['password']))
        );

        if (!$ok) {
            return response()->json(['message' => 'Email atau password salah'], 401);
        }

        return response()->json([
            'token' => $user->createToken('mobile')->plainTextToken,
            'user' => $user->only('id', 'name', 'email', 'phone', 'avatar', 'role'),
        ]);
    }

    /**
     * Mengambil profil pengguna yang sedang terautentikasi.
     */
    public function me(Request $r): JsonResponse
    {
        return response()->json($r->user()->only('id', 'name', 'email', 'phone', 'avatar', 'role', 'created_at'));
    }

    /**
     * Logout pengguna dan mencabut Bearer token yang sedang aktif.
     */
    public function logout(Request $r): JsonResponse
    {
        $token = $r->user()->currentAccessToken();

        if ($token instanceof PersonalAccessToken) {
            $token->delete();
        }

        return response()->json(['message' => 'Logout berhasil']);
    }

    /**
     * Memperbarui nama, email, atau kata sandi pengguna yang sedang login.
     */
    public function updateProfile(Request $r): JsonResponse
    {
        $user = $r->user();

        if ($r->has('email') && is_string($r->input('email'))) {
            $r->merge(['email' => strtolower(trim($r->input('email')))]);
        }

        $data = $r->validate([
            'name' => 'sometimes|required|string|max:100',
            'email' => 'sometimes|required|email|max:100|unique:users,email,' . $user->id,
            'phone' => 'sometimes|nullable|string|max:30',
            'password' => 'sometimes|nullable|string|min:6',
        ]);

        if (isset($data['name'])) {
            $data['name'] = trim($data['name']);
        }

        if (array_key_exists('phone', $data)) {
            $trimmedPhone = is_string($data['phone']) ? trim($data['phone']) : null;
            $data['phone'] = ($trimmedPhone === null || $trimmedPhone === '') ? null : $trimmedPhone;
        }

        if (!empty($data['password'])) {
            $data['password'] = Hash::make($data['password']);
        } else {
            unset($data['password']);
        }

        $user->update($data);

        return response()->json([
            'message' => 'Profil berhasil diperbarui',
            'user' => $user->fresh()->only('id', 'name', 'email', 'phone', 'avatar', 'role'),
        ]);
    }

    /**
     * Mengunggah dan memperbarui foto profil pengguna yang sedang login.
     */
    public function updateAvatar(Request $r): JsonResponse
    {
        $r->validate([
            'avatar' => 'required|image|mimes:jpg,jpeg,png,webp|max:2048',
        ]);

        $user = $r->user();
        $dir = public_path('uploads/avatars');
        if (!File::exists($dir)) {
            File::makeDirectory($dir, 0755, true);
        }

        if ($user->avatar && File::exists(public_path($user->avatar))) {
            File::delete(public_path($user->avatar));
        }

        $file = $r->file('avatar');
        $ext = strtolower($file->getClientOriginalExtension() ?: 'jpg');
        $filename = 'avatar_' . $user->id . '_' . Str::random(10) . '.' . $ext;
        $file->move($dir, $filename);

        $user->update(['avatar' => 'uploads/avatars/' . $filename]);

        return response()->json([
            'message' => 'Foto profil berhasil diperbarui',
            'user' => $user->fresh()->only('id', 'name', 'email', 'phone', 'avatar', 'role'),
        ]);
    }

    /**
     * Menghapus foto profil pengguna sehingga kembali ke avatar inisial.
     */
    public function deleteAvatar(Request $r): JsonResponse
    {
        $user = $r->user();
        if ($user->avatar && File::exists(public_path($user->avatar))) {
            File::delete(public_path($user->avatar));
        }
        $user->update(['avatar' => null]);

        return response()->json([
            'message' => 'Foto profil dihapus',
            'user' => $user->fresh()->only('id', 'name', 'email', 'phone', 'avatar', 'role'),
        ]);
    }
}
