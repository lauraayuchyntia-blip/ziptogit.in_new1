#ifndef AETHERIS_CONFIG_H
#define AETHERIS_CONFIG_H

// =========================================================================
// AETHERIS RD v3.0 - PRESET KONFIGURASI
//   1 = LOW      (Rekomendasi PowerVR GE8320 / RAM 4 GB / Render Distance 6-8)
//   2 = BALANCED (Mali-G52/G57 / Adreno 610-630)
//   3 = HIGH     (Adreno 640+ / Mali-G77+ / PC)
// =========================================================================
#ifndef AETHERIS_PRESET
#define AETHERIS_PRESET 1
#endif

#if AETHERIS_PRESET == 1
    #define ENABLE_WAVING_FOLIAGE       1
    #define ENABLE_WATER_WAVES          1
    #define ENABLE_WATER_CAUSTICS       1
    #define ENABLE_UNDERWATER_CAUSTICS  1
    #define ENABLE_LAVA_FLOW            1
    #define ENABLE_ICE_SPARKLE          1
    #define ENABLE_RAIN_WETNESS         1
    #define ENABLE_TORCH_FLICKER        1
    #define ENABLE_DYNAMIC_TORCH_AURA   1  // 1 = lentera/obor portabel selalu menyala di sekitar kamera
    #define ENABLE_FACE_SUNLIGHT        1  // Bayangan arah matahari pakai dFdx/dFdy murah
    #define ENABLE_FOLIAGE_SSS          1  // Translucency daun saat menghadap matahari
    #define ENABLE_SOFT_AO              1
    #define ENABLE_MIE_FOG_GLOW         1
    #define ENABLE_SKY_WISPS            0
    #define ENABLE_NETHER_HAZE          1
    #define ENABLE_END_AURORA           1
    #define ENABLE_EMISSIVE_BOOST       1
    #define ENABLE_ANTI_BANDING         1  // IGN dither ±0.5/255 anti garis gradasi langit
    #define WATER_WAVE_LAYERS           2
    #define WATER_CAUSTIC_LAYERS        1
    #define TONEMAP_MODE                1  // 0=Reinhard Ext, 1=ACES Fast, 2=AgX-lite
#elif AETHERIS_PRESET == 2
    #define ENABLE_WAVING_FOLIAGE       1
    #define ENABLE_WATER_WAVES          1
    #define ENABLE_WATER_CAUSTICS       1
    #define ENABLE_UNDERWATER_CAUSTICS  1
    #define ENABLE_LAVA_FLOW            1
    #define ENABLE_ICE_SPARKLE          1
    #define ENABLE_RAIN_WETNESS         1
    #define ENABLE_TORCH_FLICKER        1
    #define ENABLE_DYNAMIC_TORCH_AURA   0
    #define ENABLE_FACE_SUNLIGHT        1
    #define ENABLE_FOLIAGE_SSS          1
    #define ENABLE_SOFT_AO              1
    #define ENABLE_MIE_FOG_GLOW         1
    #define ENABLE_SKY_WISPS            1
    #define ENABLE_NETHER_HAZE          1
    #define ENABLE_END_AURORA           1
    #define ENABLE_EMISSIVE_BOOST       1
    #define ENABLE_ANTI_BANDING         1
    #define WATER_WAVE_LAYERS           3
    #define WATER_CAUSTIC_LAYERS        2
    #define TONEMAP_MODE                1
#else
    #define ENABLE_WAVING_FOLIAGE       1
    #define ENABLE_WATER_WAVES          1
    #define ENABLE_WATER_CAUSTICS       1
    #define ENABLE_UNDERWATER_CAUSTICS  1
    #define ENABLE_LAVA_FLOW            1
    #define ENABLE_ICE_SPARKLE          1
    #define ENABLE_RAIN_WETNESS         1
    #define ENABLE_TORCH_FLICKER        1
    #define ENABLE_DYNAMIC_TORCH_AURA   0
    #define ENABLE_FACE_SUNLIGHT        1
    #define ENABLE_FOLIAGE_SSS          1
    #define ENABLE_SOFT_AO              1
    #define ENABLE_MIE_FOG_GLOW         1
    #define ENABLE_SKY_WISPS            1
    #define ENABLE_NETHER_HAZE          1
    #define ENABLE_END_AURORA           1
    #define ENABLE_EMISSIVE_BOOST       1
    #define ENABLE_ANTI_BANDING         1
    #define WATER_WAVE_LAYERS           4
    #define WATER_CAUSTIC_LAYERS        2
    #define TONEMAP_MODE                2
#endif

// Tuning Artistik Global
#define EXPOSURE                1.08
#define SATURATION              1.14
#define CONTRAST                1.05
#define MIN_AMBIENT_LIGHT       0.072
#define TORCH_STRENGTH          1.52
#define DYNAMIC_TORCH_RADIUS    10.5
#define LAVA_EMISSIVE_BOOST     1.88
#define NETHER_AMBIENT_BOOST    1.28
#define END_AMBIENT_BOOST       1.18
#define SHADOW_COOLNESS         0.94
#define WATER_CLARITY           0.64
#define FOG_DENSITY_BOOST       1.04

#endif // AETHERIS_CONFIG_H
