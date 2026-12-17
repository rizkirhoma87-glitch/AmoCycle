<?php

namespace App\Services;

class Amonia
{
    // NH3 (mg/L) dari TAN, pH, suhu (°C) - rumus Emerson et al.
    public static function nh3(float $tan, float $ph, float $tempC): float
    {
        $pKa = 0.09018 + (2729.92 / ($tempC + 273.15));
        $fraction = 1 / (pow(10, $pKa - $ph) + 1);
        return round($tan * $fraction, 4);
    }
}
