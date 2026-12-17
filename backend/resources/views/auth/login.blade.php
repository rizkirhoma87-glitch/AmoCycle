<!DOCTYPE html>
<html lang="id">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <meta name="csrf-token" content="{{ csrf_token() }}">
    <title>Masuk Admin - Amocycle</title>
    @php
        $logoUrl = file_exists(public_path('images/logo.png'))
            ? asset('images/logo.png')
            : asset('images/logos/logo.png');
    @endphp
    <link rel="icon" type="image/png" href="{{ $logoUrl }}">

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
                    }
                }
            }
        }
    </script>
    <script defer src="https://cdn.jsdelivr.net/npm/alpinejs@3.x.x/dist/cdn.min.js"></script>
    <style>
        a[href], button:not(:disabled), label[for] { cursor: pointer; }
        :focus-visible { outline: 2px solid #1E5A96; outline-offset: 2px; }
    </style>
</head>
<body class="min-h-screen bg-page font-sans text-[#171717] antialiased flex items-center justify-center p-0 sm:p-6">

    <main class="w-full max-w-5xl bg-white sm:rounded-[2rem] shadow-[0_24px_60px_rgba(20,70,111,0.14)] overflow-hidden grid grid-cols-1 lg:grid-cols-12 min-h-screen sm:min-h-[600px]">

        {{-- Sisi Kiri: Foto Tambak Udang dengan scrim gelap --}}
        <section class="relative lg:col-span-5 flex flex-col justify-between p-8 sm:p-10 text-white overflow-hidden min-h-[300px]">
            <img src="{{ asset('images/tambak-udang.jpg') }}"
                 alt="Tambak udang Amocycle"
                 width="800"
                 height="1000"
                 fetchpriority="high"
                 class="absolute inset-0 w-full h-full object-cover">

            <div class="absolute inset-0"
                 style="background: linear-gradient(180deg, rgba(0, 0, 0, 0.25) 0%, rgba(0, 0, 0, 0.35) 50%, rgba(0, 0, 0, 0.65) 100%);"
                 aria-hidden="true"></div>

            <div class="relative z-10">
                <div class="inline-flex items-center gap-4 rounded-2xl px-2 py-2">
                    <img src="{{ $logoUrl }}" alt="Logo Amocycle" width="96" height="96" fetchpriority="high" class="w-24 h-24 object-contain">
                    <div>
                        <span class="block text-2xl font-extrabold tracking-tight text-white leading-none">Amocycle</span>
                        <span class="block text-sm font-semibold text-white/90 mt-1">Kelola amonia menjadi pupuk organik</span>
                    </div>
                </div>
            </div>

            <div class="relative z-10 my-10 lg:my-0">
                <p class="mt-3 text-lg font-medium text-white/95 leading-relaxed">
                    Pantau kadar amonia kolam tambak dan jalankan simulasi sensor untuk menguji notifikasi pemilik tambak.
                </p>
            </div>
        </section>

        {{-- Sisi Kanan: Form Login (Font #171717, Tombol #6FBDAC rounded-full teks putih) --}}
        <section class="lg:col-span-7 flex flex-col justify-center p-6 sm:p-10 lg:p-12 bg-white text-[#171717]">
            <div class="w-full max-w-md mx-auto" x-data="{ showPassword: false }">
                <div class="mb-7">
                    <h2 class="text-2xl font-extrabold text-[#171717] tracking-tight">Masuk ke Panel Admin</h2>
                    <p class="text-sm text-[#171717]/75 mt-1.5">Gunakan akun admin terdaftar untuk mengakses pemantauan kolam.</p>
                </div>

                @error('email')
                    <div role="alert" class="mb-5 rounded-2xl bg-red-50 border border-red-200 px-4 py-3 text-sm text-red-800 flex items-start gap-2.5">
                        <svg class="w-5 h-5 text-red-700 shrink-0 mt-0.5" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true">
                            <path stroke-linecap="round" stroke-linejoin="round" d="M12 8v4m0 4h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z"/>
                        </svg>
                        <span class="font-medium">{{ $message }}</span>
                    </div>
                @enderror

                <form method="POST" action="/login" class="space-y-5">
                    @csrf

                    <div>
                        <label for="email" class="block text-sm font-semibold text-[#171717] mb-1.5">Email Admin</label>
                        <input id="email"
                               name="email"
                               type="email"
                               value="{{ old('email') }}"
                               required
                               autofocus
                               autocomplete="email"
                               placeholder="email@contoh.com"
                               class="w-full min-h-[44px] rounded-xl border border-slate-300 bg-brand-50/40 px-4 py-2.5 text-sm text-[#171717] placeholder-[#171717]/50 focus:border-[#6FBDAC] focus:bg-white focus:ring-2 focus:ring-[#6FBDAC]/30 outline-none transition">
                    </div>

                    <div>
                        <label for="password" class="block text-sm font-semibold text-[#171717] mb-1.5">Kata Sandi</label>
                        <div class="relative">
                            <input id="password"
                                   name="password"
                                   :type="showPassword ? 'text' : 'password'"
                                   required
                                   autocomplete="current-password"
                                   placeholder="Masukkan kata sandi"
                                   class="w-full min-h-[44px] rounded-xl border border-slate-300 bg-brand-50/40 pl-4 pr-12 py-2.5 text-sm text-[#171717] placeholder-[#171717]/50 focus:border-[#6FBDAC] focus:bg-white focus:ring-2 focus:ring-[#6FBDAC]/30 outline-none transition">
                            <button type="button"
                                    @click="showPassword = !showPassword"
                                    :aria-label="showPassword ? 'Sembunyikan kata sandi' : 'Lihat kata sandi'"
                                    class="absolute right-1.5 top-1/2 -translate-y-1/2 min-w-[36px] min-h-[36px] flex items-center justify-center rounded-lg text-[#171717]/75 hover:text-[#171717] hover:bg-slate-100 transition">
                                <svg x-show="!showPassword" class="w-4 h-4" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true">
                                    <path stroke-linecap="round" stroke-linejoin="round" d="M15 12a3 3 0 11-6 0 3 3 0 016 0z"/>
                                    <path stroke-linecap="round" stroke-linejoin="round" d="M2.458 12C3.732 7.943 7.523 5 12 5c4.478 0 8.268 2.943 9.542 7-1.274 4.057-5.064 7-9.542 7-4.477 0-8.268-2.943-9.542-7z"/>
                                </svg>
                                <svg x-show="showPassword" style="display:none" class="w-4 h-4" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true">
                                    <path stroke-linecap="round" stroke-linejoin="round" d="M13.875 18.825A10.05 10.05 0 0112 19c-4.478 0-8.268-2.943-9.543-7a9.97 9.97 0 011.563-3.029m5.858.908a3 3 0 114.243 4.243M9.878 9.878l4.242 4.242M9.88 9.88l-3.29-3.29m7.532 7.532l3.29 3.29M3 3l3.59 3.59m0 0A9.953 9.953 0 0112 5c4.478 0 8.268 2.943 9.543 7a10.025 10.025 0 01-4.132 5.411m0 0L21 21"/>
                                </svg>
                            </button>
                        </div>
                    </div>

                    <div class="flex items-center justify-between">
                        <label for="remember" class="inline-flex items-center gap-2.5 text-sm text-[#171717]/80 min-h-[44px]">
                            <input id="remember" type="checkbox" name="remember" class="w-4 h-4 rounded border-slate-300 text-[#6FBDAC] focus:ring-[#6FBDAC]">
                            <span>Ingat sesi saya</span>
                        </label>
                    </div>

                    <button type="submit"
                            class="w-full min-h-[48px] py-3 px-5 rounded-full bg-[#6FBDAC] hover:bg-[#5AA998] active:scale-[0.99] text-white font-bold text-sm shadow-sm transition duration-200">
                        Masuk ke Panel Admin
                    </button>
                </form>

                <p class="mt-8 text-xs text-[#171717]/70 text-center">
                    &copy; {{ date('Y') }} Amocycle. Sistem Pemantauan Amonia Tambak.
                </p>
            </div>
        </section>
    </main>

</body>
</html>
