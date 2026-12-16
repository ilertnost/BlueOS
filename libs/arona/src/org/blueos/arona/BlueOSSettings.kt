/*
 * SPDX-FileCopyrightText: 2026 m89wppy (BlueOS)
 * SPDX-License-Identifier: Apache-2.0
 *
 * Part of BlueOS by m89wppy: https://github.com/m89wppy/BlueOS
 * Reusing this code (as it is, changed or renamed)? Keep this notice, copy NOTICE and say
 * "based on BlueOS by m89wppy" with the link in your project's description. See LICENSE.
 */

package org.blueos.arona

import android.content.ContentResolver
import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings

/**
 * Every BlueOS 0.7 switch lives in Settings.Secure (written by «Обои и стиль», read by SystemUI and
 * the launcher). One place for the keys and their defaults = the approved mockup's defaults.
 */
object BlueOSSettings {
    // Arona on the lock screen
    const val ARONA_SHOW = "blueos_arona_show"
    const val ARONA_MODE = "blueos_arona_mode"               // 0 clock, 1 fingerprint, 2 lobby, 3 dynamic, 4 custom
    const val ARONA_CUSTOM = "blueos_arona_custom"           // "cx;top;h" as fractions of the screen
    const val ARONA_LOOK = "blueos_arona_look"
    const val ARONA_PAT = "blueos_arona_pat"
    const val CHARACTER_VOLUME_MODE = "blueos_character_volume_mode"
    const val CHARACTER_VOLUME = "blueos_character_volume"
    const val CHARACTER_VOLUME_RING = 0
    const val CHARACTER_VOLUME_PANEL = 1
    const val CHARACTER_VOLUME_SETTINGS = 2

    const val ARONA_VOICE = "blueos_arona_voice"             // 0 voice, 1 emotion SFX, 2 silent
    const val ARONA_TEXT = "blueos_arona_text"
    const val ARONA_LANG = "blueos_arona_lang"               // "ru", "en", "zh", "ko", "ja", "hi", "es"
    const val USER_NAME = "blueos_user_name"                 // 1.0.1: optional custom nickname replacing "Sensei" (empty = default)
    const val ARONA_EMO_ONLY = "blueos_arona_emo_only"
    const val ARONA_NOTIF = "blueos_arona_notif"
    const val ARONA_SLEEP = "blueos_arona_sleep"
    const val ARONA_AOD = "blueos_arona_aod"
    const val ARONA_TILT = "blueos_arona_tilt"
    const val ARONA_GAZE = "blueos_arona_gaze"               // 0.7.1: looks where you touch, anywhere on the screen
    const val CHARACTER = "blueos_character"                 // 0.7.2: 0 Arona, 1 Plana (lock screen and widget)
    const val ARONA_DESK = "blueos_arona_desk"               // 0.7.2: in the widget she sits on a desk when left alone
    const val ARONA_DESK_VOICE = "blueos_arona_desk_voice"   // 0.7.2: …and hums out loud then (0 = a chip only)
    // 0.9: she reacts to the phone (each its own switch): the charger plugged in, the battery full, the battery low
    const val ARONA_REACT_CHARGE = "blueos_arona_react_charge"
    const val ARONA_REACT_FULL = "blueos_arona_react_full"
    const val ARONA_REACT_LOW = "blueos_arona_react_low"
    const val ARONA_LOBBY_NOTIFS = "blueos_arona_lobby_notifs" // 0.8: lobby + notifications: 0 as usual, 1 hidden,
                                                             // 2 a tap decides who's in front (her / the notifications)

    // Live halo clock
    const val HALO_LIVE = "blueos_halo_live"
    const val HALO_GLOW = "blueos_halo_glow"
    const val HALO_FLOAT = "blueos_halo_float"
    const val HALO_SPARK = "blueos_halo_spark"
    const val HALO_CHARGE = "blueos_halo_charge"
    const val HALO_TOUCH = "blueos_halo_touch"
    const val HALO_TILT = "blueos_halo_tilt"
    // 0.7.2: the lines under the lock clock — 0 as before (Android's), 1 like the Summary widget
    const val LOCK_GREETING_STYLE = "blueos_lock_greeting_style"   // semibold, «Сэнсэй» in the clock's colour
    const val LOCK_DATE_STYLE = "blueos_lock_date_style"           // medium, the weather in the clock's colour
    // 0 by the theme (dark theme → light clock, halo, greeting, date), 1 by the wallpaper under them (0.5–0.7.1),
    // 2 always light (default: the user doesn't want them dark in the light theme either)
    const val LOCK_TEXT_COLOR = "blueos_lock_text_color"

    // Phone motion
    const val FALL = "blueos_fall"
    const val FALL_ARONA = "blueos_fall_arona"
    const val FALL_HALO = "blueos_fall_halo"
    const val FALL_POCKET = "blueos_fall_pocket"
    const val FALL_LOW = "blueos_fall_low"                   // 0.7; 0.7.1: a preset of FALL_SENS (1 → 20)
    const val FALL_SENS = "blueos_fall_sens"                 // 0…100
    const val INERTIA = "blueos_inertia"
    const val INERTIA_SOFT = "blueos_inertia_soft"           // 0.7; 0.7.1: a preset of INERTIA_STR (1 → 15)
    const val INERTIA_STR = "blueos_inertia_str"             // 0…100
    const val SHAKE = "blueos_shake"
    const val SHAKE_ARONA = "blueos_shake_arona"
    const val SHAKE_BIG = "blueos_shake_big"
    const val SHAKE_STEPS = "blueos_shake_steps"
    const val SHAKE_SENS = "blueos_shake_sens"               // 0…100

    // Weather
    const val WEATHER = "blueos_weather"                     // JSON written by SystemUI's BlueOSWeather
    const val WEATHER_F = "blueos_weather_f"
    const val WEATHER_LOCK = "blueos_weather_lock"           // 0 icon + temperature, 1 temperature, 2 off
    const val WEATHER_SUMMARY = "blueos_weather_summary"
    const val WEATHER_DATE = "blueos_weather_date"
    const val WEATHER_LIVE = "blueos_weather_live"
    const val WEATHER_TALK = "blueos_weather_talk"
    const val WEATHER_CITY = "blueos_weather_city"           // 0.8.1: "name;lat;lon" picked by hand, unset = by location

    // Home screen
    const val WIDGET_MATERIAL = "blueos_widget_material"     // 0 matte, 1 glass, 2 solid, 3 outline, 4 accent
    const val ICON_MATERIAL = "blueos_icon_material"         // -1 like widgets, else as above (0 = solid plate)
    const val ICON_ROUNDNESS = "blueos_icon_roundness"       // 0 square … 100 circle
    const val ICON_SHAPE_CUSTOM = "blueos_icon_shape_custom" // 0 system shape, 1 custom roundness override
    const val WIDGET_BLUR = "blueos_widget_blur"             // 0…100: blur of the wallpaper under the widget cards
    const val WIDGET_TRANSPARENCY = "blueos_widget_transparency" // 0…100 (0.6), every material but solid since 0.7.2
    const val ICON_TRANSPARENCY = "blueos_icon_transparency" // 0.7.2: 0…100, the icon plates
    const val ICON_BLUR = "blueos_icon_blur"                 // 1.1: 0 off, 1 wallpaper blur behind icon plates
    const val ICON_STROKE = "blueos_icon_stroke"             // 1.1: 0 off, 1 contour on icon plates
    const val FOLDER_MATERIAL = "blueos_folder_material"     // 1.1: -2 like widgets, -1 like icons, 0..4 own material
    const val FOLDER_TRANSPARENCY = "blueos_folder_transparency" // 1.1: 0..100 folder plate transparency
    const val FOLDER_BLUR = "blueos_folder_blur"             // 1.1: 0 off, 1 wallpaper blur behind folders
    const val FOLDER_STROKE = "blueos_folder_stroke"         // 1.1: 0 off, 1 contour on folder plates
    const val FOLDER_SHAPE_CUSTOM = "blueos_folder_shape_custom" // 1.1: 0 follow icons, 1 custom roundness
    const val FOLDER_ROUNDNESS = "blueos_folder_roundness"   // 1.1: 0 square .. 100 circle
    const val FOLDER_OPEN_STYLE = "blueos_folder_open_style" // 1.1: 0 system, 1 match folder material + blur
    const val POPUP_WIDGET_STYLE = "blueos_popup_widget_style"
    const val VOLUME_DIALOG_WIDGET_STYLE = "blueos_volume_dialog_widget_style"
    const val VOLUME_MIXER_WIDGET_STYLE = "blueos_volume_mixer_widget_style"
    const val LIVE_WIDGETS = "blueos_live_widgets"
    const val LIVE_SAVER = "blueos_live_saver"
    const val SUMMARY_CARD = "blueos_summary_card"
    const val SUMMARY_SHIMMER = "blueos_summary_shimmer"
    const val CLOCK_HALO = "blueos_clock_halo"
    const val CLOCK_SECONDS = "blueos_clock_seconds"
    const val MUSIC_LIVE = "blueos_music_live"
    const val DATE_SHIMMER = "blueos_date_shimmer"
    const val TOGGLES_LIVE = "blueos_toggles_live"
    const val ARONA_MUSIC = "blueos_arona_music"
    const val HOME_INERTIA = "blueos_home_inertia"
    const val HOME_TILT = "blueos_home_tilt"
    const val TILT_GLARE = "blueos_tilt_glare"
    const val TILT_HALO = "blueos_tilt_halo"
    const val TILT_ARONA = "blueos_tilt_arona"
    const val ARONA_WIDGET_TEXT = "blueos_arona_widget_text" // 0 name + status + hint, 1 status only, 2 no text
    const val ARONA_WIDGET_PHRASES = "blueos_arona_widget_phrases"   // the status changes over the day
    // 0.8: the «Эквалайзер: плеер» widget (default = as before)
    const val EQ_PLAYER_SKIP = "blueos_eq_player_skip"       // 1: back / forward next to play / pause
    const val EQ_PLAYER_STYLE = "blueos_eq_player_style"     // 0 bars from the middle line, 1 wave
    // 0.8: the wallpaper itself, «Цвета» → «Обои»: blur 0…100 % (of 50 dp), dimming 0…80 % black (0 = as before);
    // the lock screen has no dimming of its own — «Защита читаемости» does it there
    const val HOME_WALL_BLUR = "blueos_home_wall_blur"
    const val HOME_WALL_DIM = "blueos_home_wall_dim"
    // All drawn by the wallpaper itself (SystemUI BlueOSWallpaperWeather: blurred once, the weather on top).
    // 0: home screen only (the lock screen takes LOCK_WALL_BLUR), 1: always — the lock screen as blurred as home
    const val HOME_WALL_BLUR_MODE = "blueos_home_wall_blur_mode"
    const val LOCK_WALL_BLUR = "blueos_lock_wall_blur"
    // 0.8: live weather on the wallpaper (SystemUI ImageWallpaper): on/off and how strong, 10…100 %
    const val WALL_WEATHER = "blueos_wall_weather"
    const val WALL_WEATHER_STR = "blueos_wall_weather_str"
    // 1.1: optional color roles for live weather effects (-1 natural default, 0 white, 2 accent, 3 second, 4 third, 5 custom + _own)
    const val WALL_WX_COLOR_CLOUDS = "blueos_wall_wx_color_clouds"
    const val WALL_WX_COLOR_SUN = "blueos_wall_wx_color_sun"
    const val WALL_WX_COLOR_RAIN = "blueos_wall_wx_color_rain"
    const val WALL_WX_COLOR_SNOW = "blueos_wall_wx_color_snow"
    @JvmField val WALL_WX_COLOR_KEYS = listOf(
        WALL_WX_COLOR_CLOUDS, WALL_WX_COLOR_SUN, WALL_WX_COLOR_RAIN, WALL_WX_COLOR_SNOW,
    )
    @JvmField val WALL_WX_COLOR_ALL_KEYS = WALL_WX_COLOR_KEYS + WALL_WX_COLOR_KEYS.map { it + COLOR_OWN }
    // 0.8: the live equalizer on the wallpaper itself, not a widget (SystemUI, the wallpaper draws it under the widgets)
    const val WALL_EQ = "blueos_wall_eq"                     // 0 off, 1 home screen, 2 lock screen, 3 both
    const val WALL_EQ_STYLE = "blueos_wall_eq_style"         // 0 bars along the bottom, 1 a wave along the bottom, 2 a glow from below
    const val WALL_EQ_LOCK_POS = "blueos_wall_eq_lock_pos"   // lock screen: 0 like home (the bottom), 1 a wave under the clock
    const val WALL_EQ_STR = "blueos_wall_eq_str"             // 20…100 %: how high and how bright
    const val HALO_BEAT = "blueos_halo_beat"                 // 1: the lock clock's halo pulses with the music
    // 0.9: 1 = the wallpaper scrolls with the home screen pages (stock Android), 0 = it stays still (the launcher keeps
    // its offset in the middle). «Желе на обоях» needs it still: the areas sit where they are on the screen
    const val WALL_SCROLL = "blueos_wall_scroll"

    // 0.9: 3D chibis on the home screen (the user's own .glb, «Файлы персонажа» → /data/misc/blueos/chibi)
    const val CHIBI_ON = "blueos_chibi_on"                   // 1: they live on the home screen
    const val CHIBI_WALK = "blueos_chibi_walk"               // 1: they walk and hop between the widgets' edges
    const val CHIBI_SIT = "blueos_chibi_sit"                 // 1: they sit on a widget's top edge now and then
    const val CHIBI_PAT = "blueos_chibi_pat"                 // 1: a finger moving over her head pats her
    const val CHIBI_ACTS = "blueos_chibi_acts"               // 1: café activities (dessert table, keyboard, study)
    const val CHIBI_SIZE = "blueos_chibi_size"               // 80…170 dp: how tall she is
    const val CHIBI_LIGHT = "blueos_chibi_light"             // 0 like the game (flat colour, no highlights), 1 lit
    const val CHIBI_FPS = "blueos_chibi_fps"                 // 15 / 30 / 60: frames while nobody touches her
    const val CHIBI_SIT_DEPTH = "blueos_chibi_sit_depth"     // 0…60 %: how far she sinks when sitting on an edge
    const val CHIBI_HIDDEN = "blueos_chibi_hidden"           // 0.9 test builds only (all models shown but these); unused
    const val CHIBI_SHOWN = "blueos_chibi_shown"             // string: file names (without .glb) on the screen, ';'.
                                                             // Unset: the first 3. At most BlueOSMedia.CHIBI_MAX.
    const val CHIBI_SOUND = "blueos_chibi_sound"             // 0 silent, 1 sounds (emotions, hop/land), 2 + her voice
    const val CHIBI_TALK = "blueos_chibi_talk"               // 1: now and then one of them says something by herself
    const val CHIBI_STAY = "blueos_chibi_stay"               // 1: each lives on her own home screen page, 0: they follow
    const val CHIBI_LANG = "blueos_chibi_lang"               // string: her words over her head: ru / en / ja / none
    const val CHIBI_TOSS = "blueos_chibi_toss"               // 1: shaking the phone throws them around the screen
    const val BUBBLE_FOLLOW = "blueos_bubble_follow"         // 1: Arona's chip and the chibis' words move with her;
                                                             // 0: they stay where they appeared on the screen
    // 0.9 «Лобби»: a swipe from the lock screen's left edge opens a memorial lobby (BlueOSLobby.kt;
    // spec mockups/blueos-0.9-lobby.html). Files: «Файлы персонажа» → /data/misc/blueos/lobby/<name>/
    const val LOBBY_ON = "blueos_lobby_on"                   // 1: the lobby screen is there
    const val LOBBY = "blueos_lobby"                         // string: the lobby's folder name; unset = the first one
    const val LOBBY_CLOCK = "blueos_lobby_clock"             // 0 nothing, 1 time, 2 time and date (small, top left)
    const val LOBBY_FP = "blueos_lobby_fp"                   // 1: the fingerprint icon is shown over the lobby
    const val LOBBY_AUTOHIDE = "blueos_lobby_autohide"       // 1: clock and icon hide 3 s after the last touch
    const val LOBBY_ZOOM = "blueos_lobby_zoom"               // 100…180 %
    const val LOBBY_PAN = "blueos_lobby_pan"                 // -100…100: which part of the scene is in the frame
    const val LOBBY_TILT = "blueos_lobby_tilt"               // 1: tilting the phone shifts the frame (up to 12 %)
    const val LOBBY_SOUND = "blueos_lobby_sound"             // 0 off, 1 her voice, 2 voice and music
    const val LOBBY_FPS = "blueos_lobby_fps"                 // 60 / 30
    /** 0: the fingerprint sensor sleeps while the lobby is open (a touch there is hers); 1: it unlocks from the lobby */
    const val LOBBY_FP_UNLOCK = "blueos_lobby_fp_unlock"
    const val LOBBY_INTRO = "blueos_lobby_intro"             // her greeting (Start_Idle_01) when the lobby opens:
                                                             // 0 every time, 1 only if not seen for an hour, 2 never
    const val LOBBY_ORIENT = "blueos_lobby_orient"           // 0 landscape (turn the phone; the game's scenes are wide),
                                                             // 1 as the phone is held, 2 portrait (a third of the scene)
    const val LOBBY_AWAKE = "blueos_lobby_awake"             // the screen while the lobby is open: 0 goes off as usual,
                                                             // 1 stays on while charging, 2 always stays on
    @JvmField val LOBBY_KEYS = listOf(LOBBY_ON, LOBBY, LOBBY_CLOCK, LOBBY_FP, LOBBY_AUTOHIDE, LOBBY_ZOOM, LOBBY_PAN,
        LOBBY_TILT, LOBBY_SOUND, LOBBY_FPS, LOBBY_INTRO, LOBBY_ORIENT, LOBBY_AWAKE, LOBBY_FP_UNLOCK)

    @JvmField val CHIBI_KEYS = listOf(CHIBI_ON, CHIBI_WALK, CHIBI_SIT, CHIBI_PAT, CHIBI_ACTS, CHIBI_SIZE, CHIBI_LIGHT,
        CHIBI_FPS, CHIBI_SIT_DEPTH, CHIBI_SHOWN, CHIBI_SOUND, CHIBI_TALK, CHIBI_STAY, CHIBI_LANG, CHIBI_TOSS, BUBBLE_FOLLOW)

    // 1.0: Dynamic Island, Fingerprint icon, Boot finale, Smooth transitions, Side panel, Floating windows, 3-action Back
    const val ISLAND_ON = "blueos_island_on"
    const val ISLAND_MUSIC = "blueos_island_music"
    const val ISLAND_TIMER = "blueos_island_timer"
    const val ISLAND_RECORD = "blueos_island_record"
    const val ISLAND_CALL = "blueos_island_call"
    const val ISLAND_LOCK = "blueos_island_lock"
    const val ISLAND_SHADE = "blueos_island_shade"                 // 0 hide in shade, 1 shift header below, 2 full QS only
    const val ISLAND_STYLE = "blueos_island_style"                 // 0 follow widgets, 1 OLED black, 2 custom, 3 dynamic screen
    const val ISLAND_MATERIAL = "blueos_island_material"           // 0 matte, 1 glass, 2 solid, 3 outline, 4 accent
    const val ISLAND_TRANSPARENCY = "blueos_island_transparency"   // 0..100
    const val ISLAND_BLUR = "blueos_island_blur"                   // 0..100
    const val ISLAND_BG_COLOR = "blueos_island_bg_color"           // 0 theme, 1 black, 2 palette dark, 3 custom
    const val ISLAND_ACCENT_ROLE = "blueos_island_accent_role"     // 0 accent, 1 second, 2 third, 3 text/white, 4 custom
    const val ISLAND_BORDER = "blueos_island_border"               // 0 auto, 1 always, 2 none
    const val ISLAND_EQ_STYLE = "blueos_island_eq_style"           // 0 bars, 1 wave, 2 mirror, 3 pulse, 4 marquee, 5 minimal
    const val ISLAND_DISMISS = "blueos_island_dismiss"             // 0 off, 1 close button, 2 long-press, 3 swipe up, 4 double-tap, 5 button + long-press
    const val ISLAND_DISMISS_OFF = 0
    const val ISLAND_DISMISS_BUTTON = 1
    const val ISLAND_DISMISS_LONG_PRESS = 2
    const val ISLAND_DISMISS_SWIPE_UP = 3
    const val ISLAND_DISMISS_DOUBLE_TAP = 4
    const val ISLAND_DISMISS_BUTTON_AND_HOLD = 5
    const val ISLAND_LANDSCAPE = "blueos_island_landscape"         // 0 rotate with screen, 1 pin to camera cutout, 2 hide in landscape
    const val ISLAND_LANDSCAPE_AUTOHIDE = "blueos_island_landscape_autohide" // 0 always show, 1 auto-hide after 4s in landscape
    const val ISLAND_HIDE_LOBBY = "blueos_island_hide_lobby"       // 0 show in lobby, 1 hide in Memorial Lobby
    const val ISLAND_DYNAMIC_HOME_WIDGET = "blueos_island_dynamic_home_widget" // 1: use widget material on Home screen in dynamic mode
    const val ISLAND_MUSIC_ART_COLOR = "blueos_island_music_art_color" // 1: tint island background & accent from album art when playing music
    const val FP_ICON_STYLE = "blueos_fp_icon_style"             // 0 system, 1 halo, 2 tongue
    const val BOOT_FINALE = "blueos_boot_finale"                 // 0 system, 1 Arona, 2 Plana
    const val APP_TRANSITION_STYLE = "blueos_app_transition_style" // 0 system, 5 One UI, 6 iOS
    const val APP_OPEN_STYLE = "blueos_app_open_style" // Legacy test7 input only; never read for new launches.
    const val APP_TRANSITION_SPEED = "blueos_app_transition_speed" // 0 normal, 1 fast, 2 very fast
    const val APP_TRANSITION_BLUR = "blueos_app_transition_blur"   // 1 on, 0 off
    const val SIDEBAR_ON = "blueos_sidebar_on"
    const val SIDEBAR_SIDE = "blueos_sidebar_side"               // 0 right, 1 left
    const val SIDEBAR_APPS = "blueos_sidebar_apps"               // comma-separated ComponentName/userId
    const val SIDEBAR_Y = "blueos_sidebar_y"                     // 0..1000 screen height permille, default 420
    const val SIDEBAR_STYLE = "blueos_sidebar_style"             // 0 dynamic screen, 1 follow theme
    const val SIDEBAR_DYNAMIC_HOME_WIDGET = "blueos_sidebar_dynamic_home_widget" // 1: use theme/widget style on Home screen
    const val FLOATING_WINDOWS = "blueos_floating_windows"
    const val BACK_FAN_ON = "blueos_back_fan_on"
    const val BACK_FAN_TOP = "blueos_back_fan_top"
    const val BACK_FAN_MID = "blueos_back_fan_mid"
    const val BACK_FAN_BOT = "blueos_back_fan_bot"
    const val BACK_FAN_STYLE = "blueos_back_fan_style"           // 0 dynamic screen, 1 follow theme
    const val BACK_FAN_DYNAMIC_HOME_WIDGET = "blueos_back_fan_dynamic_home_widget" // 1: use widget style on Home screen

    // 1.0.1: Assistant language, templates, prompts, extra wake phrases, TTS mode
    const val ASSISTANT_LANG = "blueos_assistant_lang"             // "auto", "ru", "en", "zh", "ko", "ja", "hi", "es"
    const val ASSISTANT_TEMPLATE = "blueos_assistant_template"     // "canon", "operator", "companion", "tutor", "coder", "custom"
    const val ASSISTANT_PROMPT_ARONA = "blueos_assistant_prompt_arona"
    const val ASSISTANT_PROMPT_PLANA = "blueos_assistant_prompt_plana"
    const val ASSISTANT_PROMPT_BLUECHAN = "blueos_assistant_prompt_bluechan"
    const val ASSISTANT_USE_TOOLS = "blueos_assistant_use_tools"   // 1: include device tool instructions, 0: chat only
    const val ASSISTANT_WAKE_EXTRA = "blueos_assistant_wake_extra" // 1: accept extra multilingual wake phrases
    const val ASSISTANT_WAKE_CUSTOM_ARONA = "blueos_assistant_wake_custom_arona"
    const val ASSISTANT_WAKE_CUSTOM_PLANA = "blueos_assistant_wake_custom_plana"
    const val ASSISTANT_WAKE_CUSTOM_BLUECHAN = "blueos_assistant_wake_custom_bluechan"
    const val ASSISTANT_TTS_MODE = "blueos_assistant_tts_mode"     // 0 auto (EL->Android), 1 ElevenLabs, 2 Android TTS, 3 text only
    const val ASSISTANT_TTS_AUTO = 0
    const val ASSISTANT_TTS_ELEVENLABS = 1
    const val ASSISTANT_TTS_ANDROID = 2
    const val ASSISTANT_TTS_TEXT_ONLY = 3

    @JvmStatic fun str(cr: ContentResolver, key: String, def: String): String =
        Settings.Secure.getString(cr, key)?.takeIf { it.isNotEmpty() } ?: def

    /** 0.8: the wallpaper blur of [key] in px (0 = none) — the same scale as «Размытие под виджетами». */
    @JvmStatic fun wallBlurPx(c: android.content.Context, key: String): Int =
        (int(c.contentResolver, key).coerceIn(0, 100) / 100f * 50f * c.resources.displayMetrics.density).toInt()

    /** 0.8: the wallpaper dimming of [key], 0…0.8 alpha of black. */
    @JvmStatic fun wallDim(cr: ContentResolver, key: String): Float = int(cr, key).coerceIn(0, 80) / 100f

    /** 1.0: true only when the user explicitly chose custom icon roundness (or upgraded from 0.9 with < 100). */
    @JvmStatic fun isIconShapeCustom(cr: ContentResolver): Boolean {
        return when (Settings.Secure.getString(cr, ICON_SHAPE_CUSTOM)) {
            "1" -> true
            "0" -> false
            else -> {
                val raw = Settings.Secure.getString(cr, ICON_ROUNDNESS) ?: return false
                (raw.toIntOrNull() ?: 100) < 100
            }
        }
    }

    // 0.8 «Цвета» (Обои и стиль): a ROLE per element, resolved by BlueOSColorRoles (roles: 0 text, 1 tint,
    // 2 accent, 3 second, 4 third palette colour, 5 custom)
    const val COLOR_PROTECT = "blueos_color_protect"         // 0 auto, 1 always, 2 off — dimming under light lock text
    const val COLOR_PROTECT_STR = "blueos_color_protect_str" // 0…150 %: 100 = exactly what the contrast needs
    const val COLOR_LOCK_DIGITS = "blueos_color_lock_digits"
    const val COLOR_LOCK_HALO = "blueos_color_lock_halo"
    const val COLOR_LOCK_MINUTES = "blueos_color_lock_minutes" // 0.8: -1 like the hours, else a role (default accent)
    const val COLOR_LOCK_SENSEI = "blueos_color_lock_sensei"
    const val COLOR_LOCK_TEXT = "blueos_color_lock_text"     // greeting and date: text or tint
    const val COLOR_LOCK_WEATHER = "blueos_color_lock_weather"
    const val COLOR_GLOW = "blueos_color_glow"               // the live halo's glow
    const val COLOR_AOD = "blueos_color_aod"                 // 0 neutral, 1 halo in the accent, 2 like the lock screen
    const val COLOR_AOD_BRIGHT = "blueos_color_aod_bright"   // 25…100 %
    const val COLOR_AOD_ARONA = "blueos_color_aod_arona"     // 0 outline, 1 faint fill, 2 hidden
    const val COLOR_HOME_ACCENT = "blueos_color_home_accent" // the widgets' one accent: accent / second / third / custom
    const val COLOR_WIDGET_BG = "blueos_color_widget_bg"     // 0 auto (theme/wallpaper), 1 accent tint, 2 dark, 3 light, 5 custom
    const val COLOR_WIDGET_CLOCK_HOURS = "blueos_color_widget_clock_hours"     // -1 auto (text), 0 white, 2 widget accent, 3 second, 4 third, 5 custom
    const val COLOR_WIDGET_CLOCK_MINUTES = "blueos_color_widget_clock_minutes" // -1 widget accent, -2 same as hours, 0 white, 3 second, 4 third, 5 custom
    const val COLOR_WIDGET_CLOCK_HALO = "blueos_color_widget_clock_halo"       // -1 same as minutes, 2 widget accent, 0 white, 3 second, 4 third, 5 custom
    const val COLOR_ICONS = "blueos_color_icons"             // the icons' glyph: accent / text / second / third / custom
    const val COLOR_LABELS = "blueos_color_labels"           // 0 by the wallpaper (dark on light ones), 1 always white, 2 pill
    const val COLOR_EQ = "blueos_color_eq"                   // 0 widget accent, 1 third, 2 like text, 5 custom
    const val COLOR_CUSTOM = "blueos_color_custom"           // ARGB of «Свой цвет»
    const val COLOR_OWN = "_own"                             // 0.8.1: key + this = that element's own «Свой цвет» (unset: the shared one)
    const val LOCK_CLOCK_SIZE = "blueos_lock_clock_size"     // 0.8.1: 70…140 %, the digits of the lock screen's clock
    const val LOCK_CLOCK_SIZE_MIN = 70
    const val LOCK_CLOCK_SIZE_MAX = 140
    // 1.1: Fastfetch 2.0 lock/AOD clock customization
    const val FASTFETCH_LAYOUT = "blueos_fastfetch_layout"          // 0 classic 2-col, 1 banner top-logo, 2 unified TUI, 3 bento split, 4 minimal fetch
    const val FASTFETCH_STYLE = "blueos_fastfetch_style"            // 0 terminal window, 1 transparent, 2 outline, 3 accent bar, 4 ASCII box, 5 frosted glass
    const val FASTFETCH_LOGO = "blueos_fastfetch_logo"              // 0 vector BlueOS, 1 ASCII BlueOS, 2 pixel BlueOS, 3 emblem O+halo, 4 hidden
    const val FASTFETCH_DIGITS = "blueos_fastfetch_digits"          // 0 Outfit SemiBold, 1 Mono, 2 Moe sprites, 3 Outfit Light, 4 Outfit Heavy, 5 Retro 7-seg
    const val FASTFETCH_MOE_THEME = "blueos_fastfetch_moe_theme"    // 0..7 index into BlueOSMoeTheme.THEMES
    const val FASTFETCH_TIME_ACCENT = "blueos_fastfetch_time_accent" // 0 accent colon, 1 accent minutes, 2 uniform
    const val FASTFETCH_GREETING = "blueos_fastfetch_greeting"      // 0 integrated MOTD, 1 hidden, 2 system slice (small only)
    const val FASTFETCH_FIELDS = "blueos_fastfetch_fields"          // 0 standard, 1 compact, 2 geek full, 3 resource bars
    const val FASTFETCH_BARS = "blueos_fastfetch_bars"              // 1 mini resource bars, 0 off
    const val FASTFETCH_PROMPT = "blueos_fastfetch_prompt"          // 1 show $ fastfetch + cursor, 0 hide
    const val FASTFETCH_AOD = "blueos_fastfetch_aod"                // 0 full terminal, 1 minimal summary, 2 clock only
    const val FASTFETCH_COLORS = "blueos_fastfetch_colors"          // 0 hide, 1 ANSI blocks, 2 dots, 3 gradient pills
    const val FASTFETCH_WEATHER = "blueos_fastfetch_weather"        // 1 show weather row, 0 hide
    const val FASTFETCH_BG_ALPHA = "blueos_fastfetch_bg_alpha"      // 10..95 % backdrop opacity
    const val FASTFETCH_BG_ALPHA_MIN = 10
    const val FASTFETCH_BG_ALPHA_MAX = 95
    const val FASTFETCH_RADIUS = "blueos_fastfetch_radius"          // 0..28 dp corner radius
    const val FASTFETCH_RADIUS_MIN = 0
    const val FASTFETCH_RADIUS_MAX = 28
    const val FASTFETCH_THEME = "blueos_fastfetch_theme"            // 0 Monet, 1 Catppuccin, 2 Tokyo Night, 3 Gruvbox, 4 Nord, 5 Dracula, 6 Rose Pine, 7 Matrix CRT, 8 Amber CRT, 9 Kivotos
    const val FASTFETCH_SEP = "blueos_fastfetch_sep"                // 0 ':', 1 '→', 2 '│', 3 '~'
    const val FASTFETCH_ICONS = "blueos_fastfetch_icons"            // 1 geometric Nerd-style icons before keys, 0 off
    const val FASTFETCH_CHAR_FRAME = "blueos_fastfetch_char_frame"  // 0 flush on card edge/divider (default), 1 framed portrait window, 2 soft bottom fade
    @JvmField val FASTFETCH_KEYS = listOf(
        FASTFETCH_LAYOUT, FASTFETCH_STYLE, FASTFETCH_LOGO, FASTFETCH_CHAR_FRAME, FASTFETCH_DIGITS, FASTFETCH_MOE_THEME,
        FASTFETCH_TIME_ACCENT, FASTFETCH_GREETING, FASTFETCH_FIELDS, FASTFETCH_BARS, FASTFETCH_PROMPT,
        FASTFETCH_AOD, FASTFETCH_COLORS, FASTFETCH_WEATHER, FASTFETCH_BG_ALPHA, FASTFETCH_RADIUS,
        FASTFETCH_THEME, FASTFETCH_SEP, FASTFETCH_ICONS,
    )
    // 1.1: BlueOS original lock/AOD clock styles (Schale HUD, Chrono, Editorial, Dot Matrix)
    const val SCHALE_LAYOUT = "blueos_schale_layout"                // 0 horizontal HUD, 1 stacked monumental
    const val SCHALE_CHROME = "blueos_schale_chrome"                // 0 tactical corner frame + telemetry, 1 minimal
    const val SCHALE_GREETING = "blueos_schale_greeting"            // 1 integrated greeting, 0 hidden
    const val MATRIX_SHAPE = "blueos_matrix_shape"                  // 0 round LEDs, 1 rounded squares, 2 diamonds
    const val MATRIX_GRID = "blueos_matrix_grid"                    // 1 unlit ghost matrix, 0 lit only
    const val MATRIX_LAYOUT = "blueos_matrix_layout"                // 0 wide row, 1 stacked
    const val MATRIX_INFO = "blueos_matrix_info"                    // 1 date + battery + weather, 0 clock only
    @JvmField val CUSTOM_CLOCK_KEYS = listOf(
        SCHALE_LAYOUT, SCHALE_CHROME, SCHALE_GREETING,
        MATRIX_SHAPE, MATRIX_GRID, MATRIX_LAYOUT, MATRIX_INFO,
    )
    private val LOCK_ROLE_KEYS = listOf(COLOR_LOCK_DIGITS, COLOR_LOCK_MINUTES, COLOR_LOCK_HALO, COLOR_GLOW, COLOR_LOCK_SENSEI, COLOR_LOCK_TEXT, COLOR_LOCK_WEATHER)
    @JvmField val WIDGET_COLOR_KEYS = listOf(
        COLOR_HOME_ACCENT, COLOR_WIDGET_BG,
        COLOR_WIDGET_CLOCK_HOURS, COLOR_WIDGET_CLOCK_MINUTES, COLOR_WIDGET_CLOCK_HALO,
        COLOR_ICONS, COLOR_EQ,
    )
    @JvmField val WIDGET_COLOR_ALL_KEYS = WIDGET_COLOR_KEYS + WIDGET_COLOR_KEYS.map { it + COLOR_OWN } + listOf(COLOR_CUSTOM)
    @JvmField val COLOR_KEYS = (listOf(COLOR_PROTECT, COLOR_PROTECT_STR, COLOR_LOCK_DIGITS, COLOR_LOCK_MINUTES, COLOR_LOCK_HALO, COLOR_LOCK_SENSEI, COLOR_LOCK_TEXT,
        COLOR_LOCK_WEATHER, COLOR_GLOW, COLOR_AOD, COLOR_AOD_BRIGHT, COLOR_AOD_ARONA, COLOR_HOME_ACCENT, COLOR_WIDGET_BG,
        COLOR_WIDGET_CLOCK_HOURS, COLOR_WIDGET_CLOCK_MINUTES, COLOR_WIDGET_CLOCK_HALO, COLOR_ICONS,
        COLOR_LABELS, COLOR_EQ, COLOR_CUSTOM,
        ISLAND_BG_COLOR, ISLAND_BG_COLOR + COLOR_OWN, ISLAND_ACCENT_ROLE, ISLAND_ACCENT_ROLE + COLOR_OWN, ISLAND_MUSIC_ART_COLOR) +
        LOCK_ROLE_KEYS.map { it + COLOR_OWN } + WIDGET_COLOR_KEYS.map { it + COLOR_OWN } + WALL_WX_COLOR_ALL_KEYS).distinct()

    // 0.8 (2026-10-30): the firmware defaults = the user's own settings of that day (the old value in the comment);
    // a fresh phone also gets them written once by SystemUI's BlueOSDefaults (some apps read keys with defaults of
    // their own). Wall equalizer: «Свечение снизу» on both screens.
    private val DEFAULTS: Map<String, Int> = mapOf(
        ARONA_SHOW to 1, ARONA_MODE to 2 /* 3 */, ARONA_LOOK to 1, ARONA_PAT to 1, ARONA_VOICE to 0,
        ARONA_TEXT to 1, ARONA_EMO_ONLY to 0, ARONA_NOTIF to 0 /* 1 */, ARONA_SLEEP to 0 /* 1 */, ARONA_AOD to 1, ARONA_TILT to 1,
        CHARACTER_VOLUME_MODE to CHARACTER_VOLUME_RING, CHARACTER_VOLUME to 65,
        ARONA_GAZE to 1, CHARACTER to 1 /* 0 */, ARONA_DESK to 1, ARONA_DESK_VOICE to 1, ARONA_LOBBY_NOTIFS to 2 /* 0 */,
        HALO_LIVE to 1, HALO_GLOW to 1, HALO_FLOAT to 1, HALO_SPARK to 1, HALO_CHARGE to 1, HALO_TOUCH to 1, HALO_TILT to 1,
        LOCK_GREETING_STYLE to 1, LOCK_DATE_STYLE to 1, LOCK_TEXT_COLOR to 2,
        FALL to 1, FALL_ARONA to 1, FALL_HALO to 1, FALL_POCKET to 1, FALL_LOW to 0, FALL_SENS to 61 /* 70 */,
        INERTIA to 1, INERTIA_SOFT to 0, INERTIA_STR to 100 /* 50 */,
        SHAKE to 1, SHAKE_ARONA to 1, SHAKE_BIG to 1, SHAKE_STEPS to 1, SHAKE_SENS to 95 /* 50 */,
        WEATHER_F to 0, WEATHER_LOCK to 0, WEATHER_SUMMARY to 1, WEATHER_DATE to 1, WEATHER_LIVE to 1, WEATHER_TALK to 1,
        WIDGET_MATERIAL to 0, ICON_MATERIAL to -2 /* -1 */, ICON_ROUNDNESS to 86 /* 100 */, ICON_SHAPE_CUSTOM to 0, WIDGET_BLUR to 38 /* 40 */,
        WIDGET_TRANSPARENCY to 40 /* 15 */, ICON_TRANSPARENCY to 6 /* 0 */, ICON_BLUR to 1, ICON_STROKE to 1,
        FOLDER_MATERIAL to -1, FOLDER_TRANSPARENCY to 40, FOLDER_BLUR to 1, FOLDER_STROKE to 1,
        FOLDER_SHAPE_CUSTOM to 0, FOLDER_ROUNDNESS to 86, FOLDER_OPEN_STYLE to 1,
        POPUP_WIDGET_STYLE to 1, VOLUME_DIALOG_WIDGET_STYLE to 1, VOLUME_MIXER_WIDGET_STYLE to 1,
        LIVE_WIDGETS to 1, LIVE_SAVER to 1, SUMMARY_CARD to 1 /* 0 */, SUMMARY_SHIMMER to 0 /* 1 */, CLOCK_HALO to 1, CLOCK_SECONDS to 0 /* 1 */,
        MUSIC_LIVE to 1, DATE_SHIMMER to 1, TOGGLES_LIVE to 1, ARONA_MUSIC to 1,
        HOME_INERTIA to 1, HOME_TILT to 1, TILT_GLARE to 1, TILT_HALO to 1, TILT_ARONA to 1,
        // live weather on the wallpaper: off on a fresh phone (the user, 2026-10-30: still too heavy for a default)
        ARONA_WIDGET_TEXT to 0, ARONA_WIDGET_PHRASES to 1, WALL_WEATHER to 0 /* 1 */, WALL_WEATHER_STR to 70 /* 80 */,
        WALL_WX_COLOR_CLOUDS to -1, WALL_WX_COLOR_SUN to -1, WALL_WX_COLOR_RAIN to -1, WALL_WX_COLOR_SNOW to -1,
        WALL_EQ to 3 /* 0 */, WALL_EQ_STYLE to 2 /* 0 */, WALL_EQ_LOCK_POS to 0, WALL_EQ_STR to 60, HALO_BEAT to 1 /* 0 */, WALL_SCROLL to 0 /* 1 */,
        EQ_PLAYER_SKIP to 1 /* 0 */, EQ_PLAYER_STYLE to 0, HOME_WALL_BLUR to 28 /* 0 */,
        LOCK_CLOCK_SIZE to 100,
        FASTFETCH_LAYOUT to 0, FASTFETCH_STYLE to 0, FASTFETCH_LOGO to 0,
        FASTFETCH_DIGITS to 0, FASTFETCH_MOE_THEME to 0, FASTFETCH_TIME_ACCENT to 0,
        FASTFETCH_GREETING to 0, FASTFETCH_FIELDS to 0, FASTFETCH_BARS to 1, FASTFETCH_PROMPT to 1,
        FASTFETCH_AOD to 0, FASTFETCH_COLORS to 1, FASTFETCH_WEATHER to 1,
        FASTFETCH_BG_ALPHA to 62, FASTFETCH_RADIUS to 18,
        FASTFETCH_THEME to 0, FASTFETCH_SEP to 0, FASTFETCH_ICONS to 1, FASTFETCH_CHAR_FRAME to 0,
        SCHALE_LAYOUT to 0, SCHALE_CHROME to 0, SCHALE_GREETING to 1,
        MATRIX_SHAPE to 0, MATRIX_GRID to 1, MATRIX_LAYOUT to 0, MATRIX_INFO to 1, COLOR_PROTECT to 0, COLOR_PROTECT_STR to 100, COLOR_LOCK_DIGITS to 3 /* 1 */, COLOR_LOCK_MINUTES to 2, COLOR_LOCK_HALO to 2, COLOR_LOCK_SENSEI to 2, COLOR_LOCK_TEXT to 0,
        COLOR_LOCK_WEATHER to 2 /* 0 */, COLOR_GLOW to 2, COLOR_AOD to 0, COLOR_AOD_BRIGHT to 80, COLOR_AOD_ARONA to 1 /* 0 */,
        COLOR_HOME_ACCENT to 2, COLOR_WIDGET_BG to 0,
        COLOR_WIDGET_CLOCK_HOURS to -1, COLOR_WIDGET_CLOCK_MINUTES to -1, COLOR_WIDGET_CLOCK_HALO to -1,
        COLOR_ICONS to 2, COLOR_LABELS to 0, COLOR_EQ to 0, COLOR_CUSTOM to 0xFF128AFA.toInt(),
        // 0.9 chibis (the mockup's defaults: blueos-0.9-chibi.html)
        CHIBI_ON to 1, CHIBI_WALK to 1, CHIBI_SIT to 1, CHIBI_PAT to 1, CHIBI_ACTS to 1, CHIBI_SIZE to 120,
        CHIBI_LIGHT to 0, CHIBI_FPS to 30, CHIBI_SIT_DEPTH to 30, CHIBI_SOUND to 2, CHIBI_TALK to 1, CHIBI_STAY to 1, CHIBI_TOSS to 1, BUBBLE_FOLLOW to 1,
        // 0.9 «Лобби» (the mockup's defaults: blueos-0.9-lobby.html)
        LOBBY_ON to 1, LOBBY_CLOCK to 0, LOBBY_FP to 0, LOBBY_AUTOHIDE to 0, LOBBY_ZOOM to 100, LOBBY_PAN to 0,
        LOBBY_TILT to 1, LOBBY_SOUND to 1, LOBBY_FPS to 60, LOBBY_INTRO to 1, LOBBY_ORIENT to 0, LOBBY_FP_UNLOCK to 0,
        LOBBY_AWAKE to 0,
        // 0.9 reactions to the phone
        ARONA_REACT_CHARGE to 1, ARONA_REACT_FULL to 1, ARONA_REACT_LOW to 1,
        // 1.0
        ISLAND_ON to 1, ISLAND_MUSIC to 1, ISLAND_TIMER to 1, ISLAND_RECORD to 1, ISLAND_CALL to 1, ISLAND_LOCK to 1, ISLAND_SHADE to 0,
        ISLAND_STYLE to 3, ISLAND_MATERIAL to 1, ISLAND_TRANSPARENCY to 25, ISLAND_BLUR to 38,
        ISLAND_BG_COLOR to 0, ISLAND_ACCENT_ROLE to 0, ISLAND_BORDER to 0,
        ISLAND_EQ_STYLE to 0,
        ISLAND_DISMISS to ISLAND_DISMISS_BUTTON_AND_HOLD,
        ISLAND_LANDSCAPE to 0, ISLAND_LANDSCAPE_AUTOHIDE to 0, ISLAND_HIDE_LOBBY to 0, ISLAND_DYNAMIC_HOME_WIDGET to 0,
        ISLAND_MUSIC_ART_COLOR to 0,
        FP_ICON_STYLE to 0, BOOT_FINALE to 0, APP_TRANSITION_STYLE to 0,
        APP_TRANSITION_SPEED to 0, APP_TRANSITION_BLUR to 1,
        SIDEBAR_ON to 1, SIDEBAR_SIDE to 0, SIDEBAR_Y to 420, SIDEBAR_STYLE to 0, SIDEBAR_DYNAMIC_HOME_WIDGET to 0,
        FLOATING_WINDOWS to 1,
        BACK_FAN_ON to 1, BACK_FAN_STYLE to 0, BACK_FAN_DYNAMIC_HOME_WIDGET to 0,
        ASSISTANT_USE_TOOLS to 1, ASSISTANT_WAKE_EXTRA to 1, ASSISTANT_TTS_MODE to ASSISTANT_TTS_AUTO,
    )


    /** 0.8: [DEFAULTS] that a fresh phone gets written into Settings (BlueOSDefaults): every key in the table. */
    @JvmStatic fun defaults(): Map<String, Int> = DEFAULTS
    /** «Своё место» of the user's character (mode 2 doesn't use it; it's where «Своё место» starts). */
    const val DEFAULT_ARONA_CUSTOM = "0.4706;0.2816;0.7202"

    @JvmStatic fun default(key: String): Int = DEFAULTS[key] ?: 0

    /** 0.8.1 «Размер цифр»: what the lock screen clock's text size and the small clock's height are multiplied by. */
    @JvmStatic
    fun lockClockScale(cr: ContentResolver): Float =
        int(cr, LOCK_CLOCK_SIZE).coerceIn(LOCK_CLOCK_SIZE_MIN, LOCK_CLOCK_SIZE_MAX) / 100f

    // Called at upgrade only, never from animation code. A retried migration
    // must not replace a later 5/6 or a fresh UI choice.
    fun migrateTest7AppStyle(cr: ContentResolver): Boolean {
        val legacy = Settings.Secure.getString(cr, APP_OPEN_STYLE) ?: return true
        val overrideId = legacy.toIntOrNull()
        val raw = Settings.Secure.getString(cr, APP_TRANSITION_STYLE)
        val base = if (raw == null) default(APP_TRANSITION_STYLE) else raw.toIntOrNull()
        if (overrideId != null && overrideId in 5..6 && (base == null || base !in 5..6)) {
            if (Settings.Secure.getString(cr, APP_OPEN_STYLE) != legacy ||
                Settings.Secure.getString(cr, APP_TRANSITION_STYLE) != raw) return false
            if (!Settings.Secure.putInt(cr, APP_TRANSITION_STYLE, overrideId)) return false
        }
        // Only consume the old row after the canonical value has been saved.
        return Settings.Secure.putString(cr, APP_OPEN_STYLE, null)
    }

    /** From Java: BlueOSSettings.getInt(cr, key) (`int` is a Java keyword). */
    @JvmStatic @JvmName("getInt")
    fun int(cr: ContentResolver, key: String): Int {
        // The bundled mascot is opt-in. If the selected model and the legacy fallback are
        // missing, hold the lock-screen character off without changing the saved preference.
        if (key == ARONA_SHOW && !Character.current(cr).available) return 0
        if (key == APP_TRANSITION_STYLE) {
            val raw = Settings.Secure.getInt(cr, key, default(key))
            return if (raw == 5 || raw == 6) raw else 0
        }
        // 0.7.1: the 0.7 switches «пониже чувствительность» / «мягче» became presets of the sliders
        val def = when (key) {
            FALL_SENS -> if (Settings.Secure.getInt(cr, FALL_LOW, 0) != 0) 20 else default(key)
            INERTIA_STR -> if (Settings.Secure.getInt(cr, INERTIA_SOFT, 0) != 0) 15 else default(key)
            else -> default(key)
        }
        return Settings.Secure.getInt(cr, key, def)
    }

    @JvmStatic @JvmName("isOn")
    fun on(cr: ContentResolver, key: String): Boolean = int(cr, key) != 0

    fun string(cr: ContentResolver, key: String, def: String): String =
        Settings.Secure.getString(cr, key) ?: def

    private val SENSEI_REGEX = Regex("(?iu)(?:сэнсэ(?:ем|[йяюе])|\\bsensei\\b|先生|老师|선생님|सेंसेई)")

    /** 1.0.1: User's custom nickname (empty = default localized "Sensei"). */
    @JvmStatic
    fun customUserName(cr: ContentResolver): String =
        Settings.Secure.getString(cr, USER_NAME)?.trim()?.take(32).orEmpty()

    /** Returns custom nickname if set, otherwise [fallback]. */
    @JvmStatic
    fun userName(cr: ContentResolver, fallback: String): String =
        customUserName(cr).ifEmpty { fallback }

    /** Replaces default Sensei address in [text] with user's custom nickname when configured. */
    @JvmStatic
    fun applyUserName(cr: ContentResolver, text: String): String {
        val custom = customUserName(cr)
        if (custom.isEmpty() || text.isEmpty()) return text
        return SENSEI_REGEX.replace(text, Regex.escapeReplacement(custom))
    }

    fun defaultLang(): String {
        val sys = java.util.Locale.getDefault().language.lowercase(java.util.Locale.ROOT)
        return if (sys in setOf("ru", "en", "zh", "ko", "ja", "hi", "es")) sys else "en"
    }

    fun lang(cr: ContentResolver): String = string(cr, ARONA_LANG, defaultLang())

    /** Calls [onChange] on the main thread whenever one of [keys] changes; returns the unregister action. */
    fun observe(context: Context, keys: Collection<String>, onChange: () -> Unit): () -> Unit {
        val cr = context.contentResolver
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = onChange()
        }
        keys.forEach { cr.registerContentObserver(Settings.Secure.getUriFor(it), false, observer) }
        return { cr.unregisterContentObserver(observer) }
    }
}
