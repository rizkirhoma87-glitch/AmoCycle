<?php
namespace Database\Seeders;

use App\Models\{BatasNilai, User};
use Illuminate\Database\Seeder;
use Illuminate\Support\Facades\Hash;

class DatabaseSeeder extends Seeder
{
    public function run(): void
    {
        User::firstOrCreate(
            ['email' => 'admin@amocycle.test'],
            [
                'name' => 'Admin',
                'password' => Hash::make('password'),
                'role' => 'admin',
            ]
        );

        User::firstOrCreate(
            ['email' => 'owner@amocycle.test'],
            [
                'name' => 'Pemilik Tambak',
                'phone' => '+6281234567890',
                'password' => Hash::make('password'),
                'role' => 'owner',
            ]
        );

        BatasNilai::firstOrCreate(
            ['parameter' => 'nh3'],
            ['warning_at' => 0.02, 'danger_at' => 0.05]
        );
        BatasNilai::firstOrCreate(
            ['parameter' => 'tan'],
            ['warning_at' => 1.0, 'danger_at' => 3.0]
        );
    }
}
