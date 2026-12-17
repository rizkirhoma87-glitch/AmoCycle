@props(['label', 'unit' => '', 'min', 'max', 'model'])

<div x-data="{
        get pct() { return {{ $model }}; },
        set pct(v) { {{ $model }} = Math.max(0, Math.min(100, v)); },
        get color() { return `hsl(${120 - this.pct * 1.2}, 80%, 45%)`; },
        move(e) {
            const r = this.$refs.track.getBoundingClientRect();
            this.pct = (1 - (e.clientY - r.top) / r.height) * 100;
            this.$dispatch('fader-change');
        }
     }"
     class="flex flex-col items-center gap-3 select-none">

    <span class="text-sm font-semibold text-[#171717]">{{ $label }}</span>

    <div x-ref="track"
         class="relative h-64 w-6 rounded-full touch-none cursor-pointer"
         style="background: linear-gradient(to top, #22c55e, #eab308, #ef4444)"
         @pointerdown="$el.setPointerCapture($event.pointerId); move($event)"
         @pointermove="$event.buttons && move($event)">

        <div class="absolute inset-x-0 top-0 rounded-t-full bg-white/70" :style="`height: ${100 - pct}%`"></div>

        <div class="absolute left-1/2 h-7 w-12 -translate-x-1/2 translate-y-1/2 rounded-lg border-2 border-white shadow-lg"
             :style="`bottom: ${pct}%; background: ${color}`"></div>
    </div>

    <span class="rounded-full px-3 py-1 text-xs font-bold text-white"
          :style="`background: ${color}`"
          x-text="({{ $min }} + pct / 100 * ({{ $max }} - {{ $min }})).toFixed(1) + ' {{ $unit }}'"></span>
</div>