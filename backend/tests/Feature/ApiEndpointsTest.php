<?php

namespace Tests\Feature;

use App\Models\BatasNilai;
use App\Models\Kolam;
use App\Models\PembacaanSensor;
use App\Models\Peringatan;
use App\Models\RiwayatPenanganan;
use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Hash;
use Tests\TestCase;

class ApiEndpointsTest extends TestCase
{
    use RefreshDatabase;

    private function createOwner(string $email = 'owner@example.test', string $password = 'secret123'): User
    {
        return User::create([
            'name' => 'Pemilik Tambak',
            'email' => $email,
            'password' => Hash::make($password),
            'role' => 'owner',
        ]);
    }

    public function test_unauthenticated_api_request_without_accept_header_returns_401_json_not_html_redirect(): void
    {
        $response = $this->get('/api/ponds');

        $response->assertStatus(401)
            ->assertHeader('Content-Type', 'application/json')
            ->assertJsonStructure(['message']);

        $this->assertStringNotContainsString('Masuk Admin', $response->getContent());
    }

    public function test_web_admin_still_redirects_guest_to_login_page(): void
    {
        $this->get('/admin/dashboard')
            ->assertStatus(302)
            ->assertRedirect('/login');
    }

    public function test_register_valid_and_invalid(): void
    {
        $valid = $this->post('/api/register', [
            'name' => 'Budi Santoso',
            'email' => 'Budi@Example.Test',
            'password' => 'rahasia123',
        ]);

        $valid->assertStatus(201)
            ->assertJsonPath('user.name', 'Budi Santoso')
            ->assertJsonPath('user.email', 'budi@example.test')
            ->assertJsonPath('user.role', 'owner')
            ->assertJsonStructure(['token', 'user' => ['id', 'name', 'email', 'role']]);

        $this->assertDatabaseHas('users', [
            'email' => 'budi@example.test',
            'name' => 'Budi Santoso',
        ]);

        // Duplicate email & invalid payload must return 422 JSON
        $duplicate = $this->post('/api/register', [
            'name' => 'Budi Duplikat',
            'email' => 'budi@example.test',
            'password' => 'rahasia123',
        ]);

        $duplicate->assertStatus(422)
            ->assertJsonValidationErrors(['email']);

        $invalid = $this->post('/api/register', [
            'name' => '',
            'email' => 'bukan-email',
            'password' => '123',
        ]);

        $invalid->assertStatus(422)
            ->assertJsonValidationErrors(['name', 'email', 'password']);
    }

    public function test_login_valid_and_invalid(): void
    {
        $this->createOwner('petani@example.test', 'password123');

        $valid = $this->post('/api/login', [
            'email' => 'petani@example.test',
            'password' => 'password123',
        ]);

        $valid->assertStatus(200)
            ->assertJsonPath('user.email', 'petani@example.test')
            ->assertJsonPath('user.name', 'Pemilik Tambak')
            ->assertJsonStructure(['token', 'user' => ['id', 'name', 'email', 'role']]);

        $wrongPassword = $this->post('/api/login', [
            'email' => 'petani@example.test',
            'password' => 'salah',
        ]);

        $wrongPassword->assertStatus(401)
            ->assertJsonPath('message', 'Email atau password salah');

        $validationError = $this->post('/api/login', [
            'email' => 'invalid-email',
            'password' => '',
        ]);

        $validationError->assertStatus(422)
            ->assertJsonValidationErrors(['email', 'password']);
    }

    public function test_me_update_profile_and_logout_with_bearer_token(): void
    {
        $owner = $this->createOwner('profil@example.test', 'password123');
        $token = $owner->createToken('postman')->plainTextToken;

        $this->withToken($token)
            ->get('/api/me')
            ->assertStatus(200)
            ->assertJsonPath('id', $owner->id)
            ->assertJsonPath('email', 'profil@example.test')
            ->assertJsonPath('name', 'Pemilik Tambak');

        $this->withToken($token)
            ->put('/api/profile', [
                'name' => 'Pemilik Baru',
                'email' => 'profil.baru@example.test',
                'password' => 'baru12345',
            ])
            ->assertStatus(200)
            ->assertJsonPath('user.name', 'Pemilik Baru')
            ->assertJsonPath('user.email', 'profil.baru@example.test');

        $this->assertTrue(Hash::check('baru12345', $owner->fresh()->password));

        $this->withToken($token)
            ->post('/api/logout')
            ->assertStatus(200)
            ->assertJsonPath('message', 'Logout berhasil');

        $this->assertDatabaseCount('personal_access_tokens', 0);

        $this->app['auth']->forgetGuards();

        $this->withToken($token)
            ->get('/api/me')
            ->assertStatus(401)
            ->assertJsonStructure(['message']);
    }

    public function test_ponds_crud_realtime_history_and_authorization(): void
    {
        $owner = $this->createOwner('kolam@example.test');
        $otherOwner = $this->createOwner('lain@example.test');
        $token = $owner->createToken('postman')->plainTextToken;
        $otherToken = $otherOwner->createToken('postman')->plainTextToken;

        BatasNilai::create(['parameter' => 'nh3', 'warning_at' => 0.02, 'danger_at' => 0.05]);
        BatasNilai::create(['parameter' => 'tan', 'warning_at' => 1.0, 'danger_at' => 3.0]);

        // Create pond
        $create = $this->withToken($token)->post('/api/ponds', [
            'name' => 'Kolam Uji A1',
            'area_m2' => 250,
            'seed_count' => 15000,
        ]);

        $create->assertStatus(201)
            ->assertJsonPath('name', 'Kolam Uji A1')
            ->assertJsonPath('status', 'normal');

        $pondId = $create->json('id');
        $this->assertDatabaseHas('simulator_sensor', ['pond_id' => $pondId]);

        // Index ponds
        $this->withToken($token)
            ->get('/api/ponds')
            ->assertStatus(200)
            ->assertJsonCount(1)
            ->assertJsonPath('0.id', $pondId);

        // Show pond & 403/404 handling
        $this->withToken($token)
            ->get("/api/ponds/{$pondId}")
            ->assertStatus(200)
            ->assertJsonPath('name', 'Kolam Uji A1');

        $this->app['auth']->forgetGuards();
        $this->withToken($otherToken)
            ->get("/api/ponds/{$pondId}")
            ->assertStatus(403)
            ->assertJsonStructure(['message']);

        $this->app['auth']->forgetGuards();
        $this->withToken($token)
            ->get('/api/ponds/999999')
            ->assertStatus(404)
            ->assertJsonStructure(['message']);

        // Update pond
        $this->withToken($token)
            ->put("/api/ponds/{$pondId}", [
                'name' => 'Kolam Uji A1 Updated',
                'area_m2' => 300,
            ])
            ->assertStatus(200)
            ->assertJsonPath('name', 'Kolam Uji A1 Updated');

        // Seed reading and test realtime + history
        PembacaanSensor::create([
            'pond_id' => $pondId,
            'tan' => 1.25,
            'nh3' => 0.0321,
            'ph' => 7.8,
            'temperature' => 29.0,
            'recorded_at' => now(),
        ]);

        $this->withToken($token)
            ->get("/api/ponds/{$pondId}/realtime")
            ->assertStatus(200)
            ->assertJsonPath('pond.id', $pondId)
            ->assertJsonPath('reading.pond_id', $pondId)
            ->assertJsonStructure(['pond', 'reading', 'active_alert', 'thresholds']);

        $this->withToken($token)
            ->get("/api/ponds/{$pondId}/history")
            ->assertStatus(200)
            ->assertJsonCount(1)
            ->assertJsonPath('0.pond_id', $pondId);

        // Delete pond
        $this->withToken($token)
            ->delete("/api/ponds/{$pondId}")
            ->assertStatus(200)
            ->assertJsonPath('message', 'Kolam dihapus');

        $this->assertDatabaseMissing('kolam', ['id' => $pondId]);
    }

    public function test_alerts_device_token_and_treatment_logs_endpoints(): void
    {
        $owner = $this->createOwner('alert@example.test');
        $otherOwner = $this->createOwner('other@example.test');
        $token = $owner->createToken('postman')->plainTextToken;
        $otherToken = $otherOwner->createToken('postman')->plainTextToken;

        $pond = Kolam::create([
            'user_id' => $owner->id,
            'name' => 'Kolam Alert',
            'area_m2' => 120,
            'seed_count' => 8000,
            'status' => 'danger',
        ]);
        $pond->simulator()->create([
            'target_tan' => 3.5,
            'target_ph' => 8.4,
            'target_temp' => 31,
        ]);

        $alert = Peringatan::create([
            'pond_id' => $pond->id,
            'level' => 'danger',
            'message' => 'Amonia kolam Kolam Alert tinggi!',
            'status' => 'active',
        ]);

        // GET /api/alerts
        $this->withToken($token)
            ->get('/api/alerts')
            ->assertStatus(200)
            ->assertJsonCount(1)
            ->assertJsonPath('0.id', $alert->id);

        // POST /api/device-token
        $this->withToken($token)
            ->post('/api/device-token', ['token' => 'fcm-device-token-123'])
            ->assertStatus(200)
            ->assertJsonPath('ok', true);

        $this->assertDatabaseHas('token_perangkat', [
            'user_id' => $owner->id,
            'token' => 'fcm-device-token-123',
        ]);

        // POST /api/alerts/{alert}/confirm
        $confirm = $this->withToken($token)
            ->post("/api/alerts/{$alert->id}/confirm", [
                'volume_liter' => 150.5,
            ]);

        $confirm->assertStatus(200)
            ->assertJsonPath('alert.status', 'resolved')
            ->assertJsonPath('treatment_log.status', 'diproses');

        $this->assertDatabaseHas('riwayat_penanganan', [
            'alert_id' => $alert->id,
            'pond_id' => $pond->id,
            'status' => 'diproses',
        ]);

        // Re-confirming an already resolved alert returns 422 JSON
        $this->withToken($token)
            ->post("/api/alerts/{$alert->id}/confirm")
            ->assertStatus(422)
            ->assertJsonPath('message', 'Peringatan sudah selesai');

        // PUT /api/alerts/{alert}
        $this->withToken($token)
            ->put("/api/alerts/{$alert->id}", ['status' => 'active'])
            ->assertStatus(200)
            ->assertJsonPath('alert.status', 'active');

        // GET /api/treatment-logs
        $logsResponse = $this->withToken($token)
            ->get('/api/treatment-logs')
            ->assertStatus(200)
            ->assertJsonCount(1);

        $logId = $logsResponse->json('0.id');

        // PUT /api/treatment-logs/{log}/status
        $this->withToken($token)
            ->put("/api/treatment-logs/{$logId}/status", [
                'status' => 'selesai',
                'volume_liter' => 200,
            ])
            ->assertStatus(200)
            ->assertJsonPath('log.status', 'selesai');

        $this->app['auth']->forgetGuards();
        $this->withToken($otherToken)
            ->put("/api/treatment-logs/{$logId}/status", ['status' => 'menunggu'])
            ->assertStatus(403);
    }

    public function test_confirm_alert_works_even_if_pond_has_no_simulator_record(): void
    {
        $owner = $this->createOwner('nosim@example.test');
        $token = $owner->createToken('postman')->plainTextToken;

        $pond = Kolam::create([
            'user_id' => $owner->id,
            'name' => 'Kolam Tanpa Simulator',
            'area_m2' => 90,
            'seed_count' => 5000,
            'status' => 'danger',
        ]);

        $alert = Peringatan::create([
            'pond_id' => $pond->id,
            'level' => 'danger',
            'message' => 'Amonia tinggi',
            'status' => 'active',
        ]);

        $this->withToken($token)
            ->post("/api/alerts/{$alert->id}/confirm", ['volume_liter' => 50])
            ->assertStatus(200)
            ->assertJsonPath('alert.status', 'resolved');
    }

    public function test_scramble_docs_and_openapi_json_are_accessible(): void
    {
        $this->get('/docs/api')->assertStatus(200);

        $spec = $this->get('/docs/api.json')
            ->assertStatus(200)
            ->json();

        $this->assertArrayHasKey('/login', $spec['paths']);
        $this->assertArrayHasKey('/register', $spec['paths']);
        $this->assertArrayHasKey('/ponds', $spec['paths']);
        $this->assertArrayHasKey('/alerts/{alert}/confirm', $spec['paths']);
        $this->assertArrayHasKey('/treatment-logs/{log}/status', $spec['paths']);
        $this->assertArrayHasKey('securitySchemes', $spec['components']);
    }
}
