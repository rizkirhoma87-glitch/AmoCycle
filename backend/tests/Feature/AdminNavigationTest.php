<?php

namespace Tests\Feature;

use App\Models\User;
use Tests\TestCase;

class AdminNavigationTest extends TestCase
{
    public function test_threshold_settings_are_removed_without_breaking_admin_navigation(): void
    {
        $admin = (new User())->forceFill([
            'id' => 1,
            'name' => 'Admin',
            'email' => 'admin@example.test',
            'role' => 'admin',
        ]);

        $this->actingAs($admin)
            ->get('/admin/dashboard')
            ->assertOk()
            ->assertDontSee('/admin/batas-nilai')
            ->assertDontSee('Ambang Batas Aktif')
            ->assertDontSee('aria-label="Pengaturan"')
            ->assertSee('/admin/kolam')
            ->assertSee('/admin/simulator')
            ->assertSee('/admin/riwayat');

        $this->get('/admin/batas-nilai')->assertNotFound();
        $this->post('/admin/batas-nilai')->assertNotFound();
    }
}
