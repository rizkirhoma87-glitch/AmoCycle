<?php

namespace Tests\Feature;

use App\Models\{BatasNilai, Kolam, PembacaanSensor, Peringatan, User};
use App\Services\Amonia;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Http\UploadedFile;
use Illuminate\Support\Facades\File;
use Illuminate\Support\Facades\Hash;
use Tests\TestCase;

class SimulatorAndPhoneTest extends TestCase
{
    use RefreshDatabase;

    public function test_register_and_update_profile_persist_phone_number(): void
    {
        $register = $this->post('/api/register', [
            'name' => 'Pak Hendra',
            'email' => 'hendra@example.test',
            'phone' => ' +628123456789 ',
            'password' => 'rahasia123',
        ]);

        $register->assertStatus(201)
            ->assertJsonPath('user.phone', '+628123456789');

        $token = $register->json('token');

        $this->withToken($token)
            ->get('/api/me')
            ->assertStatus(200)
            ->assertJsonPath('phone', '+628123456789');

        $this->withToken($token)
            ->put('/api/profile', [
                'phone' => '08199887766',
            ])
            ->assertStatus(200)
            ->assertJsonPath('user.phone', '08199887766');

        $this->assertDatabaseHas('users', [
            'email' => 'hendra@example.test',
            'phone' => '08199887766',
        ]);
    }

    public function test_ponds_index_includes_latest_reading_and_nh3_thresholds(): void
    {
        $owner = User::create([
            'name' => 'Owner Uji',
            'email' => 'owner.uji@example.test',
            'password' => Hash::make('secret123'),
            'role' => 'owner',
        ]);
        $token = $owner->createToken('mobile')->plainTextToken;

        BatasNilai::create(['parameter' => 'nh3', 'warning_at' => 0.02, 'danger_at' => 0.05]);

        $pond = Kolam::create([
            'user_id' => $owner->id,
            'name' => 'Kolam Udang 1',
            'area_m2' => 200,
            'seed_count' => 10000,
            'status' => 'normal',
        ]);

        PembacaanSensor::create([
            'pond_id' => $pond->id,
            'tan' => 0.5,
            'nh3' => 0.0108,
            'ph' => 7.5,
            'temperature' => 28.0,
            'recorded_at' => now(),
        ]);

        $res = $this->withToken($token)->get('/api/ponds');
        $res->assertStatus(200)
            ->assertJsonCount(1)
            ->assertJsonPath('0.id', $pond->id)
            ->assertJsonPath('0.latest_reading.pond_id', $pond->id)
            ->assertJsonPath('0.nh3_warning_at', 0.02)
            ->assertJsonPath('0.nh3_danger_at', 0.05);
    }

    public function test_amonia_formula_and_simulator_command_update_status_and_alert(): void
    {
        $nh3Normal = Amonia::nh3(0.5, 7.5, 28.0);
        $this->assertEqualsWithDelta(0.0108, $nh3Normal, 0.0002);

        $nh3Danger = Amonia::nh3(3.5, 8.4, 31.0);
        $this->assertGreaterThan(0.05, $nh3Danger);

        $owner = User::create([
            'name' => 'Owner Sim',
            'email' => 'sim@example.test',
            'password' => Hash::make('secret123'),
            'role' => 'owner',
        ]);

        BatasNilai::create(['parameter' => 'nh3', 'warning_at' => 0.02, 'danger_at' => 0.05]);

        $pond = Kolam::create([
            'user_id' => $owner->id,
            'name' => 'Kolam Sim',
            'area_m2' => 100,
            'seed_count' => 5000,
            'status' => 'normal',
        ]);
        $pond->simulator()->create([
            'current_tan' => 3.5,
            'current_ph' => 8.4,
            'current_temp' => 31.0,
            'target_tan' => 3.5,
            'target_ph' => 8.4,
            'target_temp' => 31.0,
            'is_running' => true,
        ]);

        $this->artisan('simulate:sensors')->assertSuccessful();

        $this->assertSame('danger', $pond->fresh()->status);
        $this->assertDatabaseHas('pembacaan_sensor', ['pond_id' => $pond->id]);
        $this->assertDatabaseHas('peringatan', ['pond_id' => $pond->id, 'status' => 'active']);
        $this->assertSame(1, Peringatan::where('pond_id', $pond->id)->count());
    }

    public function test_admin_simulator_endpoints_auto_create_missing_simulator_row(): void
    {
        $admin = User::create([
            'name' => 'Admin',
            'email' => 'admin.sim@example.test',
            'password' => Hash::make('secret123'),
            'role' => 'admin',
        ]);

        $pond = Kolam::create([
            'user_id' => $admin->id,
            'name' => 'Kolam Tanpa Sim',
            'area_m2' => 100,
            'seed_count' => 1000,
            'status' => 'normal',
        ]);

        $this->actingAs($admin)
            ->get("/admin/simulator/{$pond->id}/state")
            ->assertOk()
            ->assertJsonPath('status', 'normal');

        $this->assertDatabaseHas('simulator_sensor', ['pond_id' => $pond->id]);
    }

    public function test_profile_avatar_upload_and_delete(): void
    {
        $owner = User::create([
            'name' => 'Rizki Rhoma',
            'email' => 'avatar@example.test',
            'password' => Hash::make('secret123'),
            'role' => 'owner',
        ]);
        $token = $owner->createToken('mobile')->plainTextToken;

        $file = UploadedFile::fake()->image('avatar.jpg', 200, 200);
        $upload = $this->withToken($token)->post('/api/profile/avatar', ['avatar' => $file]);
        $upload->assertOk()->assertJsonPath('user.name', 'Rizki Rhoma');

        $avatarPath = $upload->json('user.avatar');
        $this->assertNotEmpty($avatarPath);
        $this->assertTrue(File::exists(public_path($avatarPath)));

        $delete = $this->withToken($token)->delete('/api/profile/avatar');
        $delete->assertOk()->assertJsonPath('user.avatar', null);
        $this->assertFalse(File::exists(public_path($avatarPath)));
    }
}
