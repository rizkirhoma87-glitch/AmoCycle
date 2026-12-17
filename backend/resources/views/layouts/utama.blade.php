<!DOCTYPE html>
<html lang="id">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <meta name="csrf-token" content="{{ csrf_token() }}">
    <title>@yield('title', 'Panel Admin') - Amocycle</title>
    @php
        $logoUrl = file_exists(public_path('images/logo.png'))
            ? asset('images/logo.png')
            : asset('images/logos/logo.png');
    @endphp
    <link rel="icon" type="image/png" href="{{ $logoUrl }}">

    {{-- Google Fonts: Plus Jakarta Sans (tipografi geometris bersih untuk angka dan metrik tambak) --}}
    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link href="https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@400;500;600;700;800&display=swap" rel="stylesheet">

    <script src="https://cdn.tailwindcss.com"></script>
    <script>
        tailwind.config = {
            theme: {
                extend: {
                    fontFamily: {
                        sans: ['"Plus Jakarta Sans"', 'ui-sans-serif', 'system-ui', 'sans-serif'],
                    },
                    colors: {
                        brand: {
                            900: '#14466F',
                            700: '#1E5A96',
                            600: '#2A7FA8',
                            500: '#2E9390',
                            400: '#4FB3A5',
                            300: '#7CCFBF',
                            200: '#A9DDF3',
                            100: '#DDF1F2',
                            50:  '#F1F9F9',
                        },
                        page: '#C9D3D6',
                        sidebar: '#1B2A33',
                        status: {
                            safe: '#22C55E',
                            warning: '#EAB308',
                            danger: '#EF4444',
                        }
                    }
                }
            }
        }
    </script>
    <script defer src="https://cdn.jsdelivr.net/npm/alpinejs@3.x.x/dist/cdn.min.js"></script>
    <script src="https://cdn.jsdelivr.net/npm/chart.js@4.4.4/dist/chart.umd.min.js"></script>

    <style>
        [x-cloak] { display: none !important; }

        /* Aksesibilitas kursor dan indikator fokus keyboard */
        a[href],
        button:not(:disabled),
        select:not(:disabled),
        summary,
        label[for],
        [role="button"] {
            cursor: pointer;
        }
        button:disabled,
        select:disabled,
        input:disabled {
            cursor: not-allowed;
        }
        :focus-visible {
            outline: 2px solid #1E5A96;
            outline-offset: 2px;
        }
        .sidebar-dark :focus-visible {
            outline: 2px solid #7CCFBF;
            outline-offset: 2px;
        }

        /* Animasi peringatan bahaya tetap menghormati preferensi gerak pengguna */
        @keyframes softAlertPulse {
            0%, 100% { box-shadow: 0 0 0 0 rgba(220, 38, 38, 0.38); }
            50% { box-shadow: 0 0 0 8px rgba(220, 38, 38, 0); }
        }
        .alert-pulse {
            animation: softAlertPulse 1.8s ease-in-out infinite;
        }
        @media (prefers-reduced-motion: reduce) {
            *, *::before, *::after {
                animation-duration: 0.01ms !important;
                animation-iteration-count: 1 !important;
                transition-duration: 0.01ms !important;
            }
        }
    </style>
    @stack('styles')
</head>
<body class="bg-[#F8FBFC] text-[#171717] font-sans antialiased min-h-screen"
      x-data="{ mobileMenuOpen: false }"
      @keydown.escape.window="mobileMenuOpen = false">

@php
    $navItems = [
        [
            'label' => 'Dashboard',
            'short' => 'Beranda',
            'url' => '/admin/dashboard',
            'active' => request()->is('admin/dashboard*'),
            'mobile_primary' => true,
            'icon' => '<rect x="3" y="3" width="7" height="7" rx="2"/><rect x="14" y="3" width="7" height="7" rx="2"/><rect x="3" y="14" width="7" height="7" rx="2"/><rect x="14" y="14" width="7" height="7" rx="2"/>',
        ],
        [
            'label' => 'Simulator Sensor',
            'short' => 'Simulator',
            'url' => '/admin/simulator',
            'active' => request()->is('admin/simulator*'),
            'mobile_primary' => true,
            'icon' => '<path stroke-linecap="round" stroke-linejoin="round" d="M6 20V14m0-4V4m6 16v-8m0-4V4m6 16v-5m0-4V4"/><circle cx="6" cy="12" r="2"/><circle cx="12" cy="10" r="2"/><circle cx="18" cy="13" r="2"/>',
        ],
        [
            'label' => 'Kolam',
            'short' => 'Kolam',
            'url' => '/admin/kolam',
            'active' => request()->is('admin/kolam*'),
            'mobile_primary' => true,
            'icon' => '<path stroke-linecap="round" stroke-linejoin="round" d="M3 10c2-1.5 4-1.5 6 0s4 1.5 6 0 4-1.5 6 0M3 15c2-1.5 4-1.5 6 0s4 1.5 6 0 4-1.5 6 0M4 6h16a1 1 0 011 1v11a2 2 0 01-2 2H5a2 2 0 01-2-2V7a1 1 0 011-1z"/>',
        ],
        [
            'label' => 'Riwayat Penanganan',
            'short' => 'Riwayat',
            'url' => '/admin/riwayat',
            'active' => request()->is('admin/riwayat*'),
            'mobile_primary' => true,
            'icon' => '<circle cx="12" cy="12" r="8"/><path stroke-linecap="round" stroke-linejoin="round" d="M12 8v4l2.5 2.5"/>',
        ],
    ];
@endphp

<div class="min-h-screen w-full bg-[#F8FBFC] flex flex-col lg:flex-row">

        {{-- Sidebar Kiri Ikon-Only Tetap saat Scroll (Desktop) --}}
        <aside style="z-index: 9999;" class="sidebar-dark hidden lg:flex lg:sticky lg:top-0 lg:h-screen z-50 flex-col items-center justify-between w-[80px] shrink-0 bg-sidebar text-white py-5 px-2.5 select-none">
            {{-- Logo atas --}}
            <div class="flex flex-col items-center gap-6 w-full">
                <a href="/admin/dashboard"
                   aria-label="Beranda Amocycle"
                   class="group relative flex items-center justify-center w-12 h-12 rounded-2xl bg-white/10 hover:bg-white/15 transition duration-200">
                    <img src="{{ $logoUrl }}" alt="Logo Amocycle" width="36" height="36" class="w-9 h-9 object-contain">
                    <span class="pointer-events-none absolute left-full ml-3 px-2.5 py-1.5 rounded-xl bg-sidebar text-white text-xs font-semibold whitespace-nowrap opacity-0 translate-x-1 group-hover:opacity-100 group-hover:translate-x-0 group-focus-visible:opacity-100 transition duration-200 shadow-lg z-50 border border-white/10">
                        Amocycle
                    </span>
                </a>

                {{-- Menu ikon utama --}}
                <nav aria-label="Navigasi Utama" class="flex flex-col items-center gap-2.5 w-full">
                    @foreach ($navItems as $item)
                        <a href="{{ $item['url'] }}"
                           aria-label="{{ $item['label'] }}"
                           @if ($item['active']) aria-current="page" @endif
                           class="group relative flex items-center justify-center w-12 h-12 rounded-2xl transition duration-200 {{ $item['active'] ? 'bg-[#516572] text-white shadow-sm' : 'text-slate-300 hover:text-white hover:bg-white/10' }}">
                            <svg class="w-5 h-5" fill="none" stroke="currentColor" stroke-width="1.9" viewBox="0 0 24 24" aria-hidden="true">
                                {!! $item['icon'] !!}
                            </svg>
                            <span class="pointer-events-none absolute left-full ml-3 px-3 py-1.5 rounded-xl bg-sidebar text-white text-xs font-semibold whitespace-nowrap opacity-0 translate-x-1 group-hover:opacity-100 group-hover:translate-x-0 group-focus-visible:opacity-100 transition duration-200 shadow-lg z-50 border border-white/10">
                                {{ $item['label'] }}
                            </span>
                        </a>
                    @endforeach
                </nav>
            </div>

            {{-- Bagian bawah: Logout, Avatar Admin --}}
            <div class="flex flex-col items-center gap-2.5 w-full pt-4 border-t border-white/10">
                <form method="POST" action="{{ route('logout') }}" class="w-full flex justify-center">
                    @csrf
                    <button type="submit"
                            aria-label="Logout"
                            class="group relative flex items-center justify-center w-11 h-11 rounded-2xl text-slate-300 hover:text-red-300 hover:bg-red-500/15 transition duration-200">
                        <svg class="w-5 h-5" fill="none" stroke="currentColor" stroke-width="1.9" viewBox="0 0 24 24" aria-hidden="true">
                            <path stroke-linecap="round" stroke-linejoin="round" d="M17 16l4-4m0 0l-4-4m4 4H7m6 4v1a3 3 0 01-3 3H6a3 3 0 01-3-3V7a3 3 0 013-3h4a3 3 0 013 3v1"/>
                        </svg>
                        <span class="pointer-events-none absolute left-full ml-3 px-3 py-1.5 rounded-xl bg-sidebar text-white text-xs font-semibold whitespace-nowrap opacity-0 translate-x-1 group-hover:opacity-100 group-hover:translate-x-0 group-focus-visible:opacity-100 transition duration-200 shadow-lg z-50 border border-white/10">
                            Logout
                        </span>
                    </button>
                </form>

                {{-- Avatar Admin tetap bertuliskan "Admin" --}}
                <div class="group relative mt-1 flex flex-col items-center gap-1" tabindex="0" aria-label="Profil Admin">
                    <div class="w-10 h-10 rounded-full bg-gradient-to-br from-brand-500 to-brand-700 ring-2 ring-brand-300/60 flex items-center justify-center text-white text-xs font-extrabold tracking-tight">
                        AD
                    </div>
                    <span class="text-[11px] font-semibold text-slate-200 leading-none">Admin</span>
                </div>
            </div>
        </aside>

        {{-- Header Mobile --}}
        <header class="lg:hidden sticky top-0 z-30 bg-white/95 border-b border-slate-200/80 px-4 py-3 flex items-center justify-between gap-3">
            <a href="/admin/dashboard" class="flex items-center gap-2.5 min-w-0">
                <img src="{{ $logoUrl }}" alt="Logo Amocycle" width="32" height="32" class="w-8 h-8 object-contain shrink-0">
                <div class="min-w-0">
                    <span class="block text-sm font-extrabold text-[#171717] leading-tight truncate">Amocycle</span>
                    <span class="block text-xs font-medium text-[#171717]/75 truncate">@yield('title', 'Panel Admin')</span>
                </div>
            </a>

            <div class="flex items-center gap-2">
                <span class="inline-flex items-center gap-1.5 rounded-full bg-brand-50 border border-brand-200 px-3 py-1 text-xs font-bold text-[#171717]">
                    <span class="w-2 h-2 rounded-full bg-brand-500" aria-hidden="true"></span>
                    Admin
                </span>
                <button type="button"
                        @click="mobileMenuOpen = true"
                        :aria-expanded="mobileMenuOpen"
                        aria-label="Buka menu navigasi"
                        class="inline-flex items-center gap-1.5 min-h-[44px] px-3 rounded-xl bg-sidebar text-white text-xs font-semibold hover:bg-brand-900 transition duration-200">
                    <svg class="w-5 h-5" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true">
                        <path stroke-linecap="round" stroke-linejoin="round" d="M4 6h16M4 12h16M4 18h16"/>
                    </svg>
                    <span>Menu</span>
                </button>
            </div>
        </header>

        {{-- Drawer Menu Mobile --}}
        <div x-show="mobileMenuOpen"
             x-cloak
             class="fixed inset-0 z-50 lg:hidden flex">
            <div @click="mobileMenuOpen = false"
                 x-transition.opacity
                 class="fixed inset-0 bg-slate-900/50"></div>

            <div x-transition:enter="transition ease-out duration-200"
                 x-transition:enter-start="-translate-x-full"
                 x-transition:enter-end="translate-x-0"
                 x-transition:leave="transition ease-in duration-150"
                 x-transition:leave-start="translate-x-0"
                 x-transition:leave-end="-translate-x-full"
                 class="sidebar-dark relative z-10 w-72 max-w-[85vw] bg-sidebar text-white flex flex-col justify-between p-5 shadow-2xl">
                <div>
                    <div class="flex items-center justify-between pb-4 border-b border-white/10">
                        <div class="flex items-center gap-3">
                            <img src="{{ $logoUrl }}" alt="Logo Amocycle" width="36" height="36" class="w-9 h-9 object-contain">
                            <div>
                                <p class="text-base font-extrabold text-white leading-tight">Amocycle</p>
                                <p class="text-xs text-brand-200">Admin Panel</p>
                            </div>
                        </div>
                        <button type="button"
                                @click="mobileMenuOpen = false"
                                aria-label="Tutup menu"
                                class="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-xl text-slate-300 hover:text-white hover:bg-white/10">
                            <svg class="w-5 h-5" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true">
                                <path stroke-linecap="round" stroke-linejoin="round" d="M6 18L18 6M6 6l12 12"/>
                            </svg>
                        </button>
                    </div>

                    <nav aria-label="Navigasi Mobile" class="mt-4 space-y-1.5">
                        @foreach ($navItems as $item)
                            <a href="{{ $item['url'] }}"
                               @click="mobileMenuOpen = false"
                               @if ($item['active']) aria-current="page" @endif
                               class="flex items-center gap-3 min-h-[44px] px-3.5 py-2.5 rounded-2xl text-sm font-semibold transition duration-200 {{ $item['active'] ? 'bg-[#516572] text-white' : 'text-slate-200 hover:bg-white/10' }}">
                                <svg class="w-5 h-5 shrink-0" fill="none" stroke="currentColor" stroke-width="1.9" viewBox="0 0 24 24" aria-hidden="true">
                                    {!! $item['icon'] !!}
                                </svg>
                                <span>{{ $item['label'] }}</span>
                            </a>
                        @endforeach
                    </nav>
                </div>

                <div class="pt-4 border-t border-white/10 space-y-3">
                    <div class="flex items-center gap-3 px-2">
                        <div class="w-9 h-9 rounded-full bg-gradient-to-br from-brand-500 to-brand-700 flex items-center justify-center text-xs font-extrabold text-white">
                            AD
                        </div>
                        <div>
                            <p class="text-sm font-bold text-white">Admin</p>
                            <p class="text-xs text-slate-300">Pengelola Tambak</p>
                        </div>
                    </div>

                    <form method="POST" action="{{ route('logout') }}">
                        @csrf
                        <button type="submit"
                                class="w-full min-h-[44px] flex items-center justify-center gap-2 rounded-2xl bg-red-600/20 hover:bg-red-600/30 border border-red-400/30 text-red-200 text-sm font-semibold transition duration-200">
                            <svg class="w-4 h-4" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true">
                                <path stroke-linecap="round" stroke-linejoin="round" d="M17 16l4-4m0 0l-4-4m4 4H7m6 4v1a3 3 0 01-3 3H6a3 3 0 01-3-3V7a3 3 0 013-3h4a3 3 0 013 3v1"/>
                            </svg>
                            <span>Logout</span>
                        </button>
                    </form>
                </div>
            </div>
        </div>

        {{-- Area Konten Utama --}}
        <main class="relative z-0 flex-1 min-w-0 p-4 sm:p-6 lg:p-8 pb-24 lg:pb-8 space-y-6 bg-[#F8FBFC]">
            @if (session('success'))
                <div x-data="{ show: true }"
                     x-show="show"
                     x-transition
                     role="status"
                     class="flex items-center justify-between gap-3 rounded-2xl bg-green-50 border border-green-200 px-4 py-3 text-green-800">
                    <div class="flex items-center gap-2.5 text-sm font-semibold">
                        <svg class="w-5 h-5 text-green-700 shrink-0" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true">
                            <path stroke-linecap="round" stroke-linejoin="round" d="M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z"/>
                        </svg>
                        <span>{{ session('success') }}</span>
                    </div>
                    <button type="button"
                            @click="show = false"
                            aria-label="Tutup pesan sukses"
                            class="min-w-[36px] min-h-[36px] flex items-center justify-center rounded-xl text-green-700 hover:bg-green-100 transition">
                        <svg class="w-4 h-4" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true">
                            <path stroke-linecap="round" stroke-linejoin="round" d="M6 18L18 6M6 6l12 12"/>
                        </svg>
                    </button>
                </div>
            @endif

            @if ($errors->any())
                <div role="alert" class="rounded-2xl bg-red-50 border border-red-200 px-4 py-3 text-red-800 text-sm">
                    <p class="font-bold mb-1">Periksa kembali data yang dimasukkan:</p>
                    <ul class="list-disc list-inside space-y-0.5 text-xs font-medium">
                        @foreach ($errors->all() as $error)
                            <li>{{ $error }}</li>
                        @endforeach
                    </ul>
                </div>
            @endif

            @yield('content')
        </main>
</div>

{{-- Bar Navigasi Bawah Mobile --}}
<nav aria-label="Navigasi Cepat Bawah"
     class="sidebar-dark lg:hidden fixed bottom-0 inset-x-0 z-30 bg-sidebar text-white border-t border-white/10 px-2 py-1.5 grid grid-cols-5 gap-1">
    @foreach ($navItems as $item)
        @if ($item['mobile_primary'])
            <a href="{{ $item['url'] }}"
               @if ($item['active']) aria-current="page" @endif
               class="flex flex-col items-center justify-center min-h-[48px] rounded-xl text-[11px] font-semibold transition {{ $item['active'] ? 'bg-[#516572] text-white' : 'text-slate-300 hover:text-white' }}">
                <svg class="w-5 h-5 mb-0.5" fill="none" stroke="currentColor" stroke-width="1.9" viewBox="0 0 24 24" aria-hidden="true">
                    {!! $item['icon'] !!}
                </svg>
                <span class="truncate max-w-full px-1">{{ $item['short'] }}</span>
            </a>
        @endif
    @endforeach
    <button type="button"
            @click="mobileMenuOpen = true"
            aria-label="Menu lainnya"
            class="flex flex-col items-center justify-center min-h-[48px] rounded-xl text-[11px] font-semibold text-slate-300 hover:text-white transition">
        <svg class="w-5 h-5 mb-0.5" fill="none" stroke="currentColor" stroke-width="1.9" viewBox="0 0 24 24" aria-hidden="true">
            <circle cx="6" cy="12" r="1.5"/><circle cx="12" cy="12" r="1.5"/><circle cx="18" cy="12" r="1.5"/>
        </svg>
        <span>Lainnya</span>
    </button>
</nav>

@stack('scripts')
</body>
</html>
